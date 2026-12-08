# ADR-0001: Rust kernel and a CBOR/COSE truth layer

- **Status:** Accepted
- **Scope:** Origin Agent and OriginStudio
- **Supersedes:** none
- **Related:** [`docs/blueprints/ORIGIN_AGENT_BLUEPRINT_v1.0.0.md`](../blueprints/ORIGIN_AGENT_BLUEPRINT_v1.0.0.md), [`docs/blueprints/ORIGIN_STUDIO_BLUEPRINT_v1.0.0.md`](../blueprints/ORIGIN_STUDIO_BLUEPRINT_v1.0.0.md), [`origin-contracts/`](../../origin-contracts/README.md)

## Context

Origin Agent and OriginStudio share a trust contract: every consequential action is planned,
authorized, executed, verified, persisted, recorded and attributed. The current Android
implementation proves the product shape, but trust-critical seams are duplicated or
language-bound: provenance canonicalization, hashing, credential handling, policy and the
event log live in Kotlin, while the long-term Studio body needs the same semantics off-device.

A second constraint is longevity. Contracts must remain verifiable by tools that did not
exist when the record was written. JSON is the right human and web format, but it is a poor
signed and hashed format: number handling, map ordering and escaping make canonicalization
fragile. The project needs one machine truth layer with standard canonical encoding,
standard signatures and language-neutral schema definitions.

## Decision

### 1. Rust is the kernel, not the paint

Use Rust for the shared, trust-critical core:

- domain types and the ten-stage state machine;
- provenance, hashing and canonicalization;
- policy evaluation and consent decisions;
- capability bus, adapter manifests and isolation;
- event store, export and verification;
- the Studio runtime/daemon (PTY, process supervision, scoped filesystem, git, artifacts).

Keep the product bodies native:

- **Origin Agent:** Kotlin + Jetpack Compose on Android, calling the kernel through UniFFI.
- **OriginStudio:** a Rust local daemon (`origind`) with a Compose body on Android and
  desktop. A Rust-native UI is a later, evidence-based option, not a prerequisite.

Do not rewrite llama.cpp. GGUF inference remains behind a stable FFI boundary.

### 2. One model, three encodings

```text
Rust domain types (single source of truth)
   ├─ JSON / JSONL        humans, web, debugging, export
   ├─ Deterministic CBOR  wire, storage, hashing, signing
   └─ CBOR-LD             semantic interop, credentials, federation
```

- **JSON / JSONL** stays the readable export and web format.
- **Deterministic CBOR** (RFC 8949 §4.2.1) is the canonical machine format for contracts,
  hashes, signatures and event logs.
- **CBOR-LD** is a boundary profile for linked-data exchange, never the hot path.

### 3. Contracts are CDDL-first

`origin-contracts/cddl/` is the normative wire contract. Rust types, Kotlin bindings and
future TypeScript consumers implement the same CDDL. JSON Schema remains the contract for
JSON consumers and is kept in lockstep.

Every contract change ships with:

- updated CDDL;
- updated JSON Schema where the JSON surface changes;
- updated golden vectors under `origin-contracts/vectors/`;
- a migration note and a schema version decision.

Golden vectors are the cross-language test oracle: source JSON, deterministic CBOR bytes and
their SHA-256. A parser that disagrees with a vector is wrong.

### 4. Signatures are COSE, not JSON

Sign **deterministic CBOR bytes**, never JSON text.

- Adapter manifests and catalogue entries use **COSE_Sign1** (RFC 9052).
- Provenance checkpoints use COSE_Sign1 over a chain head.
- Device identity uses a hardware-backed P-256 key where Android Keystore supports it
  (COSE `ES256`); portable publisher and session keys use Ed25519 (COSE `EdDSA`).
- Publisher identity uses `did:key`; organisation identity may use `did:web` later.
- Releases are signed with cosign and carry SLSA provenance and a CycloneDX SBOM.

### 5. Integrity uses BLAKE3 and SHA-256 together

- **BLAKE3 + Bao** is the internal content-addressing and verified-streaming format. It lets
  Model Chamber verify a resumable download chunk-by-chunk instead of trusting the final byte.
- **SHA-256** remains mandatory on published artifacts, model catalogues and provenance
  records for compatibility with existing claims and verifiers.
- A record or artifact may carry both; neither replaces the other silently.

### 6. Provenance v3

Version 2 remains verifiable. New records move to v3 when the Rust kernel owns the writer:

```text
h = SHA-256( 0x01 || "origin.provenance.v3" || u64(len(cbor)) || cbor )
```

`cbor` is the deterministic encoding of every field except `hash` and `signature`. The
domain-separation prefix prevents cross-protocol replay. The chain still carries
`previousHash`; checkpoints may be signed. A v3 writer must never append over a damaged or
unverifiable history.

### 7. CBOR-LD is a projection, not a foundation

Use CBOR-LD only where shared meaning matters:

- verifiable credentials and publisher attestations;
- capability descriptors exchanged with other ecosystems;
- provenance evidence bundles for auditors;
- model catalogue federation where licence and model-family terms are linked data.

Rules:

- pin and hash every JSON-LD context; never resolve contexts at runtime;
- bundle the CBOR-LD dictionary;
- sign canonical CBOR, then project to CBOR-LD;
- never use CBOR-LD for internal events, settings or UI state.

## Architecture

