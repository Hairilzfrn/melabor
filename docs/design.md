# Melabor — Design & Architecture Specification

**Version 2.0 — Apple-inspired redesign**
**Audience:** This document is written to be read by both AI coding agents and human reviewers. Every section that an agent will implement includes explicit values (hex codes, px, ms, easing curves) rather than vague adjectives, plus pseudocode and file-by-file instructions. Sections for humans explain *why* a decision was made, citing Apple's Human Interface Guidelines (HIG) where relevant.

**Stack:** Spring Boot (Java), server-rendered static HTML + vanilla JS (no framework), plain-text file persistence under `data/`. Architecture follows a **simplified 1 HTML-file ↔ 1 Java-file** pattern: every page a user navigates to has exactly one Java source file responsible for it (its page route *and* its page-specific API endpoints). Shared logic that more than one page needs (loading the investment catalog, reading/writing plain-text files) lives in a small number of clearly-labeled **shared utility classes** — this is the one deliberate exception to the 1:1 rule, documented in §3.4 so agents don't duplicate it per page.

---

## 0. How to use this document

1. Read §1 (Assumptions) first — it records every judgment call made where the brief was ambiguous, so nobody re-litigates them mid-build.
2. Read §2 (Global Design System) once — it is the single source of truth for every color, font, spacing, and motion value used anywhere in the app. No page spec repeats a raw hex code; they all reference the tokens defined here.
3. Read §3 (Architecture) to see the full file tree and route map before creating any file.
4. Jump to the relevant page in §4 for pixel-level layout, motion, and pseudocode when implementing that page.
5. §5 has the three pieces of shared business-logic math (ROI projection, recommend allocation, compare "best value" highlighting) written once so Library/ROI/Compare/Recommend don't each reinvent them.
6. §6 is a flat Definition-of-Done checklist mapped back to every bullet in the original brief — use it to verify nothing was dropped.

---

## 1. Assumptions made (flagged per the brief's "ask me if unsure" instruction)

The brief was clear on most points; where it left a judgment call, this is the decision taken, with reasoning. Flag these to the user before final sign-off if any need to change:

