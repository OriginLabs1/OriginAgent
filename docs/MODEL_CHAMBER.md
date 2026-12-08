# Model Chamber

> **One-line promise:** *Verified models for your device.*
> **Status:** Approved UX contract. The current model picker is the v0.0.4 precursor.
> **Full specification:** [`origin-design/spec/model-chamber.md`](../origin-design/spec/model-chamber.md).

**Model Chamber** is the surface where a user finds, downloads, verifies and activates a real
model. It is not a marketplace, an account system or a dashboard. It is a curated, offline-capable
catalogue of models Origin can actually fetch, verify and run on this device.

---

## The flow

```
fit → choose → download → verify → activate → try
```

1. **Fit** — read device memory and label each model *Fits comfortably*, *Workable* or *May be tight*.
2. **Choose** — Starter is preselected; Balanced, Power, Code and Multilingual are optional.
3. **Download** — resumable, size- and SHA-256-verified, with a safe cancel.
4. **Verify** — a mismatch is quarantined and explained; it is never activated.
5. **Activate** — select, warm up and smoke-test with a first token.
6. **Try** — offer one short prompt that succeeds immediately.

## Card anatomy

```
┌──────────────────────────────────────────────────────────┐
│  SmolLM2 135M · Pocket            [Fits comfortably]     │
│  HuggingFaceTB · Apache-2.0 · Q4_K_M · 101 MB            │
│  ~205 MB estimated RAM · 1,024-token context             │
│  Verified SHA-256 · publisher signature · source link    │
│  [ Get model ]  or  [ ▓▓▓▓▓░░ 68% · 12s left · Cancel ]  │
└──────────────────────────────────────────────────────────┘
```

Required fields: name, family/publisher, license, quantization, size, fit, RAM estimate,
truncated SHA-256, source, channel, status and one primary action. Expected tokens/s appears
only when measured on a named reference device.

## States

| State | What the user sees | Primary action |
|---|---|---|
| Not downloaded | Card with size, fit, license and source | **Get model** |
| Downloading | Ring + percent + bytes + ETA + cancel | **Cancel** |
| Paused | "Paused — your partial file is safe." | **Resume** |
| Verifying | "Checking the checksum…" with no fake percentage | — |
| Ready | "Ready — try this" + suggested prompt | **Try it** |
| Active | "Answering now" with the model name | **Switch** |
| Hash mismatch | "This file did not match its published checksum. It was not activated." | **Remove** |
| Incompatible | "This model needs a runtime or ABI this device does not have." | **Find another** |
| Offline | Cached catalogue, clearly marked; downloads wait | **Retry when online** |

## Trust panel

Every model exposes source, SHA-256, publisher signature status, license, channel
(Verified / Experimental / Community), a Ledger record of download and activation, and the
runtime and ABI used. The Chamber never claims a model is "safe" in general; it states what
was verified here. A checksum- and provenance-verified model may show a Patina **Verified
seal**; the lime accent is reserved for actions, so the proof mark never looks like a button.

## Agent-initiated setup

When no model is ready, a conversational request offers a starter model with size, fit and
consent. The agent never downloads silently and never substitutes a rule-based chat answer.
Deterministic tools (time, calculator, notes, knowledge search) remain available with **zero
setup** and are labelled as local tool results, not model answers.

## Non-goals

No marketplace, ratings, reviews, purchases or accounts. No bundled weights, silent download
or auto-run. No quality ranking without reproducible evidence. No lock-in: models are plain
GGUF files and are removable.

## Links

- Design tokens and component specifications: [`origin-design/`](../origin-design/README.md)
- Model catalogue and evidence: [`docs/MODEL_REGISTRY.md`](MODEL_REGISTRY.md)
- Design narrative: [`docs/DESIGN_SYSTEM.md`](DESIGN_SYSTEM.md)
- Provenance and trust: [`CONSTITUTION.md`](../CONSTITUTION.md)
