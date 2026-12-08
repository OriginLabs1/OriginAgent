# Architecture — Origin Agent v0.0.4

## 1. Shape

Origin Agent is a single native Android application with a deliberately small, layered core.
The UI never talks directly to tools or engines; everything goes through the
**Universal Intelligence Harness (OUIH)**.

```
┌──────────────────────────────────────────────────────────────┐
│ Satin UI over Material You (Compose)                          │
│ Chat · Tasks · Make · Channels · Tools · Memory · Trust       │
└───────────────────────────┬──────────────────────────────────┘
                            │ AgentViewModel (state + intents)
┌───────────────────────────▼──────────────────────────────────┐
│ UniversalIntelligenceHarness                                 │
│  Planner → Authorizer → ToolRegistry → Verifier → Ledger     │
└───────┬──────────────┬──────────────┬──────────────┬──────────┘
        │              │              │              │
   MemoryStore   KnowledgeBase   EngineRegistry   NativeBridge
   (JSONL)        (JSONL)        (adapters)       (C/C++ JNI)
```

## 2. Execution contract

The same ten stages apply to every consequential action. The machine-readable envelope lives in
[`origin-contracts/schemas/harness-stage-event.schema.json`](../origin-contracts/schemas/harness-stage-event.schema.json).

| # | Stage | Artifact | Failure behavior |
|---|---|---|---|
| 1 | Observe | `Observation` (source, channels, redactions) | Record what was seen; never widen scope |
| 2 | Understand | Normalized goal, entities, confidence | Decline honestly when the goal is unclear |
| 3 | Intent | `Intent` (source, text, timestamp) | Reject malformed input |
| 4 | Plan | `Plan` (ordered `PlanStep`s, risk) | Emit `Rejected` event |
| 5 | Authorize | `AuthorizationDecision` per step | Step is `BLOCKED`; no execution |
| 6 | Execute | `ToolResult` or `GenerationResult` | `FAILED` with typed error |
| 7 | Verify | `Verification` (checks + verdict) | `ATTEMPTED`, never `VERIFIED` |
| 8 | Persist | Memory entries | Keep result, report persistence error |
| 9 | Provenance | Hash-chained `ProvenanceRecord`s | Chain stays verifiable |
| 10 | Result | `HarnessResult` + final answer | User sees exactly what happened |

**Attempted ≠ verified.** The UI renders these states distinctly and never claims success
for a blocked or failed action. Observe, Understand and Intent still produce the same event
envelope so a run can be replayed end to end.

## 3. Intelligence layers

### 3.1 Model-centric intelligence (primary)
Natural-language intelligence is model-driven: models interpret, reason, plan and respond.
Origin Agent is probabilistic and adaptive by design. It may use one model or several,
local or remote, and may select strategy by capability, context, latency and resource budget.
Deterministic native tooling is not a requirement of the architecture.

### 3.2 Agentic capability surfaces (optional)
Tools, APIs, applications and workflows are optional capability surfaces a model may invoke.
They are not the identity of the agent and not a prerequisite for usefulness. Capability use is
bounded by permissions, consent, resource limits and security boundaries.

### 3.2 Real AI engines
`InferenceEngine` is the only contract the harness knows. Chat-capable adapters:
- `LlamaEngine` — the five downloadable GGUF models and compatible imported GGUFs, executed by
  the bundled MIT llama.cpp AAR (`LlamaRuntime` serialises one resident model at a time).
- `OpenAiCompatibleEngine` — real `/v1` endpoints the user configures (including local
  Ollama/LM Studio servers), gated by the Web access switch.
- Future engines must implement the same interface and pass the same availability checks.

`isAvailable()` performs real feature detection: native library load, verified weight file and
published size. Built-in web templates are candidates only until the user saves a config; an
added adapter is available only once added. Missing libraries or weights return
`GenerationResult.Unavailable` / `Failure`; the harness reports a typed error and there is
**no rule-based fallback**.

### 3.2a Verified model installation
`ModelDownloadManager` streams a GGUF over HTTPS to app-private storage, resumes a valid `.part`
file with a checked `Range` request, retries interrupted transfers with friendly progress, and
checks the published size and SHA-256 before promoting it. Failed or cancelled downloads are
never selectable; cancellation never reports a failure and never discards a valid partial.
No weight file is bundled. A user-owned GGUF may be imported through the document picker:
`ImportedModelStore` validates the header, hashes it while copying into app-private storage
and exposes it as a real local engine. Both kinds coexist and switching is a local preference.

