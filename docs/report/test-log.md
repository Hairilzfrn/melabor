# Test log — Melabor

Date: 2026-12-07
Environment: Windows, PowerShell 5.1, Java 27, Spring Boot 4.2.0, Maven wrapper 3.10.2, Chromium via installed Google Chrome.

## 1. Java test suite

Command:

```powershell
.\mvnw.cmd test
```

Final result:

```text
Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| Test class | Tests | Result |
|---|---:|---|
| `ApiIntegrationTest` | 5 | PASS |
| `AIHelperTest` | 1 | PASS |
| `InvestmentRepositoryTest` | 1 | PASS |
| `MelaborApplicationTests` | 1 | PASS |
| `SuggestionServiceTest` | 2 | PASS |
| `RoiCalculatorTest` | 1 | PASS |

The repository test deliberately appends a malformed 4-column row; the loader logs and skips it while the other rows still load.

## 2. Frontend syntax

`node --check` passed for all six JavaScript files:

- `globals.js`
- `library/page.js`
- `roi/page.js`
- `compare/page.js`
- `recommend/page.js`
- `chatbot/page.js`

## 3. Live API smoke test (packaged jar)

Run against `http://localhost:8080` after `.\mvnw.cmd -DskipTests package` and `java -jar target\melabor-0.0.1-SNAPSHOT.jar`.

| Check | Result |
|---|---|
| `GET /` | 200, title contains "Investment library" |
| `GET /globals.css` | 200, 7,926 bytes |
| `GET /library/page.js` | 200, 15,077 bytes |
| `GET /api/investments?filter=all` | 200, 13 items |
| `GET /api/investments?filter=gold` | 200, 2 items |
| `GET /api/investments/asb` | 200, `Amanah Saham Bumiputera (ASB)`, type `FIXED_UNIT`, risk 1–1 |
| `GET /api/investments/asb/estimate?amount=1000` | 200, canEstimate true, low 1050.0, high 1060.0 |
| `GET /api/investments/bitcoin/estimate?amount=1000` | 200, canEstimate false, "no promised return" message |
| `GET /api/roi?id=asb&monthly=200&months=36` | 200, 37 points, invested 7200.0, average 7808.67, best 7867.22 |
| `GET /api/compare?ids=asb,maybank-miga-i` | 200, two names, 11 rows |
| `POST /api/suggestions` conservative | 200, profile `CONSERVATIVE`, score 6, four buckets, total RM1,000 |
| `GET /api/suggestions/config` | 200, three rules |
| `GET /api/suggestions/history` | 200, one record, newest `CONSERVATIVE` |
| `POST /api/investments/asb/save` | 200, `saved=true`, saved ids `asb` |
| `POST /api/chat` without key | 200, `fallback=true`, 246-character reply |
| `GET /api/investments/not-a-real-id` | 404 as expected |
| `GET /api/roi?id=asb&monthly=-1&months=12` | 400 as expected |
| `POST /api/suggestions` with three answers | 400 as expected |

## 4. Persistence across a real restart

Before restart:

```text
data/saved.txt              -> asb
data/suggestion_history.txt -> 2026-12-07T13:31:31|1000.00|CONSERVATIVE|6|400|350|200|50
data/ai_log.txt             -> one logged fallback reply
```

After stopping the jar and starting it again:

```text
GET /api/saved                    -> ["asb"]
GET /api/suggestions/history      -> 1 record, profile CONSERVATIVE, bucket total RM1,000
```

Cleanup through the API then produced:

```text
saved count: 0
history count: 0
suggestion_history.txt: header only
```

The AI log was reset to its header after the test run so the delivered repository starts clean.

## 5. Browser interaction and layout test

Tool: Playwright Core driving installed Google Chrome. Screenshots were also captured with Playwright.

| Check | Result |
|---|---|
| Library loads 13 cards | PASS |
| Search narrows to the ASB card | PASS |
| Detail dialog opens, estimate shows "After one year", save toggles | PASS |
| ROI page projects and draws four SVG lines | PASS |
| Compare page renders the default ASB vs MIGA-i pair with 11 rows | PASS |
| Recommendation: six 3-point answers, amount 1000, returns Aggressive, score 18, four buckets, history record | PASS |
| Chatbot sends a question and shows the logged offline fallback | PASS |
| No horizontal overflow at 390px on all five pages | PASS |
| No horizontal overflow at 1280px on all five pages | PASS |
| Mobile menu opens, navigates to Compare, and hides its trigger on desktop | PASS |
| Browser console errors | 0 |

Tailwind prints its expected development warning about the CDN build. It is a warning, not an error, and it is the approach required by the plan.

## 6. Screenshots

All in `docs/report/screenshots/`:

| Page | Desktop | Mobile 390px |
|---|---|---|
| Library | `library-desktop.png` | `library-mobile.png` |
| ROI | `roi-desktop.png` | `roi-mobile.png` |
| Compare | `compare-desktop.png` | `compare-mobile.png` |
| Recommend | `recommend-desktop.png` | `recommend-mobile.png` |
| Chatbot | `chatbot-desktop.png` | `chatbot-mobile.png` |

## 7. Final repository state

- `data/saved.txt` is empty.
- `data/suggestion_history.txt` contains only its header.
- `data/ai_log.txt` contains only its header.
- `data/config.txt` contains a blank `GOOGLE_STUDIO_API_KEY`.
- `.gitignore` excludes `data/config.txt` and build output.
- No unresolved test failures or runtime errors.
