# Satin component specifications

> Companion to [`../tokens/satin.tokens.json`](../tokens/satin.tokens.json).
> Token names below are semantic. Components must not hardcode colour, spacing or radius.

Each component lists: **purpose**, **anatomy**, **states**, **accessibility**, and **do / don't**.
The Android mapping names the current Compose file so the spec and code stay connected.

---

## 1. App shell — Canvas, Dock, TopBar

**Purpose:** one continuous workspace, with navigation that never competes with content.

**Anatomy**
- `Canvas`: `color.canvas`, full-bleed, edge-to-edge safe insets.
- `TopBar`: title (`titleLarge`), optional subtitle (`bodySmall` in `inkMuted`), one trailing action.
- `Dock`: floating pill on `surfaceRaised`, four primary destinations plus an overflow menu.
- One subtle accent wash is allowed at the very top of the canvas. No ambient light wells.

**States**
- Default, scrolled (top bar stays quiet), keyboard-open (dock hides or lifts), offline (a small honest banner, not an error).

**Accessibility**
- Each dock item has a label and selected state announced by TalkBack.
- Navigation order follows visual order. Focus is never trapped in the dock.

**Do / Don't**
- Do keep four primary destinations stable across products.
- Don't add a fifth tab; use the overflow menu or the Palette.

**Android mapping:** `ui/components/DuetKit.kt` (`DuetCanvas`, `DuetDock`, `DuetTopBar`).

---

## 2. Palette (command palette)

**Purpose:** make every action reachable by name, faster than navigation.

**Anatomy**
- Search field, grouped results (Actions, Models, Sessions, Files, Settings), keyboard hints.
- Result row: icon, title, optional subtitle, shortcut, selected highlight.

**States**
- Closed, opening, empty query (recent + suggested), results, no results, loading remote actions.

**Accessibility**
- Opens with a labelled button and a hardware shortcut. Focus moves to the search field.
- Arrow keys move selection; Enter runs; Escape closes and restores focus.
- Announce the result count when it changes, not every keystroke.

**Do / Don't**
- Do show the exact action name the user will run.
- Don't hide destructive actions in the Palette without a confirmation preview.

**Android mapping:** new `ui/components/CommandPalette.kt` (Phase 1).

---

## 3. Message

**Purpose:** a readable conversation turn with truthful provenance.

**Anatomy**
- User turn: tonal `surfaceSunken` bubble, right-aligned, no avatar.
- Assistant turn: transparent on canvas, left-aligned, paragraph-first; model chip and status row below.
- Status row: model name, verified/attempted chip, step summary, provenance action.

**States**
- Streaming, complete, verified, attempted, failed, blocked, retried, cancelled.

**Accessibility**
- Streaming text is announced in polite chunks, not per token.
- The model chip announces the serving engine and availability.
- Failed and blocked turns expose the reason and a recovery action.

**Do / Don't**
- Do keep assistant answers short and paragraph-per-thought.
- Don't attribute an answer to a model that did not produce it.

**Android mapping:** `ui/screens/DuetScreens.kt` (`ChatScreen`), `ui/components/DuetKit.kt`.

---

## 4. ToolCallCard

**Purpose:** show a consequential step without turning the transcript into a log file.

**Anatomy**
- Tool name, one-line intent, risk badge, scope summary, duration.
- Expandable detail: input preview, output preview, verification checks, provenance link.
- Inline actions: Allow once, Always allow (if policy permits), Deny, Retry, Revoke.

**States**
- Proposed, awaiting consent, running, verified, attempted, failed, blocked, revoked.

**Accessibility**
- The card is a single focusable group with an expand/collapse action.
- Consent actions are buttons with explicit effect text, not icon-only.
- Announce state changes once, not continuously.

**Do / Don't**
- Do say exactly what will happen: "Reads files under `/workspace`".
- Don't auto-expand raw command lines or secrets. Redact by default.

**Android mapping:** new `ui/components/ToolCallCard.kt` (Phase 1).

---

## 5. PlanPreview

**Purpose:** Terraform-style plan → preview → approve → apply for agent actions.