### 3.3 Native C/C++ layer
`src/main/cpp` contains a dependency-free library for provenance hashing, canonicalization
and intent normalization, exposed through JNI. Kotlin implementations mirror it as a
fallback, so the APK remains functional even if the native library is absent. The native
structural check accepts both legacy FNV-1a (16 hex) and SHA-256 (64 hex) hashes; Kotlin remains
authoritative for version-2 records.

### 3.4 Provenance and credentials
- **Provenance v2.** New records use SHA-256 over a canonical, length-prefixed payload
  reconstructed from `id`, `action`, `actor`, `subjectId`, `details`, `timestamp` and
  `previousHash`. A cached `payload` is never trusted on read, so editing any field invalidates
  the record. Legacy FNV-1a records still verify, and the chain never appends across a damaged line.
- **Credentials at rest.** Remote adapter API keys are encrypted with AES-256-GCM under a
  non-exportable Android Keystore key (`v1:` prefix). Legacy plaintext values are read once and
  re-encrypted on the next save; if encryption is unavailable the value is removed rather than
  stored in clear text.

## 4. Data model

| Store | Format | Location | Portability |
|---|---|---|---|
| Memory | JSONL | `filesDir/origin/memory.jsonl` | Full JSON export |
| Knowledge | JSONL | bundled assets + user file | Plain text/JSON |
| Provenance | JSONL hash chain | `filesDir/origin/provenance.jsonl` | Verifiable offline |
| Model weights | GGUF | `filesDir/models`, `filesDir/imported-models` | Downloaded or imported, SHA-256 verified; not exported |
| Duet workspace | JSONL | `filesDir/duet` | Tasks, channels and local draft pages |
| Preferences | SharedPreferences | app-private | Included in export |

No records leave the device unless the user explicitly shares an export.

## 5. UI system

- **Satin v1** design system over Material You: warm-paper neutrals, a single Lime action accent
  (from Origin Browser), Patina reserved for success/verified, quiet cards, status-only colours,
  short paragraph replies and a floating four-tab dock. Canonical tokens live in
  [`origin-design/tokens/satin.tokens.json`](../origin-design/tokens/satin.tokens.json).
- Dynamic color on Android 12+ remains user-controlled and is now off by default; the Lime accent
  and Satin status semantics stay stable regardless of wallpaper tint.
- New primitives live in `ui/components/DuetKit.kt`; workspace screens live in
  `ui/screens/DuetScreens.kt`; the **Model Chamber** lives in
  `ui/screens/ModelLibraryDialog.kt`; legacy secondary dialogs remain in `ui/screens/Screens.kt`;
  navigation and global dialogs live in `MainActivity.kt`.
- Motion: the mic orb's spring pulse only while listening; disabled by Reduce motion.
- Accessibility: semantic labels, verified/attempted distinction, AA-tested contrast for both palettes.
- Full token and rationale reference: [`DESIGN_SYSTEM.md`](DESIGN_SYSTEM.md).

## 6. Build and distribution

- Gradle wrapper + pinned plugin versions for reproducible builds.
- CI builds, tests and attaches a minified release APK to GitHub Releases on tags.
- Release signing is environment-driven (`ORIGIN_KEYSTORE_*`); without it the build falls back to
  the debug key and warns, so an APK is publishable only when `apksigner` shows the release
  certificate. See [`SIGNING.md`](SIGNING.md).
- F-Droid metadata mirrors the build. **Google Play is deliberately excluded.**

## 7. Shared artifacts

These staging directories are intended to become shared repositories as OriginStudio grows.
They are contracts, not app dependencies; the app may implement them incrementally.

| Artifact | Contents | Status |
|---|---|---|
| [`origin-design/`](../origin-design/README.md) | Satin tokens, component specs, Model Chamber UX | Seeded |
| [`origin-contracts/`](../origin-contracts/README.md) | 10-stage events, adapter manifest, capability call, model catalogue, provenance record, CDDL contracts, deterministic-CBOR golden vectors, examples | Seeded |

## 8. Architecture decisions

- [ADR-0001: Rust kernel and a CBOR/COSE truth layer](decisions/0001-rust-kernel-cbor.md) —
  Rust owns the trust-critical kernel; deterministic CBOR, CDDL, COSE and CBOR-LD form the
  machine truth and interop layers.

## 9. Invariants (tests enforce these)

1. No tool executes without an authorization decision.
2. Provenance chain verifies after a clean round trip and fails after any field edit or reorder.
3. Unknown tools are rejected; unavailable AI engines report typed errors with no deterministic chat fallback.
4. Offline tools produce identical results with and without network.
5. Export contains all user-created memory and provenance records.
6. Credentials are never persisted in plain text; a failed encryption removes the value.
