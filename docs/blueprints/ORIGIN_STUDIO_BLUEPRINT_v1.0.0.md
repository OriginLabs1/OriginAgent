# OriginStudio Blueprint v1.0.0

> **Product:** OriginStudio — the sovereign, local-first AI development studio for Android (and later desktop/Linux).
> **Status:** Approved blueprint. Canonical summary of decisions made in this session.
> **Date:** 2026-12-08 (local session date).
> **Scope:** OriginStudio is the "body" built on the Origin Agent kernel/contracts. It provides a practical dev environment (editor, terminal, browser, ACP host, project workflows) without sacrificing trust, local control, or lightweight operation.

## 1. One-line definition

**OriginStudio is a local-first AI studio that turns Origin's trustworthy agent kernel into a complete, inspectable build environment for real software work.**

## 2. Promise

- A developer can go from idea to running code on-device with clear trust boundaries.
- AI helps, but never hides what it did: every meaningful action is planned, authorized, executed, verified, recorded and attributable.
- The environment is practical (Debian/PRoot, terminal, editor, browser, git, packages) but not cloud-dependent.
- The same Origin contracts power Agent and Studio, so trust behaviour does not fork.

## 3. Non-negotiables

- **Kernel reuse.** OriginStudio uses `origin-core`/Agent kernel semantics; no parallel trust system.
- **Local-first.** Projects, shells, logs, artifacts, model metadata and provenance are local by default.
- **Model-agnostic.** Local GGUF via llama.cpp, imported models, and explicitly configured remote adapters all fit the same contract.
- **No silent execution.** Shell/package/network/file-destructive actions are visible and policy-gated.
- **No fake verification.** Build/test/run outcomes are captured as attempted/verified/failed with evidence.
- **No lock-in.** Real files, real git repos, real shell, exportable artifacts, plain contracts.
- **Security over convenience.** PRoot/Debian is a convenience boundary, not a perfect sandbox; high-risk actions require explicit consent and clear warnings.
- **No Google Play dependency.** Same distribution posture as Agent unless a future decision is evidence-based.
- **No dates as commitments.** Evidence-gated phases only.

## 4. Product shape

| Layer | Role |
|---|---|
| **Origin Agent kernel** | Harness, policy, provenance, model registry, capability bus. |
| **OriginStudio app** | Project workspace UI: Canvas, Editor, Terminal, Browser, Model Chamber, Fleet, Trust, Settings. |
| **Studio runtime** | Debian/PRoot environment, package/install lifecycle, process supervisor, artifact store. |
| **ACP/MCP/UTCP bridge** | External agent/tool interoperability; adapters are declared, signed/hashed where possible, and policy-wrapped. |
| **origin-contracts / origin-design** | Shared schemas/tokens/components; Studio extends but does not fork. |

## 5. The 10-stage execution contract

Studio uses the same contract as Agent:

```text
Observe → Understand → Intent → Plan → Authorize → Execute → Verify → Persist → Provenance → Result
```

Studio-specific mapping:

| Stage | Studio examples |
|---|---|
| Observe | project tree, open files, git status, runtime state, device constraints, selected model |
| Understand | task classification: edit, explain, run, debug, refactor, install, test, release |
| Intent | explicit user request / command / Palette action |
| Plan | file edits, commands, package installs, tests, network calls, artifact outputs |
| Authorize | policy for shell/network/write/install/delete; consent for high-risk or irreversible steps |
| Execute | PTY command, file patch, model inference, browser action, adapter call |
| Verify | exit code, test result, file diff, build artifact, HTTP status, checksum, screenshot/log evidence |
| Persist | save files, logs, artifacts, session memory, provenance |
| Provenance | hash-chained record linking inputs, commands, outputs, model/tool identity |
| Result | user-facing summary: what changed, what passed, what remains |

## 6. Core surfaces

| Surface | Purpose |
|---|---|
| **Canvas** | Project overview: goal, plan, active run, recent artifacts, risks. |
| **Editor** | File tree + code editor + diff/review + apply/revert. |
| **Terminal** | Real PTY shell into Debian/PRoot; command history; policy-aware run controls. |
| **Browser** | Local preview / docs / allowed web research; captures evidence screenshots/logs. |
| **Model Chamber** | Shared model install/verify/activate UX; Studio may add dev-oriented model profiles. |
| **Fleet** | Subagents/workers with scoped tasks, budgets and provenance; no hidden autonomous swarm. |
| **Trust** | Run timeline, authorizations, command log, provenance verification, export. |
| **Settings** | Runtime, packages, adapters, policies, keys, storage, appearance. |

Command-first UX: the **Palette** (command palette) exposes every action by name.

## 7. Runtime architecture

