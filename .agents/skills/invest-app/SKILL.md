---
name: invest-app
description: Use for any UI, component, page, styling, animation, or code work in this investment app (funds, portfolio, transactions); enforces the myASNB-style design system, Apple interaction rules, and simple pragmatic code.
---

# Invest App

## 1. Design system

- Follow `skills/apple-design/SKILL.md` for layout, spacing, typography, motion, and interaction. Ignore its "Initial Response" greeting. Where it conflicts with this file, this file wins.
- Style reference: myASNB (institutional, trustworthy, calm). Hex values are adjustable defaults; change them only in the tokens file.

| Token | Hex | Use |
|---|---|---|
| `--navy` | #0B2A5B | Primary, headings, nav, primary button |
| `--blue` | #1F5FBF | Links, focus ring, secondary actions |
| `--surface` | #FFFFFF | Cards, sheets, inputs |
| `--bg` | #F4F6FA | Page background |
| `--border` | #DDE3EC | 1px borders, dividers |
| `--text` | #14213D | Primary text |
| `--muted` | #5B6B82 | Secondary text, labels |
| `--gain` | #0E9F6E | Positive returns |
| `--loss` | #D1213D | Negative returns, errors |

**Rules**
- Gain = `--gain`, loss = `--loss`. Always pair with a `+`/`-` sign or arrow, never color alone.
- Cards: flat white, 1px `--border`, one radius (8px), no shadow (max one subtle shadow on floating sheets/menus).
- Banned: gradients, glassmorphism/blur, emoji as icons, decorative illustrations, mixed radii, one-off colors, hardcoded hex/px outside tokens.
- One spacing scale (4/8/12/16/24/32), one type scale, one icon set at one stroke width.
- Reuse shared components (Button, Card, Table, Badge, Input, Sheet). Never restyle per page. Need a variant? Add it to the component.
- Numbers: `font-variant-numeric: tabular-nums`, right-aligned in tables, formatted only via `formatCurrency` (e.g. `RM 1,234.56`) and `formatPercent`.
- Mobile-first. Breakpoints 640/768/1024/1280. Tables collapse to stacked cards below 768. Touch targets >= 44px. No horizontal scroll at 320px.
- Contrast >= 4.5:1 for text. Visible focus ring on every interactive element.

**Apple interaction rules (distilled; apply, don't restate)**
- Respond on pointer-down: `:active` feedback at <= 100ms. Never block input during a transition.
- Gesture-driven UI (sheets, drawers, swipe): track 1:1 with Pointer Events + `setPointerCapture`; keep the grab offset; animate from the live on-screen value, never the target.
- Use springs for touchable motion, not CSS keyframes. Default critically damped (`bounce: 0`, 0.3-0.4s). No bounce on money screens, forms, or confirmations.
- Enter and exit along the same path. Origin popovers/menus from their trigger.
- Soft edges: rubber-band at scroll/drag bounds. Animate only `transform` and `opacity`.
- Replace the apple-design translucent materials with solid `--surface` + 1px `--border`; use a dimming scrim for modals.
- `prefers-reduced-motion`: swap slides/springs for 200ms opacity fades.
- Type: system font, tighter tracking and leading on large headings (`-0.02em`, 1.1), body at `0` and 1.5. Spacing in `rem`.
- Destructive or irreversible actions (redeem, withdraw, cancel plan): confirmation with amount shown. Everything else: allow undo, no confirm dialogs.
- Every screen answers: where am I, where can I go, how do I leave. Label nav by content ("Funds", "Portfolio"), not "Home".
- Validate inline, not on submit. Show loading, empty, and error states for every data view.

## 2. Coding style

- Prefer the simplest native solution (built-in methods, plain functions, CSS over JS) before any library or abstraction.
- No classes, factories, wrappers, or custom hooks unless the logic is reused in 3+ places.
- Names: short verb+noun, max 2 words, camelCase: `getFunds`, `calcReturn`, `formatCurrency`. Never `getAllActiveFundsFromApiAndFormat`.
- One function = one complete job. Do not split into helpers unless a helper is reused. A reader traces the logic top to bottom in one place.
- Small files, early returns, no nested ternaries, no dead code. Comments only for the "why".
- Money: integer cents or a decimal lib, never float math on currency. Format only at the display edge.
- Code must be readable by a second-year CS student.

```js
// GOOD: one function, traceable top to bottom
function calcReturn(cost, value) {
  if (cost <= 0) return 0;
  return ((value - cost) / cost) * 100;
}

// BAD: three helpers for one formula
const getGain = (c, v) => v - c;
const getRatio = (g, c) => g / c;
const toPercent = (r) => r * 100;
const calcReturn = (c, v) => toPercent(getRatio(getGain(c, v), c));
```

## Pre-commit checklist

- [ ] Only token colors used; no hardcoded hex/px outside tokens?
- [ ] No gradients, blur, emoji icons, or per-page component restyling?
- [ ] Gains/losses show sign or arrow in addition to color?
- [ ] All figures use `tabular-nums`, right-aligned, via `formatCurrency`?
- [ ] Works at 320px with no horizontal scroll; touch targets >= 44px?
- [ ] Interactive elements have pointer-down feedback, focus ring, and reduced-motion fallback?
- [ ] Loading, empty, and error states exist?
- [ ] Function names are short verb+noun; no helper used only once?