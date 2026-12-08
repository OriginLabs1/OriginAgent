# Model Chamber — UX specification

> **One-line promise:** *Verified models for your device.*
> **Status:** Approved UX contract for Phase 2; the current model picker is the v0.0.4 precursor.
> **Lexicon:** **Model Chamber** is the surface; a model is a **model**, not a product or a store listing.

---

## 1. Why it exists

A general-purpose agent is only useful out of the box when a real model can be running within
moments, with no account, no server and no guesswork. The Model Chamber turns "find a GGUF"
into a trustworthy, one-tap outcome: **fit → download → verify → activate → try**.

It is not a marketplace. It is a curated, offline-capable, signed catalogue of models that
Origin can actually fetch, verify and run on this device.

---

## 2. Entry points

| Entry | Behaviour |
|---|---|
| First run | One screen: **Use built-in tools now** or **Add a model**. No sign-up. |
| Model chip (chat) | Opens the Chamber with the active model in view. |
| Palette → "Model Chamber" | Opens the Chamber from anywhere. |
| Settings → Models | Opens the Chamber. |
| Agent offer | When no model is ready, the agent offers a starter model with size, fit and consent. |

---

## 3. The six-step flow

1. **Open** — the Chamber reads the device's memory and marks each model as *Fits comfortably*,
   *Workable* or *May be tight*. Guidance is an estimate, never a benchmark claim.
2. **Choose** — Starter is preselected for a new device; Balanced, Power, Code and Multilingual
   are optional collections. Every card shows license, quantization, size and source.
3. **Download** — one tap starts a resumable, checksum-verified transfer. The screen shows
   progress, bytes, ETA, Wi-Fi-only option and a safe cancel.
4. **Verify** — Origin checks the published size and SHA-256 before the file becomes selectable.
   A mismatch is quarantined and explained; it is never activated.
5. **Activate** — the model is selected, warmed up and smoke-tested with a first token.
6. **Try** — "Ready — try this" offers one short prompt that succeeds immediately.

---

## 4. Model card anatomy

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
SHA-256 (truncated, copyable), source, channel, status and one primary action.
Expected tokens/s appears only when measured on a named reference device.

---

## 5. States and copy

| State | What the user sees | Primary action |
|---|---|---|
| Not downloaded | Card with size, fit, license and source | **Get model** |
| Downloading | Ring + percent + bytes + ETA + cancel | **Cancel** |
| Paused / resumable | "Paused — your partial file is safe." | **Resume** |
| Verifying | "Checking the checksum…" with no fake percentage | — |
| Ready | "Ready — try this" + suggested prompt | **Try it** |
| Active | "Answering now" with the model name | **Switch** |
| Hash mismatch | "This file did not match its published checksum. It was not activated." | **Remove** / **Retry** |
| Incompatible | "This model needs a runtime or ABI this device does not have." | **Find another** |
| Low storage | "You need about 120 MB more. Free space or choose a smaller model." | **Choose smaller** |
| Offline | Cached catalogue, clearly marked; downloads wait | **Retry when online** |
| Empty / no network | "The catalogue is available offline. Refresh when you are online." | **Refresh** |

---

## 6. Trust panel

Every model exposes, in plain language:

- **Source** — the exact upstream URL and publisher.
- **Checksum** — SHA-256, copyable, with a one-line explanation.
- **Signature** — publisher signature status, or "unsigned; community channel".
- **License** — name and link, shown before download.
- **Channel** — Verified, Experimental or Community, with a warning for the latter two.
- **Provenance** — a Ledger record of the download, verification and activation.
- **Runtime** — the engine and ABI used, and whether it is available on this device.

The Chamber never claims a model is "safe" in general. It states what was verified here.

A checksum- and provenance-verified model may show the **Verified seal** in Patina
(`#6FD8C4` on night, `#1E6B60` on paper). Lime is the action accent, so the seal is never a
button: a teal Patina mark in the Model Chamber means *this file was checked here*.

---

## 7. Agent-initiated setup

When a user asks a conversational question and no model is ready, the agent says:

> "I can download **SmolLM2 135M (~101 MB)** and answer locally. It fits this phone and is
> checksum-verified before use. Allow?"

Actions: **Allow and download**, **Choose another**, **Not now**. The agent never downloads
silently and never substitutes a rule-based chat answer.

---

## 8. Collections and channels

**Collections** (curated, not infinite): Starter, Balanced, Power, Code, Vision, Multilingual.

**Channels** (Debian-style discipline):

| Channel | Meaning | Default behaviour |
|---|---|---|
| Verified | Published hash + signature + tested on a reference device | Shown first |
| Experimental | Newer architecture or quantization; limited evidence | Explicit opt-in |
| Community | User-contributed or unsigned | Warning + explicit opt-in |

A channel is metadata, not a quality guarantee. Evidence lives in `docs/MODEL_REGISTRY.md`.

---

## 9. Offline and portability

- The catalogue is cached and readable offline; no mandatory network request.
- Models are plain GGUF files in app-private storage. Import, export and removal are explicit.
- No account, no telemetry, no lock-in, no mandatory cloud.
- A user-owned GGUF can be imported through the document picker; it is hashed and labelled
  as user-owned, with licensing and compatibility clearly the user's responsibility.

---

## 10. Accessibility and performance

- TalkBack: each card is a group; name, size, fit and state are read as text.
- Progress is announced at meaningful intervals, not every percent.
- Download ring has a text alternative and a visible cancel.
- Reduced motion: no indeterminate spin; use a static working indicator.
- Large text and RTL are supported; no fixed-height text containers.
- The Chamber must remain usable on a 4 GB device with a 360 dp viewport.

---

## 11. Success measures (local, opt-in, no telemetry)

- Time from first launch to a first local answer.
- Download completion rate and resume success rate.
- Verification failures and quarantine outcomes.
- Consent comprehension in small usability tests (5–8 users per flow).
- Crash-free sessions and cold-start time.

Measure locally and through opt-in diagnostics export. Never add analytics SDKs.

---

## 12. Non-goals

- No marketplace, ratings, reviews, purchases or accounts.
- No bundled weights, no silent download, no auto-run.
- No quality ranking without reproducible evidence.
- No model as the authorizer of its own actions.
- No lock-in: the files are portable and removable.
