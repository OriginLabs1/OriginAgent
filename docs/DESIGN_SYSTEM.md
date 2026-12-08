# Origin Agent design system — Satin v1

> Satin v1 is the native app's identity. Aurora remains the identity of the product website
> (`site/`), which is intentionally unchanged. The canonical machine-readable tokens live in
> [`origin-design/tokens/satin.tokens.json`](../origin-design/tokens/satin.tokens.json); this
> page is the human-readable rationale.

## 1. Why this look

Earlier interfaces were luminous and declarative, which read well in a demo and poorly during
daily work. Satin v1 is warm paper in daylight and warm graphite at night, with a single
**Lime** action accent borrowed from Origin Browser. Status colours carry meaning only; the
original **Patina (verdigris)** is retained as the success and Verified signal. The result is
quieter, faster to read, visibly part of the Origin family, and distinct from the marketing site.

Satin makes four ideas visible:

1. **Work, not decoration.** Chat, Tasks, Make and Channels are one continuous workspace.
2. **Truth is attributable.** The serving model and verification state stay on every answer.
3. **Status has one language.** Ready / Needs you / Working / Stopped use the same chips everywhere.
4. **Sovereignty is quiet.** Templates and memory are local drafts, never vague claims of AI output.

## 2. Palette

### Satin Night (default dark)
| Token | Value | Role |
|---|---|---|
| Canvas | `#0D0F0F` | Warm graphite background |
| Surface | `#151818` | Cards, dialogs, composer |
| Bubble | `#1D2121` | User turns and tonal tiles |
| Accent (Lime) | `#B9F26D` | Active control only; on-accent ink `#0B120E` |
| Ink | `#F2F0EB` | Primary text |
| Ink 2 | `#A7A39C` | Secondary text |
| Line | `#2A2E2E` | Hairlines and dividers |
| Done / Needs / Working / Stopped | `#6FD8C4` / `#D8A46A` / `#7FB4F0` / `#FF8A80` | Status only |

### Satin Day (light companion)
A warm-paper `#F6F4F0` canvas, white surfaces and one deep olive-lime `#3F5D18` accent on an
`#EFF6DC` soft container; lime is never used as text on paper without that darkening. The
Patina success pair is `#1E6B60` on `#DCEEE9`. Status pairs use tuned soft surfaces so text
meets WCAG AA. Both schemes are checked by `AuroraContrastTest` (the compatibility test name).
Material You dynamic color remains opt-in and is **off by default**; the Lime accent and Satin
status tokens stay stable so meaning survives any wallpaper-derived scheme.

### Origin family adoption
Origin Browser established a green-black / ivory / lime / copper palette. Agent adopts its
**accent and semantics**, but keeps warm neutrals so the two products feel related rather than
identical:

| Token | Value | Agent role |
|---|---|---|
| Lime | `#B9F26D` dark · `#3F5D18` light | **Single action accent** — primary action, focus, selection |
| Copper | `#D8A46A` dark · `#8A5A1E` light | Warning / needs attention (replaces generic amber) |
| Moss | `#7FA98B` dark · `#4F6B57` light | Secondary and data-visualisation series only |
| Patina | `#6FD8C4` dark · `#1E6B60` light | **Success and Verified seal** (Agent-native, not an action accent) |
| Ivory | `#F2EEE3` | Already matches Satin ink `#F2F0EB` |

There is still exactly one interactive accent: lime. Patina reads as proof and completion, so a
verified model can never be mistaken for a primary button. Agent keeps its warm-paper/warm-graphite
neutrals; the green-black canvas is intentionally not imported, because warmth is the Agent
counterpoint.

## 3. Shape and depth

- Cards: 16 dp radius, hairline outline, zero elevation.
- Dialogs: 22 dp radius, same surface language as cards.
- Bottom dock: a floating frosted pill with four tabs and an overflow menu.
- Message turns: small paragraph bubbles separated by real whitespace, matching the short
  OpenDuet voice; user turns use a tonal surface, not a gradient.
- No ambient light wells. One subtle accent wash sits at the very top of the canvas.

## 4. Typography

- Display: system sans, semibold, tight but not extreme tracking.
- Titles: 19–22 sp semibold; body 15–17 sp with comfortable line height.
- Micro-labels: monospace, 11 sp, positive tracking. Used for section labels and capabilities.
- No remote fonts, no bundled font files.

## 5. Motion

- The mic orb uses a low-bouncy spring only while listening.
- Selection and content size changes use short platform tween/spring transitions.
- `Reduce motion` is one shared preference and disables the orb's pulse.
- Nothing animates merely because a screen is open; this matters on 4 GB devices.

## 6. Component inventory

| Component | Purpose |
|---|---|
| `DuetCanvas` / `DuetCard` | Quiet canvas and bordered surfaces |
| `DuetDock` | Chat / Tasks / Make / Channels with overflow menu |
| `DuetTopBar` / `SectionLabel` | Typographic hierarchy |
| `StatusChip` | One status language (ready, needs input, working, problem, neutral) |
| `DuetModelChip` / `ModelLibraryDialog` | Always-truthful active model control and the Model Chamber |
| `SuggestionPills` | Low-friction conversation starters |
| `OrbButton` / `VoiceSheet` | Opt-in platform dictation with honest unavailable states |
| `DuetTextField` / `DuetPrimaryButton` | Pill-shaped controls |
| Legacy `Aurora*` components | Still compile for secondary screens during transition |

## 7. OpenDuet-inspired workspace

- **Chat** opens with a truthful "today" brief and short, paragraph-per-thought replies.
  Deterministic tools answer with zero setup and are labelled **"Local tools · no model"**.
- **Tasks** is a local board with Up next → Working → Ready for review → Resolved states.
- **Make** creates editable local drafts (design system, design brief, dashboard, slides,
  document, page) from explicit templates. Templates are labelled local drafts; no output is
  attributed to an AI model.
- **Channels** group tasks by purpose; selecting a channel sets the default for new tasks.
- Platform speech recognition powers the orb when available; permission is requested only
  after a tap, and failures say so instead of simulating transcription.

Full OpenDuet/OpenBot functional parity (server, browser computer, connectors, cloud memory,
scheduled routines) is **not** claimed. This is a native offline-first interpretation of its
workspace and voice, not a reimplementation of its infrastructure.

## 8. Accessibility and resource discipline

- Semantic labels on icon controls; status never relies on colour alone.
- Contrast is tested for light and dark palettes.
- All visuals are drawn with Compose primitives. No images, fonts, analytics, CDN requests
  or new dependencies were added.
- Local workspace writes run on `Dispatchers.IO`; inference and connection checks are off the
  main thread.

## 9. Invariants

- The UI never invents a model identity; the model chip and every answer render harness state.
- No local model is suggested unless its weights can be installed and verified in one tap;
  imports are labelled as user-owned and validated locally.
- `ATTEMPTED` is visually distinct from `VERIFIED`.
- A redesign may change tokens and layout, but never the ten-stage trust pipeline.
