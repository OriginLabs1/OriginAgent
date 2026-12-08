# Origin Agent Blueprint v1.0.0

> **Product:** Origin Agent — the sovereign, local-first AI harness for Android.
> **Status:** Approved blueprint. Canonical summary of decisions made in this session.
> **Date:** 2026-12-08 (local session date).
> **Scope:** This blueprint governs Origin Agent as the product kernel and its mobile body. It does not turn Origin Agent into OriginStudio, and it does not make cloud, a server, or a third-party platform a dependency.

## 1. One-line definition

**Origin Agent is a lightweight, universal, model-agnostic on-device agent harness that makes AI useful, trustworthy and empowering without giving up local control.**

## 2. Promise

- Useful immediately, with zero setup for deterministic tools.
- Real AI chat only with a real model, never a fake deterministic answer.
- Local-first by default: chats, notes, workspace data, provenance and credentials stay on the device unless the user explicitly exports or uses an opt-in adapter.
- Trustworthy by construction: every consequential action follows the same verifiable path.
- Small, resilient and lovable on modest hardware.

## 3. Non-negotiables

- **General-purpose.** No domain lock-in. Capabilities come from contracts, tools and adapters.
- **Model-agnostic.** No model/provider is a hard dependency. Models are replaceable adapters.
- **Offline-first.** Deterministic tools, memory, workspace and trust ledger work with no network.
- **No fake chat.** A rule-based engine may run tools and status; it never impersonates a model.
- **No silent network.** Network use is only an explicit user action (download, import source link, configured web adapter, explicit share/export).
- **No silent authority.** Consequential actions require policy and, when required, explicit consent.
- **No hidden state.** Plans, attempts, verifications, failures and provenance are inspectable.
- **No lock-in.** Plain files, JSON/JSONL, GGUF, open contracts, removable models, exportable data.
- **No Google Play dependency.** Distribution is GitHub Releases, GitHub Pages/Cloudflare Pages, source build and F-Droid metadata.
- **No dates as commitments.** Roadmap and phases are evidence-gated; no calendar durations in plans.

## 4. Product shape

| Layer | Role |
|---|---|
| **Origin Agent** | Kernel: harness, policy, provenance, model registry, capability bus, MCP/UTCP client surface, local tools. |
| **Satin UI** | Mobile body: Chat, Tasks, Make, Channels, Model Chamber, Capabilities, Memory, Trust, Settings. |
| **origin-contracts** | Shared public contracts (events, adapter manifest, capability call, model catalog, provenance record). |
| **origin-design** | Shared tokens and component/UX specs (Satin, Model Chamber). |

## 5. The 10-stage execution contract

Every consequential action follows:

```text
Observe → Understand → Intent → Plan → Authorize → Execute → Verify → Persist → Provenance → Result
```

| Stage | Must produce | Failure rule |
|---|---|---|
| Observe | Source, channels, redactions | Never widen scope |
| Understand | Normalized goal/entities/confidence | Decline honestly when unclear |
| Intent | Typed intent record | Reject malformed input |
| Plan | Ordered steps, risk, effects | Reject unplannable action |
| Authorize | Policy decision / consent | Blocked means not executed |
| Execute | Tool/model result | Typed failure, never fake success |
| Verify | Checks + verdict | Attempted is not verified |
| Persist | Memory/task/provenance write | Report persistence error, keep result |
| Provenance | Hash-chained record | Chain must remain verifiable |
| Result | User-visible answer with attribution | Always name source/model/tool |

Machine-readable envelope: `origin-contracts/schemas/harness-stage-event.schema.json`.

## 6. Architecture

```text
Satin UI (Compose, Material You)
        │
   AgentViewModel (StateFlow, single UI state)
        │
UniversalIntelligenceHarness
  Planner → Authorizer → ToolRegistry/EngineRegistry → Verifier → Ledger
        │          │            │                │           │
     Memory      Policy       Adapters         Checks     Provenance
   (JSONL)    (consent)  (local/web/MCP/UTCP) (typed)   (SHA-256 chain)
```

### Core rules

- UI never calls tools/engines directly.
- Tools are deterministic, typed, risk-labelled, and registered.
- Engines are adapters behind one interface. `isAvailable()` is truthful.
- Missing model/engine returns typed unavailable; no deterministic chat fallback.
- Imported/downloaded GGUF files are plain local artifacts; verified before activation.
- Remote adapter credentials are encrypted at rest (AES-256-GCM, Android Keystore); never exported.

## 7. Model Chamber

**Model Chamber** is the user-facing name. Localization fallback: "Model Library".

Promise: *Verified models for your device.*

Flow:

```text
fit → choose → download → verify → activate → try
```

Rules:
- Show factual evidence: publisher, license, quantization, size, RAM fit, SHA-256, source, channel, runtime/ABI.
- Expected performance is shown only with a named reference device and measurement.
- States are honest: Not downloaded, Downloading, Paused, Verifying, Ready, Active, Hash mismatch, Incompatible, Offline, Unavailable.
- A hash mismatch is quarantined and never activated.
- Agent may suggest a starter model but never downloads without consent.
- Zero-setup deterministic tools remain available before any model is installed.
- No marketplace, ratings, accounts, silent download, bundled weights, or lock-in.

