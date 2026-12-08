#!/usr/bin/env python3
"""Generate and verify Origin golden vectors.

The vectors are the cross-language oracle for Origin contracts:

  source JSON  ->  deterministic CBOR (RFC 8949)  ->  SHA-256

Usage:
  python3 origin-contracts/scripts/validate_vectors.py --check
  python3 origin-contracts/scripts/validate_vectors.py --write

`--check` fails if a vector file, its hex encoding, or the manifest is stale.
`--write` regenerates the hex files and manifest, then runs the same checks.

No third-party packages are required. If `jsonschema` is installed, sources are
also validated against origin-contracts/schemas/*.schema.json.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import math
import struct
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
VECTORS_DIR = ROOT / "vectors"
EXAMPLES_DIR = ROOT / "examples"
MANIFEST_PATH = VECTORS_DIR / "manifest.json"

# id, contract, source (relative to origin-contracts), optional CBOR tag.
VECTORS = [
    ("adapter.calendar", "adapter-manifest", "vectors/adapter-manifest/calendar.json", None),
    ("capability.call", "capability-call", "vectors/capability-call/call.json", None),
    ("capability.result", "capability-call", "vectors/capability-call/result.json", None),
    ("catalog.local", "model-catalog", "vectors/model-catalog/catalog.json", None),
    ("harness.authorize", "harness-stage-event", "vectors/harness-stage-event/authorize.json", None),
    ("harness.observe", "harness-stage-event", "vectors/harness-stage-event/observe.json", None),
    ("harness.plan", "harness-stage-event", "vectors/harness-stage-event/plan.json", None),
    ("harness.result", "harness-stage-event", "vectors/harness-stage-event/result.json", None),
    ("provenance.chained", "provenance-record", "vectors/provenance-record/chained.json", None),
    ("provenance.genesis", "provenance-record", "vectors/provenance-record/genesis.json", None),
    ("tagged.harness.observe", "harness-stage-event", "vectors/tagged/harness-observe.json", 60001),
]

CONTRACT_SCHEMAS = {
    "adapter-manifest": ("origin.adapter/v1", "schemas/adapter-manifest.schema.json"),
    "capability-call": ("origin.capability.call/v1", "schemas/capability-call.schema.json"),
    "harness-stage-event": ("origin.harness.event/v1", "schemas/harness-stage-event.schema.json"),
    "model-catalog": ("origin.model-catalog/v1", "schemas/model-catalog.schema.json"),
    "provenance-record": ("origin.provenance/v2", "schemas/provenance-record.schema.json"),
}


# ---------------------------------------------------------------------------
# Deterministic CBOR encoder (RFC 8949 section 4.2.1)
# ---------------------------------------------------------------------------


def _head(major: int, value: int) -> bytes:
    if value < 0:
        raise ValueError("argument must be non-negative")
    prefix = major << 5
    if value < 24:
        return bytes([prefix | value])
    if value < 1 << 8:
        return bytes([prefix | 24, value])
    if value < 1 << 16:
        return bytes([prefix | 25]) + struct.pack(">H", value)
    if value < 1 << 32:
        return bytes([prefix | 26]) + struct.pack(">I", value)
    if value < 1 << 64:
        return bytes([prefix | 27]) + struct.pack(">Q", value)
    raise ValueError("integer out of CBOR range")


def _int(value: int) -> bytes:
    if value >= 0:
        return _head(0, value)
    return _head(1, -1 - value)


def _float(value: float) -> bytes:
    if math.isnan(value):
        # Canonical NaN; do not preserve payload bits.
        return b"\xf9\x7e\x00"
    for fmt, marker in ((">e", 0xF9), (">f", 0xFA), (">d", 0xFB)):
        try:
            packed = struct.pack(fmt, value)
        except (OverflowError, struct.error):
            continue
        if struct.unpack(fmt, packed)[0] == value:
            return bytes([marker]) + packed
    return b"\xfb" + struct.pack(">d", value)


def encode(value) -> bytes:
    if value is None:
        return b"\xf6"
    if value is False:
        return b"\xf4"
    if value is True:
        return b"\xf5"
    if isinstance(value, int):
        return _int(value)
    if isinstance(value, float):
        return _float(value)
    if isinstance(value, str):
        raw = value.encode("utf-8")
        return _head(3, len(raw)) + raw
    if isinstance(value, bytes):
        return _head(2, len(value)) + value
    if isinstance(value, (list, tuple)):
        return _head(4, len(value)) + b"".join(encode(item) for item in value)
    if isinstance(value, dict):
        entries = [(encode(key), encode(item)) for key, item in value.items()]
        entries.sort(key=lambda pair: pair[0])
        return _head(5, len(entries)) + b"".join(key + item for key, item in entries)
    raise TypeError(f"unsupported CBOR value: {type(value).__name__}")


def encode_document(document: dict, tag: int | None) -> bytes:
    payload = encode(document)
    if tag is None:
        return payload
    return _head(6, tag) + payload


# ---------------------------------------------------------------------------
# Provenance v2 canonicalization
# ---------------------------------------------------------------------------


def canonical_v2(record: dict) -> str:
    fields = [
        "origin.provenance/v2",
        str(record["id"]),
        str(record["action"]),
        str(record["actor"]),
        str(record["subjectId"]),
        str(record["details"]),
        str(record["at"]),
        str(record["previousHash"]),
    ]
    return "".join(f"{len(field.encode('utf-8'))}:{field}" for field in fields)


def verify_provenance(records: list[dict]) -> list[str]:
    errors: list[str] = []
    ordered = sorted(records, key=lambda record: record["sequence"])
    expected_previous = "0" * 64
    for record in ordered:
        canonical = canonical_v2(record)
        expected_hash = hashlib.sha256(canonical.encode("utf-8")).hexdigest()
        if record["hash"] != expected_hash:
            errors.append(
                f"provenance {record['id']}: hash mismatch "
                f"(expected {expected_hash}, found {record['hash']})"
            )
        if record["previousHash"] != expected_previous:
            errors.append(
                f"provenance {record['id']}: previousHash mismatch "
                f"(expected {expected_previous}, found {record['previousHash']})"
            )
        if "payload" in record and record["payload"] != canonical:
            errors.append(f"provenance {record['id']}: cached payload does not match canonical payload")
        expected_previous = expected_hash
    expected_sequence = 0
    for record in ordered:
        if record["sequence"] != expected_sequence:
            errors.append(
                f"provenance {record['id']}: sequence {record['sequence']} "
                f"does not continue {expected_sequence}"
            )
        expected_sequence = record["sequence"] + 1
    return errors


# ---------------------------------------------------------------------------
# Validation and generation
# ---------------------------------------------------------------------------


def load_json(path: Path) -> dict:
    with path.open("r", encoding="utf-8") as handle:
        return json.load(handle)


def dump_json(path: Path, value) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8") as handle:
        json.dump(value, handle, indent=2, ensure_ascii=False)
        handle.write("\n")


def schema_validator(schema_path: Path):
    try:
        import jsonschema  # type: ignore
    except ImportError:
        return None
    return jsonschema.Draft202012Validator(load_json(schema_path))


def build_entries() -> tuple[list[dict], list[str]]:
    entries: list[dict] = []
    errors: list[str] = []
    provenance_sources: list[tuple[str, dict]] = []

    for vector_id, contract, source_name, tag in VECTORS:
        source_path = ROOT / source_name
        if not source_path.is_file():
            errors.append(f"{vector_id}: missing source {source_name}")
            continue
        source = load_json(source_path)
        expected_schema, schema_name = CONTRACT_SCHEMAS[contract]
        if source.get("schema") != expected_schema:
            errors.append(
                f"{vector_id}: schema is {source.get('schema')!r}, expected {expected_schema!r}"
            )

        validator = schema_validator(ROOT / schema_name)
        if validator is not None:
            for issue in sorted(validator.iter_errors(source), key=lambda item: str(list(item.path))):
                errors.append(f"{vector_id}: schema error at {list(issue.path)}: {issue.message}")

        cbor = encode_document(source, tag)
        digest = hashlib.sha256(cbor).hexdigest()
        cbor_path = source_path.with_suffix(".cbor.hex")
        entry = {
            "id": vector_id,
            "contract": contract,
            "schema": expected_schema,
            "source": source_name,
            "cbor": str(cbor_path.relative_to(ROOT)),
            "sha256": digest,
            "bytes": len(cbor),
        }
        if tag is not None:
            entry["tag"] = tag
        entries.append(entry)

        if contract == "provenance-record":
            provenance_sources.append((vector_id, source))

    if provenance_sources:
        errors.extend(verify_provenance([source for _, source in provenance_sources]))

    entries.sort(key=lambda entry: entry["id"])
    return entries, errors


def check(entries: list[dict], errors: list[str]) -> list[str]:
    for entry in entries:
        cbor_path = ROOT / entry["cbor"]
        if not cbor_path.is_file():
            errors.append(f"{entry['id']}: missing {entry['cbor']}")
            continue
        text = cbor_path.read_text(encoding="utf-8").strip()
        try:
            raw = bytes.fromhex(text)
        except ValueError:
            errors.append(f"{entry['id']}: {entry['cbor']} is not valid hex")
            continue
        source = load_json(ROOT / entry["source"])
        expected = encode_document(source, entry.get("tag"))
        if raw != expected:
            errors.append(f"{entry['id']}: {entry['cbor']} does not match deterministic encoding")
        digest = hashlib.sha256(raw).hexdigest()
        if digest != entry["sha256"]:
            errors.append(
                f"{entry['id']}: SHA-256 mismatch (expected {entry['sha256']}, found {digest})"
            )
        if len(raw) != entry["bytes"]:
            errors.append(f"{entry['id']}: byte length mismatch")

    if not MANIFEST_PATH.is_file():
        errors.append("vectors/manifest.json is missing")
        return errors
    manifest = load_json(MANIFEST_PATH)
    if manifest.get("vectors") != entries:
        errors.append("vectors/manifest.json is stale; run with --write")

    listed = {entry["source"] for entry in entries}
    for path in sorted(VECTORS_DIR.rglob("*.json")):
        relative = str(path.relative_to(ROOT))
        if relative != "vectors/manifest.json" and relative not in listed:
            errors.append(f"unreferenced vector source: {relative}")
    return errors


def write(entries: list[dict]) -> None:
    for entry in entries:
        source = load_json(ROOT / entry["source"])
        cbor = encode_document(source, entry.get("tag"))
        cbor_path = ROOT / entry["cbor"]
        cbor_path.parent.mkdir(parents=True, exist_ok=True)
        cbor_path.write_text(cbor.hex() + "\n", encoding="utf-8")
    manifest = {
        "schema": "origin.contract-vectors/v1",
        "encoding": "RFC8949-deterministic",
        "hash": "sha256",
        "vectors": entries,
    }
    dump_json(MANIFEST_PATH, manifest)


def verify_examples() -> list[str]:
    """Check that examples parse and that the provenance examples agree."""
    errors: list[str] = []
    chain_path = EXAMPLES_DIR / "provenance-chain.jsonl"
    run_path = EXAMPLES_DIR / "harness-run.jsonl"

    chain: list[dict] = []
    if chain_path.is_file():
        for line_number, line in enumerate(chain_path.read_text(encoding="utf-8").splitlines(), 1):
            if not line.strip():
                continue
            try:
                chain.append(json.loads(line))
            except json.JSONDecodeError as issue:
                errors.append(f"{chain_path.name}:{line_number}: {issue.msg}")
        errors.extend(verify_provenance(chain))

    if run_path.is_file():
        run: list[dict] = []
        for line_number, line in enumerate(run_path.read_text(encoding="utf-8").splitlines(), 1):
            if not line.strip():
                continue
            try:
                run.append(json.loads(line))
            except json.JSONDecodeError as issue:
                errors.append(f"{run_path.name}:{line_number}: {issue.msg}")
        by_id = {record["id"]: record for record in chain}
        for event in run:
            if event.get("stage") != "provenance":
                continue
            payload = event.get("payload", {})
            record = by_id.get(payload.get("recordId"))
            if record is None:
                errors.append(
                    f"{run_path.name}: provenance event references unknown record "
                    f"{payload.get('recordId')!r}"
                )
                continue
            for field in ("action", "hash", "previousHash"):
                if payload.get(field) != record.get(field):
                    errors.append(
                        f"{run_path.name}: provenance event {field} does not match "
                        f"{record['id']}"
                    )

    for path in sorted(EXAMPLES_DIR.glob("*.json")):
        try:
            load_json(path)
        except json.JSONDecodeError as issue:
            errors.append(f"{path.name}: {issue.msg}")
    return errors


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--check", action="store_true", help="verify vectors and manifest (default)")
    mode.add_argument("--write", action="store_true", help="regenerate hex files and manifest")
    args = parser.parse_args()

    entries, errors = build_entries()
    if args.write:
        write(entries)
        entries, errors = build_entries()
    errors = check(entries, errors)
    errors.extend(verify_examples())

    if errors:
        for error in errors:
            print(f"error: {error}", file=sys.stderr)
        return 1

    if schema_validator(ROOT / "schemas/provenance-record.schema.json") is None:
        print("note: jsonschema not installed; JSON Schema validation skipped", file=sys.stderr)
    print(f"ok: {len(entries)} vectors, {sum(entry['bytes'] for entry in entries)} CBOR bytes")
    for entry in entries:
        print(f"  {entry['id']:<28} {entry['bytes']:>5} bytes  {entry['sha256']}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
