# Origin Design — Satin

> **Status:** Canonical design source for Origin Agent and OriginStudio.
> **Version:** 1.2.0 (Satin v1)
> **Scope:** Tokens, component behaviour, motion, accessibility, and product lexicon.
> **Not in scope:** Implementation code. Compose mapping lives in the app; this directory is the contract.

Satin is one calm, premium, universal design language for every Origin surface. It is
deliberately not a skin over a screen: it defines what is allowed to happen, how it feels,
and how trust is shown.

---

## 1. What is here

| Path | Purpose |
|---|---|
| [`tokens/satin.tokens.json`](tokens/satin.tokens.json) | Machine-readable semantic tokens (colour, type, space, radius, motion, layout, lexicon) |
| [`spec/components.md`](spec/components.md) | Component inventory: anatomy, states, accessibility, do/don't |
| [`spec/model-chamber.md`](spec/model-chamber.md) | One-page Model Chamber UX specification |

The narrative rationale and the Android mapping stay in
[`../docs/DESIGN_SYSTEM.md`](../docs/DESIGN_SYSTEM.md). If the JSON and the narrative disagree,
the JSON wins for token values; the narrative explains intent.

---

## 2. Principles

1. **Calm by default, powerful on demand.** The first screen is simple. Depth lives in the Palette.
2. **One canvas, many surfaces.** Chat, Plan, Artifact, Preview and Terminal share one shell.
3. **Command-first.** Every action is reachable by name, not only by hunting through tabs.
4. **Trust is visible.** Attempted, verified and blocked are visually and semantically distinct.
5. **Honest states.** Empty, offline, loading, blocked and failed are designed states, never surprises.
6. **Motion with restraint.** Motion explains a change; it never performs for attention.
7. **Editorial craft.** Generous whitespace, strong type hierarchy, one accent, status-only colour.
8. **Universal access.** Touch, keyboard, voice, stylus; phone, tablet, foldable, desktop; RTL; large text.

---

## 3. Colour rules

Satin v1 is a warm-paper neutral system with a single **Lime** action accent, borrowed from
Origin Browser. It is intended to feel timeless, trustworthy and part of one Origin family,
not like a generic "AI gradient".

- **One accent.** Lime is for primary action, focus and selection. It is never decoration.
- **Patina is a signal, not the accent.** The original verdigris now means success and the
  Verified seal; it never styles a primary button.
- **Status-only status colour.** Success, warning (copper), danger and info carry meaning; they are never brand colour.
- **Never colour alone.** Every status pairs colour with an icon and a label.
- **Contrast is a gate.** Body text targets AA (4.5:1) and AAA (7:1) where practical. UI components and focus rings target 3:1.
- **Raw status hues are fills, not body text.** Use the `on*Soft` foreground on its `*Soft` surface for status chips.
- **Dynamic colour is optional.** Wallpaper tint may change surfaces; it must not change the meaning of status.
- **No gradient identity.** Depth comes from tonal surfaces, space and type.
- **Origin family, shared accent and semantics.** Origin Browser contributes lime as the single
  action accent, copper for warning and moss for secondary/data-viz. Agent keeps Patina as the
  success/verified signal, so the family feels related without two competing action colours.

The approved light and dark values live in the token file. Do not copy hex values into components.

---

## 4. Type and layout rules

- System sans and system mono only. No bundled fonts, no remote fonts.
- Display sizes are semibold and tightly tracked; body sizes are comfortable and generous.
- `labelSmall` is the mono micro-label used for section labels and capability tags.
- Spacing is a 4 dp scale. Cards use 16 dp radius; dialogs use 22 dp; controls are pills.
- Respect system font scale. Do not clamp below 0.85x or above 2x.
- Use window size classes (`compact`, `medium`, `expanded`), not device names.
- Minimum tap target: 48 dp. Content max width on expanded screens: 720 dp.

---

## 5. Motion rules

- Durations: 120 ms (fast), 200 ms (standard), 300 ms (emphasized). Nothing longer for UI state.
- Easing: standard `cubic-bezier(0.2, 0, 0, 1)`; low-bounce spring for direct manipulation.
- Motion is only for state change: enter, exit, expand, reorder, progress.
- **Reduce motion** replaces movement with an instant or cross-fade change.
- Nothing animates merely because a screen opened. This matters on 4 GB devices.

---

## 6. Trust surfaces

Three surfaces make the trust model tangible and must share one visual language:

| Surface | What it answers | Component |
|---|---|---|
| **Plan** | What will run, at what risk, with which scopes? | `PlanPreview` |
| **Ledger** | What actually happened, in order, and can it be verified? | `LedgerTimeline` + `TrustBadge` |
| **Model Chamber** | Which verified model is running, and why is it safe to use? | `ModelCard` + `DownloadRing` |

Rules:

- `ATTEMPTED` and `VERIFIED` are never the same visual state.
- `BLOCKED` is a first-class outcome, not an error toast.
- Every consequential step exposes a readable effect, scope and reversibility.
- The Ledger never claims verification it cannot prove offline.

---

## 7. Lexicon

Use these names consistently in product copy, navigation and documentation. Do not over-brand
body text.

| Surface | Name |
|---|---|
| Verified model catalogue | **Model Chamber** |
| Provenance / trust timeline | **Ledger** |
| Plan preview and approval | **Plan** |
| Parallel subagents | **Fleet** |
| Command palette | **Palette** |
| Workspace and artifacts | **Canvas** |
| Navigation | **Dock** |

Plain-language subtitles always accompany the branded name where clarity matters
(for example, "Model Chamber — verified models for your device").

---

## 8. Change discipline

A design change is complete only when:

- [ ] The token JSON is updated (not only a component).
- [ ] Contrast is checked for light and dark, including status-on-soft pairs.
- [ ] Reduced-motion and large-text behaviour are verified.
- [ ] A golden screen or component preview is updated.
- [ ] `docs/DESIGN_SYSTEM.md` and any affected UX spec are updated in the same change.

Design tokens are versioned with the product. A breaking token rename gets a migration note.
