# CDDL Contracts

Normative machine-readable definitions for Origin contracts.

- **Encoding:** deterministic CBOR, [RFC 8949 §4.2.1](https://www.rfc-editor.org/rfc/rfc8949#section-4.2.1)
- **Schema language:** [CDDL, RFC 8610](https://www.rfc-editor.org/rfc/rfc8610)
- **Signatures:** [COSE, RFC 9052](https://www.rfc-editor.org/rfc/rfc9052)
- **Sequences:** [CBOR Sequences, RFC 8742](https://www.rfc-editor.org/rfc/rfc8742)

`schemas/*.schema.json` describes the same documents for JSON consumers. CDDL is the wire
contract; JSON Schema is the JSON surface. A change to one must move the other and add a
golden vector.

## Files

| File | Defines |
|---|---|
| `origin-common.cddl` | Shared hashes, timestamps, versions, enums and object aliases |
| `harness-stage-event.cddl` | `origin.harness.event/v1`, all ten stage variants |
| `provenance-record.cddl` | `origin.provenance/v2`, legacy-compatible chain record |
| `adapter-manifest.cddl` | `origin.adapter/v1`, capabilities, isolation and network policy |
| `capability-call.cddl` | `origin.capability.call/v1`, request and result envelopes |
| `model-catalog.cddl` | `origin.model-catalog/v1`, model entries and evidence |

All files share one CDDL namespace. Load `origin-common.cddl` first, or concatenate it with
the contract file when a tool requires a single input.

## Deterministic encoding rules

1. Use definite-length strings, byte strings, arrays and maps.
2. Encode integers in the shortest form.
3. Encode floating-point values in the shortest form that preserves the value.
4. Sort map keys by the bytewise lexicographic order of their deterministic encodings.
5. Do not use indefinite-length items or undefined values.
6. Carry a `schema` identifier in every top-level document.
7. Do not depend on JSON property order, whitespace or escaping.

These rules make the encoded bytes stable across languages and safe to hash or sign.

## Tags

Tags are optional transport envelopes. Storage may use the bare map.

| Tag | Type | Definition |
|---:|---|---|
| `60001` | Harness stage event | `harness-stage-event-envelope` |
| `60002` | Capability call | `capability-call-envelope` |
| `60003` | Provenance record | `provenance-record-envelope` |
| `60004` | Adapter manifest | `adapter-manifest-envelope` |
| `60005` | Model catalogue | `model-catalog-envelope` |

Tags prevent a decoder from confusing an Origin document with an arbitrary map that happens
to share field names. They do not replace schema validation.

## Golden vectors

[`../vectors/`](../vectors/README.md) holds source JSON, canonical CBOR bytes as lowercase
hex, and SHA-256 of those bytes. Vectors are the cross-language oracle: a Rust, Kotlin or
TypeScript encoder that disagrees with a vector is wrong.

```bash
python3 ../scripts/validate_vectors.py --check
```

## Validation tools

- Ruby `cddl` gem: parse and validate CDDL.
- `cddl-codegen`: generate types for selected targets.
- `cbor-diag`: diagnose and pretty-print CBOR.
- `cargo-fuzz` / `proptest`: fuzz decoders and round-trip every type.

## CBOR-LD

CBOR-LD is deliberately **not** defined here. It is an interop projection for linked-data
exchange, documented in [ADR-0001](../../docs/decisions/0001-rust-kernel-cbor.md). Internal
events, storage and signatures use deterministic CBOR only.

## Versioning

- Additive optional fields are compatible within a major schema version.
- Renaming, removing or changing the meaning of a field requires a new major version.
- Readers must reject unknown major versions explicitly.
- A contract change is complete only when CDDL, JSON Schema, vectors and consuming code move
  together.
