# Golden Vectors

Cross-language conformance vectors for Origin contracts.

Each vector is three things:

| File | Meaning |
|---|---|
| `*.json` | Human-readable source document |
| `*.cbor.hex` | Deterministic CBOR encoding, lowercase hex |
| `manifest.json` | SHA-256 and byte length of every encoding |

The source JSON is **not** the signed or hashed form. The CBOR bytes are.

## Why

A contract is not real until two independent implementations produce the same bytes. These
vectors pin:

- deterministic map-key ordering (bytewise lexicographic of encoded keys);
- shortest integer and float encodings;
- definite-length strings, arrays and maps;
- optional-field omission rather than null;
- tagged envelopes where a tag is declared;
- the provenance v2 canonical hash chain.

A Rust, Kotlin or TypeScript encoder that disagrees with a vector is wrong. Golden vectors
are the oracle; prose is not.

## Verify

```bash
python3 origin-contracts/scripts/validate_vectors.py --check
```

`--check` verifies that:

- every source JSON still encodes to the stored hex;
- every SHA-256 and byte length matches the manifest;
- every provenance record recomputes its v2 canonical hash and links to the previous record;
- no vector source is unreferenced.

If `jsonschema` is installed, sources are also validated against `../schemas/*.schema.json`.
The check works without third-party Python packages.

## Regenerate

```bash
python3 origin-contracts/scripts/validate_vectors.py --write
```

Regeneration rewrites every `.cbor.hex` and `manifest.json`. Review the diff: a changed
vector is a contract change, not a formatting change.

## Coverage

| Vector | Contract | Exercises |
|---|---|---|
| `harness.observe` | `origin.harness.event/v1` | Empty arrays, optional actor |
| `harness.plan` | `origin.harness.event/v1` | Nested steps, optional booleans and input |
| `harness.authorize` | `origin.harness.event/v1` | Policy decision, no consent |
| `harness.result` | `origin.harness.event/v1` | Verified result, empty warnings |
| `tagged.harness.observe` | `origin.harness.event/v1` | CBOR tag `60001` envelope |
| `provenance.genesis` | `origin.provenance/v2` | Zero previous hash, cached payload |
| `provenance.chained` | `origin.provenance/v2` | Real chained SHA-256 |
| `adapter.calendar` | `origin.adapter/v1` | Capabilities, effects, network policy |
| `capability.call` | `origin.capability.call/v1` | Authorization, deadline, dry run |
| `capability.result` | `origin.capability.call/v1` | Output, verification, provenance link |
| `catalog.local` | `origin.model-catalog/v1` | Licences, runtime, evidence |

## What is deliberately absent

- **CBOR-LD vectors.** CBOR-LD is an interop projection, not a core wire format. It will get
  its own vectors when a real federation profile exists.
- **Signatures.** The example signatures are placeholders. COSE vectors arrive with the
  signing implementation, not before.
- **Private data.** Every vector is synthetic.

## Adding a vector

1. Add the source JSON under the matching contract directory.
2. Add an entry to `VECTORS` in `scripts/validate_vectors.py`.
3. Run `--write`.
4. Review the hex and manifest diff.
5. Update the coverage table.

A vector without a contract change is welcome. A contract change without a vector is not.