Spec: `origin-design/spec/model-chamber.md`, `docs/MODEL_CHAMBER.md`.

## 8. Capability / adapter model

- **UTCP** is the native capability description/call language.
- **MCP** is an external compatibility adapter.
- The domain consumes capabilities; it never learns transport protocol details.
- Every adapter has a signed manifest: identity, publisher, version, protocol, capabilities, input/output schema, risk, scopes, effects, isolation, network policy, content hash, signature, license, channel.
- Default isolation for third-party code is process/remote, never in-process.
- Network egress is deny-by-default; allowlist only by declared policy.
- A capability call carries authorization; a result carries verification/provenance reference.

Schemas: `origin-contracts/schemas/adapter-manifest.schema.json`, `origin-contracts/schemas/capability-call.schema.json`.

## 9. Trust, provenance, security

- **Provenance v2:** SHA-256 over a canonical, length-prefixed payload reconstructed from record fields (`id, action, actor, subjectId, details, timestamp, previousHash`). Cached payload is never trusted.
- **Legacy compatibility:** v1 FNV-1a records verify; chains never append over damaged history.
- **Native checker:** accepts 16-hex (v1) and 64-hex (v2) hashes; Kotlin remains authoritative for v2.
- **Credentials:** API keys encrypted with AES-256-GCM via Android Keystore (`v1:` prefix). Legacy plaintext read once, re-encrypted on save; encryption failure removes value instead of storing plaintext.
- **Release signing:** env-driven (`ORIGIN_KEYSTORE_PATH`/`ORIGIN_KEYSTORE_BASE64` + credentials). Missing secrets fall back to debug key with warning; publishable releases require the release certificate.
- **Exports:** user-controlled; credentials masked.

## 10. Design system — Satin v1.2

- Warm paper (light) / warm graphite (dark).
- **One interactive accent:** Lime (Origin Browser family) — primary action, focus, selection.
- **Patina:** success and Verified seal only (never a button).
- **Copper:** warning / needs attention.
- **Moss:** secondary/data-viz only.
- **Ivory/ink:** warm off-white; aligned with Origin family.
- Status is never colour alone; pair with icon + label.
- Dynamic colour optional and off by default; accent and status semantics remain fixed.
- No remote fonts, no gradient identity, no decorative motion.
- Motion explains state change; respect Reduce motion.
- Touch targets >= 48 dp; AA contrast gate.

Tokens: `origin-design/tokens/satin.tokens.json`.

## 11. UX surfaces

| Surface | Purpose |
|---|---|
| Chat | Primary conversation; honest model/tool attribution; zero-setup tool answers when no model is present. |
| Tasks | Local task states and follow-through. |
| Make | Local drafts/templates, clearly labelled as drafts (not AI output unless model answered). |
| Channels | Grouping/context. |
| Model Chamber | Find/download/verify/import/activate models. |
| Capabilities | Tools, adapters, permissions, status. |
| Memory | Notes/facts, search, export, clear. |
| Trust | Timeline, authorization, provenance verification. |
| Settings | Theme, dynamic colour, motion, web access, about. |

## 12. Data and storage

| Data | Format | Location | Rule |
|---|---|---|---|
| Memory/provenance/knowledge | JSONL | app-private files | local, exportable |
| Workspace (tasks/channels/drafts) | local JSONL/prefs | app-private | local, no server |
| Model weights | GGUF | app-private models dirs | downloaded/imported, SHA-256 verified, not exported |
| Settings | SharedPreferences | app-private | no secrets in plaintext |
| Remote credentials | encrypted SharedPreferences value | app-private | AES-256-GCM Keystore |

No PostgreSQL/server dependency in v0.0.x mobile releases.

## 13. Distribution and quality gates

- Build: Gradle + JDK 21 + Android SDK 36.
- Test: JVM unit tests + lint required before release.
- Native: optional C/C++ JNI; Kotlin fallback complete.
- Release: signed APK via env secrets; debug fallback is non-publishable.
- Distribution: GitHub Releases primary; F-Droid metadata; no Play Store.
- Evidence required for model/runtime claims: artifact URL, size, SHA-256, license, runtime, device evidence.

## 14. Phase plan (evidence-gated)

| Phase | Exit evidence |
|---|---|
| P0 Foundation | Provenance v2, encrypted secrets, live settings, stale labels fixed, zero-setup tools, tests/lint green. |
| P1 Model Chamber | Verified catalog UX, fit labels, resumable download/verify/activate/import, honest states. |
| P2 Capability Bus | Manifest schema, registry, policy decorator, MCP/UTCP adapters, isolation tiers. |
| P3 Trust UI | 10-stage timeline, provenance record detail, export/redaction, authorization history. |
| P4 Studio alignment | Shared contracts packaged/versioned, Agent kernel consumed by Studio, no forked trust logic. |

## 15. Success criteria

- A new user can get a useful local result with zero setup.
- A new user can install and run a verified model through Model Chamber with clear consent and proof.
- No consequential action executes without policy/provenance.
- Tampering with any provenance field is detected.
- Credentials are not stored in plaintext.
- UI remains truthful about attempted vs verified vs failed.
- App runs well on a 4 GB Android device.