```text
Kotlin / Compose body
        │  UniFFI
Rust kernel
  ├─ origin-domain        ten-stage state machine, typed outcomes
  ├─ origin-contracts     CDDL types, codecs, golden-vector tests
  ├─ origin-crypto        SHA-256, BLAKE3/Bao, COSE, did:key
  ├─ origin-store         SQLite WAL + FTS5, CBOR records, JSONL export
  ├─ origin-policy        Cedar policies, consent outcomes
  ├─ origin-capability    UTCP native, MCP adapter, WASM host
  └─ origin-harness       planner, authorizer, verifier, provenance
        │
WASM component (wasmi on Android, Wasmtime on desktop)
        │  explicit WASI capabilities only
Third-party adapter
```

### Isolation tiers

| Tier | Mechanism | Default use |
|---|---|---|
| 0 | In-process trusted Rust tools | First-party tools only |
| 1 | WASM component with WASI capabilities, fuel and memory limits | Third-party portable adapters |
| 2 | Scoped OS process in PRoot | CLI and package adapters |
| 3 | Remote service over pinned TLS/QUIC | External adapters |

PRoot is a compatibility boundary, not a kernel-grade sandbox. The UI and documentation
must say so.

### Store

- SQLite in WAL mode is the primary store for events, provenance and searchable memory.
- CBOR is stored in BLOBs; extracted columns are indexed; FTS5 handles text search.
- An append-only **CBOR Sequence** (RFC 8742) is the portable log/export format. Frames carry
  a length and CRC32C so a damaged tail is detectable and truncatable.
- JSONL export remains available and lossless for human use.

### Policy

Use **Cedar** for authorization. Policies are versioned, hashed and referenced by provenance
records. A policy decision may be `granted`, `denied`, `not_required` or `pending`; consent
remains a separate, explicit user action. Cedar never replaces the consent UX.

## Consequences

### Implementation status

- **R0 complete:** CDDL contracts, deterministic-CBOR golden vectors, provenance-chain
  validation and a dependency-free checker are in `origin-contracts/`, and CI runs the check.
- **R1 onward pending:** the Rust kernel is not yet in the build.

### Positive

- One trust implementation for Agent and Studio; no forked verification logic.
- Canonical, compact, binary-safe records that are cheaper to hash, sign and stream.
- Cross-language conformance is testable with golden vectors before any rewrite lands.
- Third-party code can be isolated without adopting containers or a server.
- The same kernel can ship on Android, desktop, CLI and WASM targets.

### Negative

- A Rust toolchain, NDK cross-compilation and UniFFI codegen enter the build.
- APK size grows; the size budget must be measured, not assumed.
- CBOR debugging is less pleasant than JSON; JSONL export and diagnostic tooling are required.
- CDDL and JSON Schema must be kept in lockstep until generation is proven.
- Wasmtime JIT may be unsuitable on some Android kernels; `wasmi` is the portable fallback.

### Mitigations

- Start with a narrow Rust crate and shadow-mode parity tests; do not big-bang rewrite.
- Gate every migration phase on byte-identical output or explicit contract evidence.
- Keep JSON export and a `origin-inspect` CLI for humans.
- Fuzz every decoder and manifest parser; run `cargo-audit`, `cargo-deny` and `cargo-vet`.
- Measure startup, memory and APK size on the reference device before expanding scope.

## Migration phases

Each phase exits on evidence, not on a calendar.

| Phase | Move | Exit evidence |
|---|---|---|
| **R0** | CDDL contracts, golden vectors, ADR | Vectors validate; Rust/Kotlin/TS can consume the same bytes |
| **R1** | Provenance and crypto in Rust behind UniFFI, shadow mode | Byte-identical output on a corpus and fuzz targets |
| **R2** | SQLite + CBOR Sequence event store | Migration, export and crash-recovery parity |
| **R3** | Cedar policy engine | Decision parity on the full policy corpus |
| **R4** | Capability bus, WASM host, MCP adapter | Isolation, policy and provenance tests |
| **R5** | Studio `origind` runtime | Real project run with scoped PTY/FS/git and evidence |
| **R6** | COSE manifests, signed checkpoints, CBOR-LD interop | An external verifier accepts an evidence bundle |
| **R7** | Desktop/CLI from the same crates | Same kernel, no forked trust logic |

## Alternatives considered

| Alternative | Why not |
|---|---|
| Rewrite both products entirely in Rust | Sacrifices Compose/Material You, accessibility and Android tooling for no trust gain |
| Keep Kotlin as the trust core | Duplicates logic in Studio; weaker FFI/WASM story; harder to run off-device |
| Protobuf or FlatBuffers as the truth format | Not self-describing, no COSE/CBOR-LD ecosystem, canonical determinism is not the point |
| MessagePack | Not IETF-standardised for these needs; no CDDL/COSE/CBOR-LD path |
| Sign JSON with JCS | Number and canonicalization edge cases; binary payloads need escaping |
| Blockchain or tokens | Adds consensus and speculation without improving local verifiability |
| Dedicated vector database | Another store to secure; SQLite + FTS5 + optional `sqlite-vec` is enough |
| Full CBOR-LD internals | Tooling and debugging cost with no benefit for local hot paths |
| Rewrite llama.cpp in Rust | Discards mature quantization, ARM kernels and GGUF compatibility |

## References

- RFC 8949 — Concise Binary Object Representation (CBOR), including deterministic encoding
- RFC 8610 — Concise Data Definition Language (CDDL)
- RFC 8742 — CBOR Sequences
- RFC 9052 / RFC 9053 — COSE structures and algorithms
- W3C Verifiable Credentials Data Model and Data Integrity
- WASI Preview 2 and the WebAssembly Component Model
- Cedar policy language
- BLAKE3 and Bao verified streaming
- SQLite WAL, FTS5 and `sqlite-vec`