**Anatomy**
- Summary sentence, ordered steps, per-step risk, scopes, reversibility, estimated effect.
- Primary action: "Approve plan"; secondary: "Edit"; tertiary: "Cancel".
- A visible "what will not happen" line for denied or out-of-scope actions.

**States**
- Draft, awaiting approval, partially approved, approved, running, applied, rejected.

**Accessibility**
- Each step is a list item with risk and scope spoken as text.
- The primary action is reachable without scrolling on compact screens.

**Do / Don't**
- Do keep the plan readable by a non-engineer.
- Don't hide high-risk steps below a "show more" fold.

**Android mapping:** new `ui/components/PlanPreview.kt` (Phase 1).

---

## 6. StatusChip / TrustBadge

**Purpose:** one visual language for state and verification.

**Anatomy**
- Pill with a status dot/icon and a short label. Optional trailing count.
- `TrustBadge` adds a verification glyph and an accessible "verify" action.

**States**
- `DONE` / verified (success), `NEEDS` / attempted (warning), `WORKING` / in progress (info),
  `PROBLEM` / blocked or failed (danger), `NEUTRAL`.

**Accessibility**
- Never colour-only: icon + label + content description.
- State names are spoken as words ("verified", "attempted", "blocked"), not colours.
- Contrast: status foreground on its soft surface must meet AA for the used text size.

**Do / Don't**
- Do reuse the same chip everywhere.
- Don't use a status colour as a brand accent.

**Android mapping:** `ui/components/DuetKit.kt` (`StatusChip`, `StatusTone`).

---

## 7. ModelCard / Model Chamber

**Purpose:** make a verified model understandable and safe to install in one tap.

**Anatomy**
- Name, family, publisher, license, quantization, size, fit badge, RAM estimate.
- Download/verify state, download ring, primary action, trust disclosure.
- Expanded: SHA-256, source URL, channel, expected tokens/s only when measured, limitations.

**States**
- Not downloaded, downloading (progress, ETA, cancel, resume), verifying, ready, active,
  incompatible, failed, hash mismatch, offline, unsupported ABI.

**Accessibility**
- Announce progress at meaningful intervals, not every percent.
- The download ring has a text alternative and a pause/cancel action.
- Fit and safety labels are text, not colour alone.

**Do / Don't**
- Do show the license and source before download.
- Don't bundle weights or auto-run a downloaded model without activation.

**Android mapping:** `ui/screens/ModelLibraryDialog.kt`, `models/ModelFit.kt`.

---

## 8. DownloadRing

**Purpose:** honest progress for a large, resumable transfer.

**Anatomy**
- Circular progress with a centred percentage or state icon; label below.
- Secondary text: bytes transferred, ETA, Wi-Fi-only hint, resume state.

**States**
- Idle, preparing, downloading, paused, resuming, verifying, complete, failed.

**Accessibility**
- `progressBarRangeInfo` is set; the state is announced when it changes.
- Reduced motion: no indeterminate spin; use a static "working" indicator.

**Do / Don't**
- Do keep the partial file and resume.
- Don't report a cancelled download as a failure.

**Android mapping:** existing download status in `ModelLibraryDialog.kt` (upgrade in Phase 2).

---

## 9. EmptyState / Skeleton

**Purpose:** make absence and waiting feel designed, not broken.

**Anatomy**
- Empty: one icon, one sentence, one primary action, optional secondary link.
- Skeleton: low-contrast blocks matching the final layout; no shimmer under Reduce motion.

**States**
- First run, no results, offline, permission denied, error, loading.

**Accessibility**
- Empty state text is a heading plus body, not an image-only message.
- Skeletons are hidden from accessibility; announce "Loading" once.

**Do / Don't**
- Do offer the next useful step.
- Don't show a spinner with no explanation for more than a moment.

**Android mapping:** `ui/components/Common.kt` (`EmptyState`).

---

## 10. Sheet / Dialog

**Purpose:** focused decisions without losing context.

**Anatomy**
- Title, short body, content, primary and secondary actions.
- Destructive actions use `status.danger` and require explicit confirmation.

**States**
- Opening, open, submitting, success, error, dismissed.

**Accessibility**
- Focus moves into the sheet and returns to the trigger on close.
- The title is the accessibility pane title.
- Back and Escape dismiss unless the action is in progress.