| # | Ambiguity | Decision taken | Why |
|---|---|---|---|
| A1 | "index.html will introduce all the features... basically intro for our website just like apple home page" implies `index.html` becomes a *new* page, distinct from the current investment grid. | The current `index.html` (investment grid) is renamed to a `/library` route (`library.html`). A brand-new `/` route (`index.html`) becomes an Apple-style marketing/intro page with a hero and feature tiles linking to Library, ROI, Compare, Recommend, and Melaboss. | Directly requested: "index.html will introduce all the feature... its basically intro for our website." The old index content still needs a home, so it becomes the Library page proper. |
| A2 | Compare max changed from "2 to 5" to "2 to 3" per the new brief, but doesn't say what happens to the existing 5-slot UI copy. | All compare UI copy, ARIA labels, and validation are updated to 2–3 (not 2–5). | Brief states "Max compare is 2-3" as a flat replacement of the old rule. |
| A3 | Recommend: "split it using math instead of fix splitting" — no formula given. | A continuous linear-interpolation formula is defined in §5.2, driven by the quiz score (6–18), replacing the discrete config-file bucket lookup. Tabung Haji is dropped from the formula entirely (brief: "Remove Tabung Haji"); only Risk-free cash, ASB, and Gold remain. | Produces a smooth, non-bucketed split as requested while staying auditable/testable. |
| A4 | ROI: "give option to customize the contribution instead of monthly... input for jan, feb etc" — doesn't say the exact horizon or whether monthly-average mode should be removed. | A toggle is added: **Equal monthly** (existing single input, default) vs **Custom by month** (a 12-row month-by-month input, labeled Jan–Dec, reusable in a repeating 12-month cycle for horizons beyond 12 months). Both modes recompute the chart live (debounced 200 ms) as the user types. | Keeps the simple path for most users while adding the exact "input for jan, feb etc" capability requested, without removing existing functionality. |
| A5 | "1 HTML to 1 Java file architecture" — whether shared data access breaks this. | Treated as "1 Java controller file per page," with a small number of named, shared *non-controller* utility/service classes documented explicitly as the sole exception (§3.4). | A strict literal 1:1 mapping with zero shared code would force every page to re-parse `data/investments.txt` independently, risking drift; a documented exception is safer and still simple. |
| A6 | Compare "better attribute" highlighting direction isn't specified per attribute (e.g., is lower risk always "better"?). | Per-attribute comparison direction table defined in §5.3 (e.g., lower start-from amount wins, higher return wins, lower risk wins, more liquid wins). Ties are not highlighted. | Needed to make "highlight the better one" implementable; directions are the common-sense educational reading of each metric. |
| A7 | Font: brief says "Poppins or other better font that is more readable." | Poppins is used for display/headings (it is the closer visual match to Apple's geometric-but-friendly sans, and was named explicitly); body text uses **Inter** for sustained reading, since Poppins' geometric letterforms reduce legibility at small body sizes and Apple's own guidance (HIG Typography) prioritizes legibility over brand voice for body copy. | Honors the explicit brand ask (Poppins) while meeting the "more readable" requirement for paragraphs. |

If any of A1–A7 should be changed, flag it before development starts; everything downstream in this document assumes these decisions.

---

## 2. Global Design System

### 2.1 Design principles (adapted from Apple HIG)

Apple's Human Interface Guidelines (developer.apple.com/design/human-interface-guidelines) organize around foundations — Color, Typography, Materials, Layout, Motion — that create clarity and depth without decoration. For a student-facing finance education site, the relevant translations are:

1. **Clarity over decoration.** Content (numbers, risk levels, copy) is the interface. Generous negative space replaces borders and boxes where possible; a border or fill is only added when it clarifies grouping or state (selected, saved, error).
2. **Deference.** Chrome (nav, buttons, chrome bars) recedes; a translucent, blurred sticky header lets content scroll beneath it rather than fighting for attention (HIG "Materials").
3. **Depth through motion, not shadow stacking.** Hierarchy is communicated by what moves, how fast, and in what order on scroll/hover/focus — not by heavy drop-shadows. See §2.5.
4. **One idea per screen region.** Apple's product pages present one claim + one supporting visual per scroll section. The new Home page (§4.1) follows this "slide" rhythm; dashboards (Library/ROI/Compare) keep this principle at the component level — one card, one job.
5. **Legible at every size.** Text sizes, contrast ratios (≥4.5:1 body, ≥3:1 large text) and tap targets (≥44×44px) carry over unchanged from the current build, which already does this well — do not regress it.

### 2.2 Color tokens

The existing palette is preserved (it already encodes meaning: risk scale r1–r5, gain/loss) but the *surfaces* move to an Apple-style near-white/near-black neutral system with a single confident accent, and the saturated brand colors are reserved for small data-encoding moments (risk dots, profile badges) rather than large fills.

```css
:root {
  /* Neutrals — Apple-style editorial canvas */
  --paper:      #FAFAFA;   /* page background */
  --surface:    #FFFFFF;   /* card / panel background */
  --surface-2:  #F5F5F7;   /* Apple's signature light-grey panel tone */
  --ink:        #1D1D1F;   /* Apple's near-black body/heading text */
  --muted:      #6E6E73;   /* Apple's secondary-text grey */
  --line:       #D2D2D7;   /* hairline borders */
  --navy:       #10243A;   /* retained brand anchor, used sparingly (footer, chat user bubble) */

  /* Accent — single confident blue, Apple system-blue family */
  --accent:       #0071E3;
  --accent-hover: #0077ED;
  --accent-press: #006EDB;
  --accent-tint:  #E8F2FD;

  /* Brand teal, retained for "Melabor" identity moments (logo mark, links) */
  --teal: #0E5A57;
  --tint: #DDEDEA;

  /* Risk scale — unchanged, now used only as small dots/segments, never large fills */
  --r1: #1E8E6E; --r2: #6FA83A; --r3: #D9A21B; --r4: #E0742B; --r5: #C2412D;
  --gain: #1E8E6E; --loss: #C2412D;

  --radius-sm: 10px;
  --radius-md: 14px;
  --radius-lg: 22px;   /* Apple-style generous card rounding */
  --radius-pill: 999px;
}

@media (prefers-color-scheme: dark) {
  :root {
    --paper: #000000; --surface: #1D1D1F; --surface-2: #161617;
    --ink: #F5F5F7; --muted: #A1A1A6; --line: #3A3A3C;
    --accent-tint: #0A1E2E;
  }
}
```

Usage rule: large surfaces (page background, card fills) are always neutral (`--paper`, `--surface`, `--surface-2`). Color is reserved for (a) the single accent on primary actions/links, (b) small risk/profile indicators, (c) gain/loss deltas. This is the single biggest visual shift from the current build and is what makes the app read as "Apple" rather than "fintech dashboard."

### 2.3 Typography

Google Fonts, loaded once in `globals.css`:

```css
@import url('https://fonts.googleapis.com/css2?family=Poppins:wght@400;500;600;700;800&family=Inter:wght@400;500;600;700&display=swap');

:root {
  --font-display: 'Poppins', 'SF Pro Display', system-ui, sans-serif; /* headings, nav, buttons, badges, big numbers */
  --font-body: 'Inter', 'SF Pro Text', system-ui, sans-serif;          /* paragraphs, labels, table cells, chat text */
}
```

Why two fonts (see A7): Poppins is geometric and distinctive — excellent for short, large, branded strings (H1s, hero claims, button labels, the profile badge "Moderate"). Its evenly-weighted geometric circles lose crispness in long paragraphs at 14–16px, which is where Apple's HIG Typography guidance is strict about legibility. Inter is near-neutral, has a tall x-height tuned for small sizes, and sits comfortably next to Poppins because both are low-contrast grotesque-derived faces — they don't visually clash the way e.g. Poppins + Georgia would.

Type scale (desktop / mobile), all using `--font-display` for weight ≥600 items and `--font-body` otherwise:

| Token | Desktop | Mobile | Weight | Font | Use |
|---|---|---|---|---|---|
| `--text-hero` | 64px / 1.05 | 36px / 1.1 | 700 | display | Home page hero claim only |
| `--text-h1` | 40px / 1.1 | 28px / 1.15 | 700 | display | Page titles |
| `--text-h2` | 26px / 1.2 | 22px / 1.2 | 600 | display | Section titles |
| `--text-h3` | 19px / 1.3 | 17px / 1.3 | 600 | display | Card titles |
| `--text-lead` | 19px / 1.5 | 17px / 1.5 | 400 | body | Page intro paragraph |
| `--text-body` | 16px / 1.55 | 15px / 1.55 | 400 | body | Default paragraph/label |
| `--text-small` | 13px / 1.5 | 13px / 1.5 | 400/700 | body | Meta, captions, helper text |
| `--text-mono-num` | inherit | inherit | 600 | body | `tabular-nums`, for all RM figures |

Letter-spacing: `-0.02em` on all `--font-display` headings ≥ 26px (Apple tightens tracking at large sizes); `0` elsewhere.

### 2.4 Spacing & layout grid

8px base unit, same as current build, extended with Apple-style generous outer margins:

```css
:root {
  --space-1: 4px;  --space-2: 8px;  --space-3: 12px; --space-4: 16px;
  --space-5: 24px; --space-6: 32px; --space-7: 48px; --space-8: 64px; --space-9: 96px;
  --container-max: 1120px;     /* body content */
  --container-wide: 1400px;    /* home page hero/feature-tile sections */
}
```

Breakpoints (unchanged from current Tailwind defaults, kept for continuity): `sm 640px`, `md 768px`, `lg 1024px`, `xl 1280px`. Section vertical rhythm on the new Home page uses `--space-9` (96px) between "slides"; interior app pages (Library/ROI/Compare/Recommend/Melaboss) keep the current tighter `--space-6`–`--space-7` rhythm since they are task screens, not a marketing scroll.

**Dynamic layout** (brief global #4): every grid is defined with `auto-fit`/`minmax()` or CSS `container-type: inline-size` (already used for the compare table) rather than fixed breakpoint column counts. A card grid never assumes 1/2/3-column counts, e.g.:

```css
.card-grid { display: grid; gap: var(--space-5); grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); }
```

This replaces the current fixed `sm:grid-cols-2 xl:grid-cols-3` with a fluid grid that re-flows at any viewport width, not just the named breakpoints.

### 2.5 Motion & transitions ("Apple hover/animation feel" — brief global #1)

Researched reference: Apple's product and marketing pages use a slow, confident ease — commonly modeled as `cubic-bezier(0.28, 0.11, 0.32, 1)` — materially different from Material Design's sharper `cubic-bezier(0.4, 0, 0.2, 1)`. Apple also leans on **scale + shadow-lift** for hover rather than color changes, and uses **opacity/translate fades** (not slides) for content entering on scroll, timed around 400–600ms so it reads as deliberate rather than snappy.

```css
:root {
  --ease-apple: cubic-bezier(0.28, 0.11, 0.32, 1);
  --ease-apple-in: cubic-bezier(0.42, 0, 1, 1);
  --ease-apple-out: cubic-bezier(0, 0, 0.58, 1);
  --dur-fast: 200ms;     /* micro: button press, checkbox, focus ring */
  --dur-standard: 400ms; /* hover lift, card reveal, tab switch */
  --dur-slow: 600ms;     /* page/section fade-in, hero entrance */
}

.hoverable {
  transition: transform var(--dur-standard) var(--ease-apple),
              box-shadow var(--dur-standard) var(--ease-apple),
              border-color var(--dur-standard) var(--ease-apple);
}
.hoverable:hover {
  transform: translateY(-2px) scale(1.01);
  box-shadow: 0 12px 28px rgba(0,0,0,0.10);
}
.hoverable:active {
  transform: translateY(0) scale(0.99);
  transition-duration: var(--dur-fast);
}

/* Primary buttons: Apple CTA hover = slight scale + background shift, no movement */
.btn-primary {
  background: var(--accent);
  transition: background-color var(--dur-fast) var(--ease-apple), transform var(--dur-fast) var(--ease-apple);
}
.btn-primary:hover { background: var(--accent-hover); transform: scale(1.02); }
.btn-primary:active { background: var(--accent-press); transform: scale(0.98); }

/* Scroll-reveal (Home page sections) */
.reveal { opacity: 0; transform: translateY(24px); transition: opacity var(--dur-slow) var(--ease-apple-out), transform var(--dur-slow) var(--ease-apple-out); }
.reveal.is-visible { opacity: 1; transform: translateY(0); }
```

`prefers-reduced-motion: reduce` is honored exactly as the current build already does (animation durations collapsed to ~0), carried over unchanged — this is one accessibility pattern that must not regress.

Implementation note for agents: `.reveal` sections are toggled with a single shared `IntersectionObserver` registered once in `globals.js` (already the pattern used for the nav popover sync) — do not re-implement per page.

### 2.6 Iconography (brief: Library #1 — shariah + bookmark icons)

Use **Lucide** icons (MIT-licensed, outline style — visually closest to SF Symbols' line weight and optical sizing) loaded as inline SVG `<symbol>` sprite in `globals.js`-adjacent `icons.svg`, referenced via `<svg class="icon"><use href="/icons.svg#bookmark"/></svg>`. Required icon set:

| Icon | Lucide name | Used for |
|---|---|---|
| Bookmark (outline/filled) | `bookmark` / `bookmark-check` (filled when saved) | Library save toggle, replacing the text "Save/Saved" button |
| Shield-check | `shield-check` | Shariah-compliant badge |
| Circle (muted) | `circle` | Non-Shariah / conventional badge |
| Chevron-right | `chevron-right` | Home feature tile links, nav disclosure |
| Send | `send` | Melaboss chat send button |
| Sparkles | `sparkles` | Melaboss assistant avatar / "Ask Melaboss" branding |
| Plus / Minus | `plus` / `minus` | ROI custom-month row stepper |
| Check | `check` | Compare "better value" cell indicator (optional tiny check mark beside highlighted cell) |

Icon sizing: 20px default, 16px inline-with-text, 28px for empty-state illustrations. Icon color inherits `currentColor` so it follows text/button state automatically (no separate icon-color tokens).

### 2.7 Elevation & materials

Two elevation levels only (Apple's flat system avoids deep shadow stacks):

```css
--shadow-1: 0 1px 2px rgba(0,0,0,0.04), 0 1px 1px rgba(0,0,0,0.03); /* resting card */
--shadow-2: 0 12px 28px rgba(0,0,0,0.10);                           /* hover / dialog / sticky nav after scroll */
--blur-nav: saturate(180%) blur(20px);
```

Sticky header becomes a translucent material:

```css
header { background: color-mix(in srgb, var(--surface) 72%, transparent); backdrop-filter: var(--blur-nav); -webkit-backdrop-filter: var(--blur-nav); border-bottom: 1px solid var(--line); }
```

### 2.8 Core components (states defined once, reused everywhere)

- **Button — primary**: pill or `--radius-md`, `--accent` fill, white text, Poppins 600. Hover/active per §2.5.
- **Button — secondary**: transparent fill, 1px `--line` border, `--ink` text; hover sets `border-color: var(--accent)` over `--dur-standard`.
- **Card**: `--surface` fill, `--radius-lg`, `--shadow-1` resting, `.hoverable` behavior when the whole card is interactive (Library cards, Home feature tiles), `--shadow-2` + translateY(-2px) on hover.
- **Input/select/textarea**: `--surface` fill, 1px `--line` border, `--radius-sm`, focus state = 2px `--accent` ring + `border-color: var(--accent)`, transition `--dur-fast`.
- **Badge/chip**: `--radius-pill`, 12px/6px padding, `--text-small` 700 weight, background = semantic tint (`--tint` for Shariah, `--accent-tint` for info, risk/profile colors for profile badges).
- **Dialog**: unchanged structural behavior (`<dialog>` element, `::backdrop`), restyled with `--radius-lg` and `--shadow-2`, backdrop `rgba(0,0,0,0.4)` + `backdrop-filter: blur(6px)`.
- **Sticky nav**: material per §2.7; active link underline becomes an accent-colored 2px pill-rounded bar that slides between links on route change via `transform` (not recreated per page — shared `globals.js` positions it with `getBoundingClientRect`).

### 2.9 Accessibility (carried over, not regressed)

The existing codebase already does this well: skip link, `aria-live` regions for async status, `role="alert"` for errors, `:focus-visible` rings, `prefers-reduced-motion`, `forced-colors` fallback borders on color-only indicators, dialog focus trapping via native `<dialog>`. **All of this is preserved unchanged.** The only additions required by the redesign:
- Icon-only buttons (bookmark, send) must keep an `sr-only` text label (already the pattern used for save buttons — extend it, don't replace it).
- The new accent blue `#0071E3` on white background must be checked at ≥4.5:1 for text use — it is used for icon/link color and large UI only; body text stays `--ink`/`--muted`.
- New scroll-reveal motion (§2.5) must no-op entirely under `prefers-reduced-motion: reduce` (content simply renders visible, no opacity/transform transition).

---

## 3. Application architecture

### 3.1 Stack recap

- **Spring Boot** serves both the static frontend (`src/main/resources/static/**`) and JSON APIs from the same JAR.
- **No database** — all persisted state (saved investments, suggestion history, chat log) lives in plain-text files under a top-level `data/` directory, read/written on each request. This is an explicit existing product decision (footer copy: "stored in plain text on this server so they reload after a restart") and is unchanged by this redesign.
- **No client framework** — vanilla JS per page, a shared `globals.js`/`globals.css`, consistent with the current build.

### 3.2 Route map

| Route | HTML file | Java file (1:1) | Role |
|---|---|---|---|
| `GET /` | `static/index.html` | `HomeController.java` | **NEW.** Apple-style intro/landing page, no forms, links out to every feature. |
| `GET /library` | `static/library/page.html` | `LibraryController.java` | Investment catalog (this is the *old* `index.html`, relocated + restyled). Also owns `/api/investments`, `/api/saved`, `/api/investments/{id}/save`, `/api/investments/{id}/estimate`. |
| `GET /roi` | `static/roi/page.html` | `RoiController.java` | ROI projector. Also owns `/api/roi`. |
| `GET /compare` | `static/compare/page.html` | `CompareController.java` | Side-by-side compare (2–3 items). Also owns `/api/compare`. |
| `GET /recommend` | `static/recommend/page.html` | `RecommendController.java` | Risk quiz + math-based split. Also owns `/api/suggestions`, `/api/suggestions/history`, `/api/suggestions/config`. |
| `GET /chatbot` | `static/chatbot/page.html` | `ChatbotController.java` | Ask Melaboss. Also owns `/api/chat`. |

Each controller above is a single `@Controller` class that (a) maps its page's GET route to return the static HTML (or simply relies on Spring's static-resource handling, with the controller only needed for the API methods — agent's choice, documented per-file in §3.6) and (b) declares all `@ResponseBody`/`@RestController`-style methods that page's JS calls. No page's controller calls another page's controller.

### 3.3 Full file manifest

```
melabor/
├── data/                                   # plain-text persistence (unchanged mechanism)
│   ├── investments.txt                     # seed catalog, one record per investment
│   ├── saved.txt                           # saved investment IDs
│   ├── suggestion_history.txt              # recommend quiz results log
│   ├── allocation-config.txt               # RETAINED for reference/back-compat display only;
│   │                                       #   no longer drives the split (see §5.2) — kept so
│   │                                       #   the "How the split is chosen" panel has source data
│   └── ai_log.txt                          # Melaboss conversation log
│
├── src/main/java/com/melabor/
│   ├── MelaborApplication.java             # Spring Boot entry point (@SpringBootApplication)
│   │
│   ├── common/                             # SHARED, non-page-specific — the documented exception (§3.4)
│   │   ├── Investment.java                 # plain data record: id, name, group, shariahStatus, riskMin/Max,
│   │   │                                   #   returns[], startFrom, minAmount, minimumEntry[], liquidity,
│   │   │                                   #   platform, whoCanJoin, eligibility[], riskSummary, shariahType
│   │   ├── InvestmentRepository.java       # loads/parses data/investments.txt once at startup, in-memory list,
│   │   │                                   #   exposes findAll(), findById(), filterByGroup()
│   │   └── PlainTextStore.java             # tiny generic helper: readLines(path)/appendLine(path,…)/writeAll(path,…)
│   │                                       #   used by Library (saved.txt), Recommend (suggestion_history.txt),
│   │                                       #   Chatbot (ai_log.txt) — avoids 3 copies of file I/O boilerplate
│   │
│   ├── home/
│   │   └── HomeController.java             # GET "/" → static/index.html (no API needed)
│   │
│   ├── library/
│   │   └── LibraryController.java          # GET "/library"; /api/investments; /api/saved; /api/investments/{id}/save (POST+DELETE); /api/investments/{id}/estimate
│   │
│   ├── roi/
│   │   └── RoiController.java              # GET "/roi"; /api/roi (now accepts optional monthly-breakdown array, §4.3)
│   │
│   ├── compare/
│   │   └── CompareController.java          # GET "/compare"; /api/compare (now validates 2–3 ids, returns per-cell "better" flags, §5.3)
│   │
│   ├── recommend/
│   │   └── RecommendController.java        # GET "/recommend"; /api/suggestions (POST, now math-based, §5.2);
│   │                                       #   /api/suggestions/history (GET/DELETE); /api/suggestions/config (GET, for the disclosure panel)
│   │
│   └── chatbot/
│       └── ChatbotController.java          # GET "/chatbot"; /api/chat (POST) — AI call + fallback + ai_log.txt append
│
└── src/main/resources/static/
    ├── index.html                          # NEW — Apple-style home/intro
    ├── index.js                            # NEW — hero + feature-tile scroll-reveal wiring
    ├── favicon.svg
    ├── icons.svg                           # NEW — Lucide sprite (§2.6)
    ├── globals.css                         # updated with tokens in §2
    ├── globals.js                          # updated: adds IntersectionObserver reveal helper, nav underline slider
    ├── library/
    │   ├── page.html                       # moved+restyled from old root index.html
    │   └── page.js                         # updated: bookmark/shield icons, liquidity field removed from card
    ├── roi/
    │   ├── page.html                       # updated: contribution-mode toggle
    │   └── page.js                         # updated: per-month input handling, live debounce
    ├── compare/
    │   ├── page.html                       # updated: Apple-compare visual style, 2–3 limit copy
    │   └── page.js                         # updated: max-3 validation, best-value cell highlighting
    ├── recommend/
    │   ├── page.html                       # updated: result hidden until submit, Tabung Haji removed
    │   └── page.js                         # updated: no live preview, 3-bucket result
    └── chatbot/
        ├── page.html                       # updated: Gemini/Claude-style chat shell
        └── page.js                         # updated: typing indicator, auto-grow textarea, avatar
```

### 3.4 Shared-code exception, explained

Per Assumption A5: `common/Investment.java`, `common/InvestmentRepository.java`, and `common/PlainTextStore.java` are the only files not owned by a single page. They exist because:
- Library, ROI, and Compare all need the *same* investment catalog — loading/parsing it three times from three independent copies of parsing logic would let the three pages silently disagree about a field (e.g., risk range) if the format ever changes.
- Library, Recommend, and Chatbot all append to a plain-text log file with the same "read all lines / append one line / atomically rewrite" pattern — `PlainTextStore` is 3 tiny static methods, not a framework.

No shared file contains page-specific business logic (allocation math stays in `RecommendController`, ROI math stays in `RoiController`, compare-highlight math stays in `CompareController`) — only data *access* is shared, never behavior.

### 3.5 High-level data flow (per request)

```
Browser (page.js)
   │  fetch('/api/...')                         window.api() helper in globals.js,
   ▼                                              unchanged contract: throws Error(message) on !res.ok
Spring Controller (one per page)
   │  reads   → common.InvestmentRepository (in-memory, loaded once from data/investments.txt)
   │  reads   → common.PlainTextStore.readLines(dataFile)      [saved.txt / suggestion_history.txt / ai_log.txt]
   │  writes  → common.PlainTextStore.appendLine / writeAll    [on save/unsave, on suggestion submit, on chat]
   ▼
JSON response (unchanged shape vs. current API — see each page's §4.x "API contract" box)
   ▼
page.js renders → DOM (escapeHtml everywhere user/catalog text is interpolated, unchanged safety practice)
```

---

## 4. Page-by-page specifications

Each page below lists: Purpose, Layout, Apple-style treatment, Motion, Data flow / API, Key pseudocode, and an Acceptance checklist tracing back to the brief.

---

### 4.1 Home — `/` (NEW)

**Purpose:** Apple-homepage-style introduction to Melabor. Zero forms, zero data fetching beyond static content — pure marketing/orientation, so a brand-new visitor understands what the site does and where to go.

**Layout (desktop, top to bottom "slides," each `min-height: 80vh`, Apple-style one-claim-per-section):**

1. **Hero** — centered, `--text-hero` claim ("Investing, explained for Malaysian students."), one-line subhead (`--text-lead`, `--muted`), two buttons (`btn-primary` "Explore the library" → `/library`, `btn-secondary` "Ask Melaboss" → `/chatbot`). Background: subtle radial gradient from `--accent-tint` to `--paper`.
2. **Feature tile grid** — 5 tiles, one per page (Library, ROI, Compare, Recommend, Melaboss), `auto-fit minmax(260px,1fr)` grid. Each tile: icon, `--text-h3` title, one-sentence description, `chevron-right` affordance, entire tile is a `.hoverable` link.
3. **"How it works" 3-step strip** — numbered steps (Explore → Compare/Project → Decide with Melaboss), horizontal on desktop/stacked on mobile, connected by a thin animated line that draws in on scroll (stroke-dashoffset transition, respects reduced-motion).
4. **Disclaimer strip** — same educational-only disclaimer currently shown on the chatbot page, surfaced here once up front (`--surface-2` background, `shield` icon) so it's seen before any numbers are.
5. **Footer** — unchanged content/copy from current footer, restyled with new tokens.

**Motion:** Every section from #2 onward starts as `.reveal` (opacity 0, translateY 24px) and animates to visible when 20% in viewport (shared `IntersectionObserver`, threshold 0.2, `rootMargin: "0px 0px -10% 0px"`). Hero is visible immediately (no reveal — it's above the fold). Feature tiles hover per §2.5 `.hoverable`.

**Data flow:** None — fully static HTML, `index.js` only wires the IntersectionObserver reveal and the step-strip line draw. `HomeController.java` requires no API methods, only the page route (or none at all if Spring's static resource handler serves `/` → `index.html` directly, in which case the file still exists for documentation/consistency but may be a one-line `@Controller` redirect-free mapping).

**Pseudocode — `index.js`:**
```
on DOMContentLoaded:
  sections = all elements with class "reveal"
  observer = new IntersectionObserver(entries => {
    for entry in entries:
      if entry.isIntersecting: entry.target.classList.add("is-visible"); observer.unobserve(entry.target)
  }, { threshold: 0.2, rootMargin: "0px 0px -10% 0px" })
  for s in sections: observer.observe(s)

  if NOT matchMedia("(prefers-reduced-motion: reduce)").matches:
    animate step-strip connector line via stroke-dashoffset on scroll into view
  else:
    show all sections and the full connector line immediately, skip observer entirely
```

**Acceptance checklist:**
- [ ] `index.html` is a new, distinct page from the library grid (brief global requirement).
- [ ] Introduces all 5 features including Melaboss, each linking out correctly.
- [ ] Reads as a single-scroll "Apple homepage" rhythm — one claim, one visual, per section.
- [ ] Fully keyboard-navigable (tiles are real `<a>` elements, not click-only `<div>`s).

---

### 4.2 Library — `/library`

**Purpose:** unchanged from current build (browse/filter/search the investment catalog, save favorites, view detail + one-year estimate). Visual and information-density changes only.

**Changes from current build (brief: Library #1, #2):**
1. **Shariah status → icon, not text pill.** Replace the `shariahStatus` text badge with a `shield-check` icon (filled, `--teal` color) + `sr-only` "Shariah-compliant" when `shariahStatus === 'Shariah'`, or a muted outline `circle` icon + `sr-only` "Conventional" otherwise. Icon sits inline next to the group pill, not as a separate wide badge — reclaims horizontal space.
2. **Save → bookmark icon button.** Replace the text "Save"/"Saved" button with an icon-only circular button (36×36px) using `bookmark` (outline) / `bookmark-check` (filled, `--accent` color, when saved). Keep `aria-pressed` and an `sr-only` label exactly as now ("Save Amanah Saham Bumiputera" / "Saved Amanah Saham Bumiputera") — only the visible content changes from text to icon.
3. **Liquidity removed from the card.** The `liquidity` field is dropped from the card's `<dl>` entirely (was taking a full grid cell). The two remaining fields (Returns, Risk) plus Started-from now sit in a tighter 3-field row. Liquidity is **not** removed from the detail dialog — it is still fully described there, per the brief's intent to reduce card density specifically, not hide the data.

**Card layout after changes (left to right, top to bottom):**
```
[Group pill]                              [shield-check / circle icon]
Investment Name (h3)
Platform (muted, small)
┌─────────────┬─────────────┬─────────────┐
│ Returns     │ Risk (dots) │ Started from│
└─────────────┴─────────────┴─────────────┘
[View details — primary, flex-1]  [🔖 bookmark — icon-only, 36×36]
```

**Motion:** cards are `.hoverable`; bookmark icon button has its own micro-interaction — on toggle, the icon does a 200ms scale 1 → 1.2 → 1 "pop" (`transform: scale()` keyframe) using `--ease-apple`, respecting reduced-motion (pop skipped, state still changes instantly).

**Data flow / API — unchanged contract**, exactly as current: `GET /api/investments?filter=`, `GET /api/saved`, `POST|DELETE /api/investments/{id}/save`, `GET /api/investments/{id}/estimate?amount=`. No backend behavior changes — this page is a pure visual refresh.

**Pseudocode — card render (delta from current `page.js` `card()`):**
```
function card(investment):
  shariahIcon = investment.shariahStatus === 'Shariah'
      ? icon('shield-check', color=teal, label='Shariah-compliant')
      : icon('circle', color=muted, label='Conventional')
  bookmarkIcon = saved.has(investment.id)
      ? icon('bookmark-check', color=accent)
      : icon('bookmark', color=muted)
  return cardMarkup with:
      header: groupPill + shariahIcon   // was: groupPill + text shariahStatus pill
      body fields: [Returns, Risk, Started from]   // liquidity field deleted
      footer: [View details button, iconButton(bookmarkIcon, aria-pressed, sr-only label)]
```

**Acceptance checklist:**
- [ ] Shariah/conventional communicated by icon, not a text pill.
- [ ] Save communicated by bookmark icon, not "Save"/"Saved" text (sr-only text retained for a11y).
- [ ] Liquidity no longer appears on the card; still present in the detail dialog.
- [ ] All existing filter/search/save/estimate functionality behaves identically.

---

### 4.3 ROI — `/roi`

**Purpose:** unchanged (project growth of one investment with contributions over time). Brief change: let the user customize contribution **per month** instead of (or alongside) a single flat monthly figure, viewing the effect live.

**New control — Contribution mode toggle**, replacing the single "Monthly contribution" field's position:

```
Contribution mode:  ( • Equal monthly )   ( ○ Custom by month )

[Equal monthly selected]
  Monthly contribution (RM): [ 200 ]

[Custom by month selected]
  Jan [ 200 ]   Feb [ 200 ]   Mar [ 150 ]   Apr [ 150 ]
  May [ 200 ]   Jun [ 0   ]   Jul [ 300 ]   Aug [ 200 ]
  Sep [ 200 ]   Oct [ 200 ]   Nov [ 200 ]   Dec [ 400 ]
  (12 compact inputs in a 3×4 / 4×3 responsive grid; for horizons beyond
   12 months, this 12-month pattern repeats cyclically — Jan again at month 13.)
```

Both modes feed the same chart/table/summary — the projection recomputes **live** (debounced 200ms on every keystroke, reusing the existing `debounce()` helper already in `globals.js`), not only on explicit submit. The existing "1 year / 3 years / 5 years" quick buttons and the investment selector are unchanged.

**Motion:** switching the radio toggle cross-fades the two input panels (`opacity`/`height` transition, `--dur-standard`, `--ease-apple`) rather than an abrupt show/hide. Chart redraw on each live recompute fades the new SVG path in over `--dur-fast` instead of popping (avoids a flashing feel while typing).

**Data flow / API:** `GET /api/roi` gains two optional query behaviors:
- Existing: `?id=&monthly=&months=` (equal-monthly mode, unchanged — default/back-compat).
- New: `?id=&months=&contributions=200,200,150,150,200,0,300,200,200,200,200,400` — a comma-separated 12-value list (cents/ringgit as currently formatted) that `RoiController` cycles across the requested `months` horizon instead of multiplying a flat `monthly` figure.

**Pseudocode — `RoiController.projectGrowth` (delta):**
```
function projectGrowth(investment, months, monthlyFlat OR contributions[12]):
  invested[0] = 0; conservative[0] = average[0] = best[0] = 0
  for month in 1..months:
    contributionThisMonth = contributions != null
        ? contributions[(month - 1) mod 12]
        : monthlyFlat
    invested[month]      = invested[month-1]      + contributionThisMonth
    conservative[month]  = (conservative[month-1] + contributionThisMonth) * (1 + returnLow/100/12)
    average[month]       = (average[month-1]      + contributionThisMonth) * (1 + returnMid/100/12)
    best[month]          = (best[month-1]         + contributionThisMonth) * (1 + returnHigh/100/12)
  return { invested, conservative, average, best, months, returnLow, returnHigh, name }
```

**Pseudocode — `page.js` live recompute:**
```
monthInputs = 12 inputs named jan..dec
debouncedProject = debounce(project, 200)
for input in monthInputs: input.addEventListener('input', debouncedProject)
modeToggle.addEventListener('change', () => {
  crossfade(equalPanel, customPanel)
  debouncedProject()
})

function buildQuery():
  if mode === 'custom':
    values = monthInputs.map(i => Number(i.value) || 0)
    return '&contributions=' + values.join(',')
  else:
    return '&monthly=' + Number(monthlyInput.value)
```

**Acceptance checklist:**
- [ ] User can switch to a per-month (Jan…Dec) contribution input.
- [ ] Chart/summary/table update in real time as values change (debounced, not requiring a submit click).
- [ ] Equal-monthly mode still works exactly as before (no regression).
- [ ] 12-month pattern cycles correctly for horizons > 12 months.

---

### 4.4 Compare — `/compare`

**Purpose:** unchanged (side-by-side attribute comparison). Brief changes: restyle to resemble Apple's iPhone Compare page; highlight the better value per attribute; cap selection at 2–3 instead of 2–5.

**Apple Compare reference (apple.com/my/iphone/compare):** fixed-width columns per product with a sticky product-identity header (name + a visual), a sticky left-hand attribute-label rail, alternating-tint row bands for scannability, and generous row padding — no dense grid lines. The existing build's `.compare-table` (sticky header + sticky first column, `table-scroll` container) already implements the *mechanical* pattern Apple uses; this task is primarily **visual** restyling plus **new highlight logic** plus the **selection-count change**.

**Visual changes:**
- Row padding increased (`1rem 1.25rem` vs current `0.75rem 1rem`) and alternating row tint (`--surface` / `--surface-2`) replaces the single hairline-only separation, to read more like Apple's banded compare rows.
- The top-of-table "product header" row becomes visually heavier: investment name at `--text-h3`, group pill beneath it, mimicking Apple's device-name-over-image header.
- Card view (mobile) gets the same banded-row treatment inside each `<dl>`.

**Best-value highlighting (brief Compare #2):** the better cell per attribute row gets a soft highlight: background `--accent-tint`, plus a small `check` icon before the value, plus `font-weight: 600`. Direction per attribute is defined in §5.3. Ties (equal values) get no highlight on either side. This is computed server-side (`CompareController` returns a `winnerIndex` per row, or `null` for ties/non-comparable rows like free-text liquidity descriptions) so `page.js` only renders what it's told — no client-side guessing of "better."

**Selection cap (brief Compare #3):** "Choose 2 to 5" copy and validation become "Choose 2 to 3" everywhere: the fieldset legend, the `selectionCount` status text, the checkbox-disable-at-cap logic (disable remaining unchecked boxes once 3 are checked, same pattern as the current 5-cap disable), and server-side validation in `/api/compare` (400 if `ids.length` is outside 2–3).

**Data flow / API — response shape gains a highlight field:**
```
GET /api/compare?ids=a,b,c  →
{
  "names": ["ASB", "Gold Account", "Tabung Haji"],
  "rows": [
    { "label": "Started from", "values": ["RM10", "RM100", "RM10"], "winnerIndex": 0 },
    { "label": "Expected return", "values": ["5-6%", "3-9%", "4-5%"], "winnerIndex": null },
    { "label": "Liquidity", "values": ["Instant", "T+2 days", "Instant"], "winnerIndex": null }
  ]
}
```
`winnerIndex: null` means either a tie or a non-numeric/non-rankable attribute (e.g., free-text liquidity descriptions, eligibility lists) — those rows render with no highlight, exactly as today, just restyled.

**Pseudocode — `CompareController.compare` (delta):**
```
function compare(ids):
  if ids.length < 2 or ids.length > 3: throw 400 "Choose between 2 and 3 investments."
  investments = ids.map(repository.findById)
  rows = []
  for attribute in COMPARABLE_ATTRIBUTES:         // defined in §5.3 with direction + extractor
    values = investments.map(attribute.extractor)
    displayValues = investments.map(attribute.formatter)
    winnerIndex = attribute.rankable
        ? indexOfBest(values, attribute.direction)   // null if tie
        : null
    rows.push({ label: attribute.label, values: displayValues, winnerIndex })
  return { names: investments.map(i => i.name), rows }
```

**Pseudocode — `page.js` render (delta):**
```
function render(data):
  rows = data.rows.map(row =>
    '<tr><th>' + row.label + '</th>' +
    row.values.map((v, i) =>
      i === row.winnerIndex
        ? '<td class="cell-winner">' + checkIcon() + escapeHtml(v) + '</td>'
        : '<td>' + escapeHtml(v) + '</td>'
    ).join('') + '</tr>'
  ).join('')
```

**Acceptance checklist:**
- [ ] Visual style reads as an Apple-compare-page derivative: banded rows, generous padding, strong product-name header.
- [ ] Better-value cell is visually highlighted per attribute, computed server-side, tie-safe.
- [ ] Selection is capped at 3, floored at 2, in both UI copy and API validation.

---

### 4.5 Recommend — `/recommend`

**Purpose:** unchanged (risk quiz → suggested RM split). Brief changes: remove Tabung Haji; compute the split with a continuous formula instead of a fixed config-file bucket; don't reveal the result until the quiz is fully answered.

**Removed:** Tabung Haji bucket entirely — from the result buckets, the history table columns, and the allocation-config disclosure table. The remaining buckets are **Risk-free cash**, **ASB**, **Gold** (three, not four).

**No live/partial preview (brief Recommend #2):** The "Your suggested split" panel stays in its empty state (`result-empty`, current copy: "Answer the quiz to see...") until *all six* questions are answered **and** the form is submitted. This already matches the current build's behavior structurally (result only renders after a successful `/api/suggestions` POST) — the explicit requirement here is to confirm/guarantee no partial result is ever shown mid-quiz, so: the submit button remains disabled (not just validated on click) until `collectAnswers()` returns a complete, non-null array, re-checked on every radio change.

**Math-based split (brief Recommend #1, §5.2 has the full formula):** Replace `allocation-config.txt` bucket lookup with a continuous function of the quiz score (6–18 → risk-free %, ASB %, gold % via linear interpolation between a "fully conservative" anchor and a "fully aggressive" anchor, each RM figure then rounded to the nearest RM5 as before). The "How the split is chosen" disclosure panel is updated to show the two anchor points and the interpolation line (e.g., a small inline bar/gradient) instead of a 3-row table, since there are no longer discrete named profiles driving the percentages directly — the **profile badge** (Conservative/Moderate/Aggressive) is retained purely as a *label* derived from which third of the 6–18 score range the result falls into, for UI color-coding continuity, but it no longer determines the percentages itself.

**Data flow / API:**
```
POST /api/suggestions  { amount, answers: [1-3 × 6] }  →
{
  "profile": "moderate",              // label only, derived from score thirds — not used to pick %s
  "score": 12,
  "amount": 1000,
  "timestamp": "...",
  "buckets": [
    { "name": "Risk-free cash", "pct": 38, "amount": 380 },
    { "name": "ASB",            "pct": 47, "amount": 470 },
    { "name": "Gold",           "pct": 15, "amount": 150 }
  ]
}
```
`GET /api/suggestions/history` and `DELETE /api/suggestions/history` are unchanged except their records now carry 3 bucket amounts, not 4 (Tabung Haji columns removed from the history card template in `page.js`).

**Acceptance checklist:**
- [ ] Tabung Haji no longer appears anywhere on this page (buckets, history, config panel).
- [ ] Split percentages are produced by interpolation math, not a static lookup table (verify via §5.2 pseudocode).
- [ ] Result panel never shows a split before the quiz is fully answered and submitted.

---

### 4.6 Melaboss — `/chatbot`

**Purpose:** unchanged functionally (ask an educational question, AI reply with fallback + logging). Brief change: visually align with "famous chatbots like Gemini/Claude" for user familiarity.

**Layout — full-height chat shell** (replaces the current fixed-height `.chat-log` box + separate form-below layout):

```
┌───────────────────────────────────────────────┐
│ sticky translucent header (site nav, unchanged)│
├───────────────────────────────────────────────┤
│  "Ask Melaboss" title + disclaimer (compact,   │
│   collapses to a small persistent banner once  │
│   the first message is sent — Gemini/Claude    │
│   pattern of a one-time disclaimer strip)      │
├───────────────────────────────────────────────┤
│  Suggested-prompt chips (only shown pre-first- │
│  message, Gemini-style pill row)               │
├───────────────────────────────────────────────┤
│                                                 │
│   message column, max-width ~46rem, centered,  │
│   grows to fill available height, scrolls      │
│   internally — assistant messages left-aligned │
│   with a small "sparkles" avatar; user messages│
│   right-aligned, accent/navy bubble             │
│                                                 │
├───────────────────────────────────────────────┤
│  pinned bottom composer: pill-shaped textarea   │
│  that auto-grows (1 → 6 lines), send button     │
│  (icon) inside the pill on the right, like      │
│  Gemini/Claude/ChatGPT composers                │
└───────────────────────────────────────────────┘
```

Key structural change from current build: the chat log is no longer a short `max-height: 32rem` box inside a bordered card sitting above a separate form — it becomes the dominant, nearly-full-viewport-height element, with the composer pinned to the bottom of the viewport (`position: sticky; bottom: 0`) rather than living in-flow after the log. This is the single biggest visual shift that produces "familiar chatbot" recognition.

**Avatar & bubble treatment:**
- Assistant messages: small circular `sparkles`-icon avatar (28px, `--accent-tint` background, `--accent` icon) to the left, bubble background `--surface-2`, no border (current build uses `--paper` background + border — soften to match Gemini/Claude's borderless assistant bubble).
- User messages: right-aligned, `--navy` background, white text, fully rounded pill-corner bubble (`border-radius: 18px 18px 4px 18px` — the small "tail" corner is the familiar chat-bubble cue both Gemini and Claude use).
- Fallback/offline messages keep the existing warm warning tint (`chat-warning`), just restyled to the new corner-radius system.

**Typing indicator (new):** while waiting for `/api/chat`, show a transient assistant bubble containing a 3-dot pulsing indicator (reuses `.skeleton` pulse keyframe already defined in `globals.css`) instead of only the existing `status.textContent = 'Melaboss is thinking...'` text — the status text is retained for screen readers (`aria-live` region, unchanged), the dots are a purely visual addition (`aria-hidden="true"`).

**Composer behavior:** textarea auto-grows with scroll height up to a 6-line cap, then becomes internally scrollable; Enter submits, Shift+Enter inserts a newline (new keybinding, matching Gemini/Claude/ChatGPT convention — current build's plain `<textarea>` with a separate Send button is retained as a fallback that still works by click/tap, Enter-to-send is additive, not a replacement for the explicit Send button for accessibility/discoverability).

**Data flow / API:** unchanged — `POST /api/chat { message }` → `{ reply, fallback }`, still logged server-side to `data/ai_log.txt`. No backend change required for this page; it is a pure frontend/UX restyle.

**Pseudocode — composer keybinding (delta to `page.js`):**
```
message.addEventListener('keydown', (e) => {
  if (e.key === 'Enter' && !e.shiftKey):
    e.preventDefault()
    form.requestSubmit()
})
message.addEventListener('input', autoGrow)   // sets textarea height = min(scrollHeight, 6 lines worth of px)
```

**Pseudocode — typing indicator (delta):**
```
on submit:
  appendTypingBubble()   // transient, id="typing-indicator", 3 pulsing dots, aria-hidden
  try:
    data = await api('/api/chat', ...)
    removeTypingBubble()
    appendMessage('Melaboss', data.reply, data.fallback)
  catch error:
    removeTypingBubble()
    appendMessage('Melaboss', fallback error text, true)
```

**Acceptance checklist:**
- [ ] Chat shell visually reads as a familiar full-height assistant chat (Gemini/Claude pattern), not a bordered card with a form below it.
- [ ] Assistant/user bubbles are visually distinct using avatar + alignment + corner-radius tail convention.
- [ ] Composer auto-grows, pinned to viewport bottom, Enter-to-send + Shift+Enter-newline both work.
- [ ] Typing indicator shown during the request; disclaimer still present (collapsed form) and fallback/offline behavior unchanged.

---

## 5. Shared business-logic specifications

Written once here so no page re-derives them differently.

### 5.1 ROI projection formula (carried over unchanged, documented for completeness)

For each month `m` from 1 to `months`, with a per-month contribution `c(m)` (flat or cyclical-by-month per §4.3):

```
invested(m)     = invested(m-1)     + c(m)
conservative(m) = (conservative(m-1) + c(m)) * (1 + returnLow  / 100 / 12)
average(m)      = (average(m-1)      + c(m)) * (1 + returnMid  / 100 / 12)
best(m)         = (best(m-1)         + c(m)) * (1 + returnHigh / 100 / 12)
```
Where `returnLow`/`returnHigh` come from the selected investment's recorded return band, and `returnMid = (returnLow + returnHigh) / 2`.

### 5.2 Recommend allocation formula (NEW — replaces fixed buckets, brief Recommend #1)

Inputs: `score` = sum of the six quiz answers, each 1–3, so `score ∈ [6, 18]`. Let `t = (score - 6) / 12`, a normalized position in `[0, 1]` from most-conservative to most-aggressive.

Two anchor allocations (tunable constants, documented here so they're easy to adjust without touching code logic):

```
CONSERVATIVE_ANCHOR = { riskFree: 70%, asb: 25%, gold: 5%  }   // t = 0
AGGRESSIVE_ANCHOR   = { riskFree: 10%, asb: 55%, gold: 35% }   // t = 1
```

Linear interpolation per bucket, then normalize to sum exactly 100 (guards against floating-point drift), then convert to RM and round each to the nearest RM5, then adjust the largest bucket by the rounding remainder so the three RM amounts sum exactly to `amount`:

```
function computeAllocation(score, amount):
  t = clamp((score - 6) / 12, 0, 1)
  rawPct = {
    riskFree: lerp(CONSERVATIVE_ANCHOR.riskFree, AGGRESSIVE_ANCHOR.riskFree, t),
    asb:      lerp(CONSERVATIVE_ANCHOR.asb,      AGGRESSIVE_ANCHOR.asb,      t),
    gold:     lerp(CONSERVATIVE_ANCHOR.gold,     AGGRESSIVE_ANCHOR.gold,     t)
  }
  total = rawPct.riskFree + rawPct.asb + rawPct.gold     // should already be ~100, normalize defensively
  pct = { k: round(rawPct[k] / total * 100) for k in rawPct }

  rawAmounts = { k: amount * pct[k] / 100 for k in pct }
  roundedAmounts = { k: roundToNearest5(rawAmounts[k]) for k in rawAmounts }
  remainder = amount - sum(roundedAmounts.values())
  largestKey = key with max roundedAmounts[key]
  roundedAmounts[largestKey] += remainder          // absorb RM5-rounding drift into the biggest bucket

  profileLabel = score <= 10 ? "conservative" : score <= 14 ? "moderate" : "aggressive"  // label only
  return { profile: profileLabel, score, buckets: [
    { name: "Risk-free cash", pct: pct.riskFree, amount: roundedAmounts.riskFree },
    { name: "ASB",            pct: pct.asb,      amount: roundedAmounts.asb },
    { name: "Gold",           pct: pct.gold,     amount: roundedAmounts.gold }
  ]}

function lerp(a, b, t): return a + (b - a) * t
function roundToNearest5(v): return round(v / 5) * 5
```

This produces a smooth gradient of splits across the full 6–18 score range (13 distinct possible scores → 13 distinct, non-identical splits) rather than 3 fixed buckets, while the `profile` label is retained purely for the badge color/text — it is derived *from* the score, not used *to pick* the percentages, so Assumption A3 is satisfied without discarding the UI's existing profile-badge concept.

### 5.3 Compare "better value" direction table (NEW, brief Compare #2)

| Attribute | Extractor | Direction | Rankable? |
|---|---|---|---|
| Started from (RM) | `startFrom` → numeric RM value | **Lower wins** | Yes |
| Expected return | midpoint of the recorded `returns` band, % | **Higher wins** | Yes |
| Risk | midpoint of `riskMin`/`riskMax`, 1–5 | **Lower wins** | Yes |
| Liquidity | free-text description | — | No (always `winnerIndex: null`) |
| Shariah status | categorical | — | No (never "better," just different) |
| Eligibility / who can join | free-text/list | — | No |

`indexOfBest(values, direction)`:
```
function indexOfBest(values, direction):
  best = direction === 'lower' ? min(values) : max(values)
  winners = indices where values[i] === best
  return winners.length === 1 ? winners[0] : null   // tie → no highlight
```