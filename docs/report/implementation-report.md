# Implementation report — Melabor

Date: 2026-12-07
Source plan: `docs/plan.md`

## 1. What was delivered

All five planned features are implemented end to end, with a Java backend, Tailwind pages, plain-text persistence and an automated test suite.

| Feature | Delivered |
|---|---|
| 1. Investment library | 13-row seeded library, search, category filter, Shariah filter, saved-only filter, native `<dialog>` details, one-year estimate, save/unsave |
| 2. ROI graph | Monthly compound projection with conservative/average/best series, inline SVG chart, summary cards, accessible data table |
| 3. Comparison | 2–5 investments, 11 attribute rows, sticky-header table on desktop, cards on mobile |
| 4. Recommendation | Six-question risk quiz, score 6–18, config-driven profile, RM5 rounding, persisted history, clear-history confirmation |
| 5. AI chatbot | Scoped Melaboss prompt, Google AI Studio call via `HttpURLConnection`, manual JSON text extraction, mandatory `AIServiceException` fallback, `data/ai_log.txt` |

Supporting pieces:

- 40 main Java source files and 6 test files.
- `README.md` with run, API, data, AI and architecture instructions.
- Reports in `docs/report/`, screenshots in `docs/report/screenshots/`, and open items in `docs/NEEDED.md`.
- A seed directory so the packaged jar starts with data if `data/` is missing.

## 2. Architecture

### Backend packages

- `model`: `Investment` (abstract), `FixedUnitInvestment`, `RateBasedInvestment`, `MarketInvestment`, `RiskAnswer`, `AllocationRule`.
- `library`: `InvestmentRepository`, `SavedStore`, `page`, `EstimateResponse`, `SaveResponse`.
- `roi`: `RoiCalculator`, `RoiProjection`, `page`.
- `compare`: `ComparisonService`, `ComparisonResult`, `ComparisonRow`, `page`.
- `recommend`: `RiskScoringService`, `AllocationConfigLoader`, `SuggestionService`, `SuggestionHistoryStore`, DTO records, `page`.
- `chatbot`: `AIHelper`, `AiLogStore`, `ChatRequest`, `ChatResponse`, `page`.
- `exception`: `InvestmentDataException`, `InvestmentNotFoundException`, `AIServiceException`.
- `api`: `ApiExceptionHandler`, `ErrorResponse`.
- `data`: `DataInitializer`.
- `web`: `PageRoutes`.

### Plan rules honoured

- **No Java Collections in main code.** Rows use growable arrays plus a count; reads use `BufferedReader`. A search for `List`, `Map`, `Set`, `Collection`, `readAllLines` and `.stream(` returns no hits in `src/main/java`.
- **Ten-plus classes.** 40 main source files.
- **Inheritance exercised.** Fixed-unit products use unit-price maths, rate products use annual-rate maths, market products return no fixed estimate.
- **Custom exceptions thrown and caught.** Malformed rows throw `InvestmentDataException` and are skipped with a log; unknown ids throw `InvestmentNotFoundException` and map to 404; the AI path throws `AIServiceException` and the controller catches it for the fallback.
- **Plain-text persistence.** Saved ids, suggestions and AI replies survive a restart. This was verified by a real stop/start cycle.
- **One HTML page and one Java controller file per feature.** The controller files keep the plan's `page.java` name in each feature package. Each controller has an explicit unique Spring bean name because five classes named `page` would otherwise collide.

### Frontend

- Tailwind CDN with the plan's tokens: `paper`, `surface`, `ink`, `muted`, `line`, `navy`, `teal`, `tint`, `r1`–`r5`.
- Shared `globals.css` for tokens, fonts, focus rings, skip link, risk meters, chart line styles, dialogs, chat bubbles and the responsive navigation.
- Shared `globals.js` for fetch helpers, RM formatting, HTML escaping and navigation mode switching.
- Pages use semantic landmarks, one `<h1>`, labelled controls, native validation, native `<dialog>` for modals, `:focus-visible`, 44px touch targets, reduced-motion handling and no horizontal overflow at 390px.
- The library detail estimate accepts any amount; fixed/rate products show a one-year range, market products show the "no promised return" message.

## 3. Decisions on the plan's open questions

1. **Charting library:** inline SVG, no extra dependency. It keeps the "no extra libraries" spirit and still gives a real chart with labels and an accessible data table.
2. **Console/Scanner mode:** dropped, as the plan's main architecture section requires a web UI.
3. **Recommendation history:** one shared list for the demo, stored in `data/suggestion_history.txt`. It is not per-browser or per-user. This is called out in `docs/NEEDED.md`.