**Do / Don't**
- Do keep one primary action.
- Don't stack dialogs.

**Android mapping:** `ui/screens/ModelLibraryDialog.kt`, `ui/screens/Screens.kt`.

---

## 11. TextField / PrimaryButton

**Purpose:** fast, legible input and one obvious action.

**Anatomy**
- Pill or rounded field with a clear label, helper text, error text and optional trailing action.
- Primary button: `accent` fill, `onAccent` text, 48 dp minimum height.

**States**
- Rest, focused (accent ring), filled, error, disabled, loading.

**Accessibility**
- Labels are always visible; placeholders are not labels.
- Error text is associated with the field and announced.
- Loading buttons keep their label and add a progress indicator.

**Do / Don't**
- Do keep focus rings visible.
- Don't use colour alone for validation.

**Android mapping:** `ui/components/DuetKit.kt` (`DuetTextField`, `DuetPrimaryButton`).

---

## 12. FleetCard

**Purpose:** make parallel subagents understandable and controllable.

**Anatomy**
- Agent name, task, model, status, elapsed time, current step, open/cancel actions.
- A compact progress line and a link to its Ledger slice.

**States**
- Queued, running, waiting for consent, done, failed, cancelled.

**Accessibility**
- Each card is a group with a status label and an action to open details.
- Announce completion or consent requests once.

**Do / Don't**
- Do show which agent is spending tokens or network.
- Don't let a subagent approve its own consequential action.

**Android mapping:** new `ui/components/FleetCard.kt` (Phase 3).

---

## 13. LedgerTimeline

**Purpose:** prove what happened, in order, offline.

**Anatomy**
- Vertical timeline of records: action, actor, subject, time, hash prefix, verification state.
- Filter by run, action, status. Export and verify actions.
- Record detail: canonical fields, previous hash, signature scope, copy hash.

**States**
- Valid, invalid, partially verified, empty, exporting, verifying.

**Accessibility**
- Each record is a list item with action and state read as text.
- Hash values have a copy action and a spoken short form.

**Do / Don't**
- Do fail closed on malformed or missing records.
- Don't claim "verified" for a record that was only parsed.

**Android mapping:** `ui/screens/Screens.kt` (`TrustScreen`), `memory/ProvenanceLedger.kt`.

---

## 14. Extension surface

**Purpose:** let capabilities contribute UI without breaking the shell.

**Allowed surfaces**
- Settings card, composer widget, transcript overlay, prompt interceptor, semantic tool title.

**Rules**
- Extensions declare scopes and effects in their signed manifest.
- An extension cannot render a consent decision or bypass the policy engine.
- Hosts may decline a surface; the extension must degrade gracefully.

**Accessibility**
- Extension UI inherits Satin tokens; it cannot ship its own font or colour system.

**Android mapping:** extension API (Phase 3).

---

## 15. Component state matrix

| Component | Idle | Loading | Ready | Working | Blocked | Failed | Offline |
|---|---|---|---|---|---|---|---|
| Message | ✓ | streaming | ✓ | ✓ | ✓ | ✓ | ✓ |
| ToolCallCard | proposed | running | verified | running | blocked | failed | ✓ |
| PlanPreview | draft | — | approved | running | rejected | failed | ✓ |
| StatusChip | neutral | working | done | working | problem | problem | neutral |
| ModelCard | not downloaded | downloading | ready | active | incompatible | failed | offline |
| DownloadRing | idle | preparing | complete | downloading | — | failed | paused |
| LedgerTimeline | empty | verifying | valid | — | invalid | invalid | valid |

Every state has a text label. No state relies on colour or motion alone.

---

## 16. Golden screens to protect

- First run / onboarding.
- Chat with verified answer and model chip.
- Plan preview with a high-risk step.
- Consent sheet with exact effect and scope.
- Model Chamber list with fit badges.
- Model Chamber download, verify and "Ready — try this".
- Trust ledger with a valid chain and a tampered record.
- Settings with theme, dynamic colour and reduced motion.
- Empty, offline and failed states for chat and models.

These are the regression surface for the design system. Add a golden or screenshot test when
the surface is implemented.