```text
Studio UI
  │
Studio ViewModel / Session Orchestrator
  │
Origin Harness (shared)
  ├─ Planner / Policy / Authorizer
  ├─ Capability Bus (UTCP native, MCP adapter)
  ├─ Model Registry / Engine Registry
  ├─ Provenance Ledger
  └─ Tool adapters
       ├─ FS tool (scoped)
       ├─ Git tool
       ├─ PTY/Process tool
       ├─ Package tool (apt/pkg wrapper)
       ├─ Browser tool
       ├─ Build/Test tool
       ├─ Artifact tool
       └─ ACP agent host
  │
Debian/PRoot runtime (user-space)
  └─ /home, /projects, caches, installed packages, process tree
```

### Runtime rules

- PRoot is the default compatibility runtime; it is not advertised as a kernel-grade sandbox.
- Project file access is scoped; destructive operations require explicit policy.
- Package installs are logged, attributable, and reversible where practical.
- Process execution has timeout/output limits and visible cancellation.
- Network access for tools is deny-by-default except declared allowlists/user-approved actions.

## 8. Capability / adapter model

Shared with Agent:

- **UTCP** = native capability description and direct call contract.
- **MCP** = compatibility adapter for external tool servers.
- **ACP** = agent/session interoperability layer for coding agents where supported.
- All external capabilities pass through manifest validation, policy, consent, audit and provenance.
- Third-party adapters run isolated (process/remote) by default.

Adapter manifest fields: id, name, version, protocol, publisher, capabilities, schemas, risk, scopes, effects, isolation, network, content hash, signature, license, channel.

## 9. Model Chamber (Studio)

Studio uses the same Model Chamber contract and catalog schema as Agent.

Studio additions:
- dev profiles: code, reasoning, small/fast, local-only, remote-explicit;
- model-to-task routing suggestions (never silent);
- context/runtime budget visibility (RAM, model size, prompt budget);
- optional local embedding/rerank model slots when evidence supports them.

No model is downloaded silently. No benchmark claim without named device and method.

## 10. Trust, provenance, security

- **Provenance:** SHA-256 canonical chain (v2) for actions, command runs, patches, package installs, model activations, adapter calls and releases.
- **Evidence bundle:** a run can export plan, commands, diffs, logs, test results, hashes and provenance records.
- **Secrets:** Keystore-encrypted at rest; never printed in logs or exports.
- **Policy tiers:** read-only, workspace-write, shell, network, package-install, destructive, external-adapter.
- **High-risk defaults:** delete, system-wide install, unknown network endpoint, unverified adapter, credential use => explicit confirmation.
- **Prompt/tool injection defence:** tool outputs are data, not instructions; policy layer is authoritative.

## 11. Design system

Satin v1.2, shared with Agent:

- Warm paper/graphite neutrals.
- Lime = single action accent.
- Patina = success/verified.
- Copper = warning.
- Moss = secondary/data-viz.
- Dynamic colour off by default; status semantics fixed.
- Desktop/tablet layouts use the same tokens/components with window size classes.

## 12. Data and storage

| Data | Format | Location | Rule |
|---|---|---|---|
| Projects | real files | scoped workspace | user-owned, git-friendly |
| Run logs/artifacts | text/jsonl/files | app-private/project scope | exportable |
| Provenance | JSONL hash chain | app-private | verifiable offline |
| Models | GGUF/manifests | app-private models dir | verified, removable |
| Adapters | manifest + package metadata | app-private | signed/hashed, policy-gated |
| Secrets | encrypted prefs/keystore | app-private | never plaintext |

## 13. Distribution and licensing

- **License:** Apache-2.0 for OriginStudio code (as decided).
- **Origin Agent:** MIT (as decided).
- Shared contracts/design repos may be Apache-2.0 or MIT based on reuse goals; default recommendation: Apache-2.0 for contracts/design to maximise adoption while preserving patent clarity.
- Distribution: GitHub Releases/source/F-Droid metadata where applicable; no Play Store dependency.

## 14. Phase plan (evidence-gated)

| Phase | Exit evidence |
|---|---|
| S0 Contracts + shell | Shared origin-contracts/design consumed; Debian/PRoot boots; scoped terminal runs with policy/provenance. |
| S1 Editor + project runs | Open/edit/save project; run command; capture exit code/logs; verify result; provenance record. |
| S2 Model Chamber + agent loop | Local/remote model selection via shared registry; plan/patch/run/test loop with authorization. |
| S3 Browser + adapters | Local preview + allowed browser evidence; UTCP native + MCP adapter with manifest/policy. |
| S4 Fleet + ACP | Scoped subagents; ACP-compatible agent sessions; budgets, cancellation, audit. |
| S5 Release ops | Artifact export, checksums, signed release flow, reproducible build notes. |

## 15. Success criteria

- User can open a real project, edit, run, test and see evidence in one local workspace.
- Every shell command and file mutation can be traced to a plan, authorization and provenance record.
- Model/adapter installs are verified and policy-gated.
- No silent network or silent code execution.
- Agent and Studio share the same contract semantics and visual language.
- A modest Android device remains usable for small projects; heavier workloads degrade honestly.