## 4. Adaptations to the existing workspace

- The workspace was already a Spring Boot 4.2.0 skeleton with package `com.example.melabor` and entry point `MelaborApplication`. The plan's `com.example.investmentapp/index.java` names do not apply; the existing package and entry point were kept.
- The plan referenced an existing `index.html` prototype and an existing `data/investments.txt`. Neither file was present. A 13-row Malaysia-focused dataset and a full Tailwind library page were built instead; see `docs/NEEDED.md`.
- A shared `globals.js` was added next to the planned `globals.css`, because five pages need the same fetch, formatting and navigation behaviour.
- Clean URLs (`/roi`, `/compare`, `/recommend`, `/chatbot`, `/library`) forward to the feature HTML files. The plan's `page.html` files remain in their feature folders.
- Spring Boot 4 uses the `spring-boot-starter-webmvc` starter name rather than the older `spring-boot-starter-web`.

## 5. Persistence and recovery

- `DataInitializer` creates `data/`, seeds `investments.txt` and `allocation-config.txt` from the classpath when missing, and creates the blank config, saved, history and AI-log files when missing.
- `InvestmentRepository` skips a malformed row and keeps the rest of the library available.
- If the allocation config is malformed, the loader fails fast with `InvestmentDataException`, because a wrong percentage table would produce wrong money splits.
- If an AI key is missing or the service fails, the user sees a clear fallback and the reply is still logged.

## 6. Testing summary

- `.\mvnw.cmd test`: **11 tests, 0 failures, 0 errors, 0 skipped**.
- Live API smoke test: library, filters, detail, estimate, market no-estimate, ROI, compare, suggestion creation, config, history, save, chat fallback, 404, 400 on bad ROI, 400 on a short quiz.
- Playwright browser pass against installed Chrome: 9 interaction/overflow checks plus a mobile menu check, all passing, with **0 console errors**.
- Screenshots for all five pages at 1280px and 390px are in `docs/report/screenshots/`.

Detailed evidence is in `docs/report/test-log.md`.

## 7. Errors found during implementation

All found errors were fixed. The full log is in `docs/report/errors-and-fixes.md`. Summary:

1. Five controllers named `page` would have collided on the default Spring bean name; fixed with explicit names such as `libraryPage`.
2. A suggestion unit test expected RM1,000 values for a RM500 request; the test expectation was wrong and was corrected.
3. The mobile menu button stayed visible on desktop because Tailwind's `inline-flex` utility overrode the CSS rule; fixed with `lg:hidden` and a higher-priority CSS rule.
4. Risk-meter segments rendered gray because the base segment background was declared after the risk colour classes; fixed with `.risk-segment.risk-N` rules.
5. The library estimate form used `min="1"` with `step="10"`, making RM1,000 invalid under native validation; changed to `step="any"` (also relaxed the ROI and recommendation amount steps).
6. The responsive navigation lost its desktop flex layout when JavaScript removed the `popover` attribute; fixed the media-query selector to cover both states.
7. A favicon request produced a 404 console error; added `favicon.svg` and linked it from every page.
8. A smoke-test shell variable used the read-only PowerShell `$HOME` name; renamed to `$homePage`. This was a test-harness issue, not an app issue.

## 8. Known limitations and caveats

- Tailwind and the two Google Fonts load from CDNs, as required by the plan. An offline demo will render unstyled; a vendored stylesheet would be needed for an offline venue.
- The AI model is set to `gemini-2.5-flash` in `AIHelper`. If Google renames or retires that model, update the endpoint string. Without a key the fallback is the supported path.
- History and saved ids are global to the server, not per student.
- Market products intentionally have `canEstimate=false` for the one-year estimate; ROI projections still use their recorded return range.
- The seeded dataset is an educational sample with approximate ranges, not live product terms. Product terms should be checked with the provider.
- Money is calculated in `double` at the service boundary and rounded at the display/rounding edge. For a production accounting system, use integer cents or `BigDecimal`; the plan's rounding rule works here because every bucket is rounded to RM5.

## 9. Where to look next

- Run `.\mvnw.cmd spring-boot:run` and open <http://localhost:8080>.
- Add a Google AI Studio key to `data/config.txt` to switch the chatbot from fallback to live replies.
- Review `docs/NEEDED.md` for the items that would benefit from your confirmation or input.
