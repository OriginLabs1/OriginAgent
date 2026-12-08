# Origin Contracts

> **Status:** Draft 0.1.0 — the shared contract surface for Origin Agent and OriginStudio.
> **Staging home:** this directory. It is designed to move to `OriginLabs1/origin-contracts` unchanged.
> **Rule:** contracts are versioned, language-agnostic and owned by neither product.

Origin Agent is the kernel; OriginStudio is the body. They communicate through these contracts,
not through shared implementation details. A contract change is a product change and requires a
version bump plus a migration note.

---

## 1. The 10-stage execution contract

Every consequential action is recorded as an append-only sequence of stage events:

```
Observe → Understand → Intent → Plan → Authorize → Execute → Verify → Persist → Provenance → Result
```

| # | Stage | Question | Required payload |
|---:|---|---|---|
| 1 | `observe` | What declared context is available? | `source`, `channels`, `redactions` |
| 2 | `understand` | What did the user mean? | `goal`, `normalized`, `confidence`, `method` |
| 3 | `intent` | What goal is committed? | `intentId`, `text`, `source` |
| 4 | `plan` | What steps achieve it, at what risk? | `planId`, `summary`, `steps` |
| 5 | `authorize` | Is each step permitted, by whom? | `planId`, `stepId`, `decision`, `reason`, `scopes` |
| 6 | `execute` | Run it through an adapter | `stepId`, `toolId`, `status` |
| 7 | `verify` | Did it actually work? | `stepId`, `passed`, `checks` |
| 8 | `persist` | What should be remembered? | `store`, `entries` |
| 9 | `provenance` | Can we prove what happened? | `recordId`, `action`, `hash`, `previousHash` |
| 10 | `result` | What does the user see? | `answer`, `verified`, `engineId` |

Rules:

- A stage may be trivial, but it is never absent from the log.
- `understand` is inspectable and correctable. Low confidence must produce a `clarify` state.
- `observe` is privacy-bounded: only declared channels, with redactions recorded.
- `authorize` can `block` or `refuse`; both are first-class outcomes, not errors.
- `attempted` is never reported as `verified`.
- The result is a summary of the log, not a replacement for it.

The event envelope is [`schemas/harness-stage-event.schema.json`](schemas/harness-stage-event.schema.json).
A complete example run is [`examples/harness-run.jsonl`](examples/harness-run.jsonl).

---

## 2. The adapter contract

An adapter is a signed, versioned package of capabilities. The domain never learns a protocol.

```
CapabilityPort (domain)
   ├── UTCP 1.1 adapter      → native HTTP/CLI/text/local tools
   ├── MCP adapter           → third-party servers and ecosystem reach
   ├── Android Intent adapter→ device capabilities and App Actions
   ├── PRoot CLI adapter     → Debian userland shared with OriginStudio
   └── HTTP/OpenAPI adapter  → documented remote APIs
```

Every adapter publishes an [`adapter-manifest`](schemas/adapter-manifest.schema.json) with:

- identity, version, protocol and publisher key;
- capabilities with input/output JSON Schemas, risk, scopes, effects, idempotency and timeout;
- an isolation tier and a network policy;
- a content hash, source and publisher signature;
- a license, minimum app version and channel.

Lifecycle:

```
discover → fetch → verify signature + hash → quarantine → inspect → user enables
        → active → audit → update (re-verify) → revoke / uninstall
```

Never auto-enable. Never auto-run. Adapters cannot authorize themselves. The policy engine
always sits above the transport, whether that transport is UTCP or MCP.

Capability calls and results use [`capability-call.schema.json`](schemas/capability-call.schema.json).

---

## 3. Model catalogue contract

The Model Chamber consumes a signed catalogue described by
[`model-catalog.schema.json`](schemas/model-catalog.schema.json). A model card is a factual
record, not marketing: source, license, quantization, size, SHA-256, fit inputs, runtime and
channel. Expected performance is optional and must name the reference device and measurement.

---

## 4. Provenance contract

Provenance records use [`provenance-record.schema.json`](schemas/provenance-record.schema.json):

- Version 2 uses SHA-256 over a canonical, length-prefixed payload reconstructed from the
  stored fields, so editing a field invalidates the record even if the stored payload is untouched.
- `previousHash` links records into an append-only chain.
- An optional device-bound HMAC signature adds tamper evidence on the originating device.
- Version 1 (legacy FNV-1a) records remain readable for continuity; new records are version 2.
- Verification fails closed on malformed, missing or reordered records.

Portable exports carry the hash chain. A device-bound signature is device attestation, not a
portable proof; the UI must say which one it is showing.

---

## 5. Versioning and compatibility

- Every document has a `schema` field, for example `origin.harness.event/v1`.
- Additive fields are backward-compatible within a major version.
- Removing or renaming a field, or changing meaning, requires a new major version.
- Readers must reject unknown major versions explicitly; they must not guess.
- Schemas use JSON Schema 2020-12.
- Examples are normative enough to test against; keep them valid.

| Contract | Schema id |
|---|---|
| Harness stage event | `origin.harness.event/v1` |
| Adapter manifest | `origin.adapter/v1` |
| Capability call | `origin.capability.call/v1` |
| Model catalogue | `origin.model-catalog/v1` |
| Provenance record | `origin.provenance/v2` |

---

## 6. Validation

```bash
# JSON syntax
python3 -m json.tool schemas/harness-stage-event.schema.json > /dev/null

# Optional, when a JSON Schema validator is available
check-jsonschema --schemafile schemas/adapter-manifest.schema.json examples/adapter-manifest.json
```

A contract change is complete only when the schema, the example and the consuming code move
together. Do not add a field to production code without adding it here first.

---

## 7. Relationship to UTCP and MCP

- **UTCP 1.1** is the native manifest language for local and device capabilities. It requires no
  server process, which fits a phone and a PRoot userland.
- **MCP** is the interop adapter for the wider ecosystem and for exposing Origin capabilities
  outward.
- Neither protocol is the security model. Origin's policy, consent, sandbox and provenance
  layers sit above both.
