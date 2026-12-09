# Melabor - Malaysia Student Investment Library

A Spring Boot 4 web app for Malaysian students to explore investments, project growth, compare products, get an educational risk-based split, and ask a scoped AI assistant.

The app follows the Apple-inspired redesign in `docs/design.md`: a Java backend, server-rendered HTML and vanilla JS, a shared design-token stylesheet, plain-text data files, arrays instead of Java Collections, inheritance for the investment types, custom exceptions, and a clear AI fallback.

## Quick start

Requirements:

- Java 21 or newer (the project is built and tested with Java 27).
- Internet access for Google Fonts and the optional AI call.
- Windows, macOS or Linux. The commands below use the Maven wrapper.

Run from the project root:

```powershell
.\mvnw.cmd spring-boot:run
```

On macOS/Linux:

```bash
./mvnw spring-boot:run
```

Open <http://localhost:8080>.

Build and run the packaged jar:

```powershell
.\mvnw.cmd -DskipTests package
java -jar target\melabor-0.0.1-SNAPSHOT.jar
```

## Pages

| Page | URL | Feature |
|---|---|---|
| Home | `/` | Apple-style introduction and links to every feature |
| Investment library | `/library` | Browse, search, filter, open details, save |
| ROI projection | `/roi` | Equal-monthly or custom month-by-month projection with an inline SVG chart |
| Compare | `/compare` | Two or three options with server-computed better-value highlights |
| Recommend | `/recommend` | Six-question risk quiz, interpolated RM split, saved history |
| Ask Melaboss | `/chatbot` | Full-height chat with typing indicator and offline fallback |

The same pages are also reachable as static files, for example `/roi/page.html` and `/library/page.html`, but the clean URLs above are the intended entry points.

## Data files

All mutable data lives in `data/` and is reloaded at startup.

| File | Purpose |
|---|---|
| `data/investments.txt` | 13-row pipe-delimited investment library |
| `data/saved.txt` | Saved investment ids, one per line |
| `data/allocation-config.txt` | Legacy allocation reference; the recommend split now uses the interpolation formula |
| `data/suggestion_history.txt` | Saved suggestions, newest last on disk |
| `data/ai_log.txt` | Every AI reply shown to the user |
| `data/config.txt` | Local Google AI Studio key, ignored by git |

The app seeds `investments.txt` and `allocation-config.txt` from `src/main/resources/seed/` if the data files are missing, so a packaged jar starts with usable data. `data/config.txt` is created with a blank key and is git-ignored.

### AI key

Put a Google AI Studio key in `data/config.txt`:

```text
GOOGLE_STUDIO_API_KEY=your-key-here
```

Or set the `GOOGLE_STUDIO_API_KEY` environment variable. Without a key, the chatbot returns a clear fallback message and still logs it to `data/ai_log.txt`; the rest of the app works normally.

## API

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/investments?filter=` | List investments (`all`, `gold`, `shariah`, `low-risk`, group text) |
| GET | `/api/investments/{id}` | One investment |
| GET | `/api/investments/{id}/estimate?amount=` | One-year estimate for fixed/rate products |
| POST/DELETE | `/api/investments/{id}/save` | Save or unsave |
| GET | `/api/saved` | Saved ids |
| GET | `/api/roi?id=&monthly=&months=` | Three projected series plus invested amount (equal monthly) |
| GET | `/api/roi?id=&months=&contributions=` | Same projection with twelve cyclical monthly values |
| GET | `/api/compare?ids=a,b,c` | Comparison rows for two or three ids, with `winnerIndex` per rankable row |
| POST | `/api/suggestions` | `{ "amount": 1000, "answers": [1,2,3,1,2,3] }` |
| GET/DELETE | `/api/suggestions/history` | Read or clear saved suggestions |
| GET | `/api/suggestions/config` | Conservative and aggressive anchors for the formula disclosure panel |
| POST | `/api/chat` | `{ "message": "..." }` |

Errors are returned as JSON, for example `{"error":"Investment not found: nope"}`.

## Architecture

- `com.example.melabor.model` - `Investment` plus `FixedUnitInvestment`, `RateBasedInvestment`, `MarketInvestment`, `RiskAnswer`, `AllocationRule` (legacy reference).
- `com.example.melabor.home` - the root introduction page.
- `com.example.melabor.library` - repository, saved store, feature 1 controller.
- `com.example.melabor.roi` - calculator, projection record, feature 2 controller.
- `com.example.melabor.compare` - comparison service, feature 3 controller.
- `com.example.melabor.recommend` - scoring, interpolation formula, suggestion service, history store, feature 4 controller.
- `com.example.melabor.chatbot` - `AIHelper`, AI log, feature 5 controller.
- `com.example.melabor.exception` - `InvestmentDataException`, `InvestmentNotFoundException`, `AIServiceException`.
- `com.example.melabor.api` - JSON error handler.
- `com.example.melabor.web` - clean URL mappings.

The project intentionally avoids `java.util` collection types in main code. Rows live in growable arrays with a count, and files are read with `BufferedReader`/`Files.newBufferedReader` rather than `readAllLines`.

## Tests

```powershell
.\mvnw.cmd test
```

The suite covers the repository (including a malformed row), the ROI maths including custom month plans, the suggestion interpolation/rounding/history, the AI fallback exception, and live HTTP endpoints (library, estimate, ROI, compare, suggestions, chat fallback, HTML pages, 404).

See `docs/report/test-log.md` for the v1 results and `docs/report/errors-and-fixes.md` for issues found during testing.

## Notes and reports

- `docs/report/implementation-report.md` - what was built in v1.
- `docs/report/test-log.md` - v1 Maven, API, browser and persistence evidence.
- `docs/NEEDED.md` - the few things that would benefit from your input.
- `docs/report/screenshots/` - v1 desktop and mobile screenshots.

The v1 build was completed from `docs/plan.md`; `docs/design.md` v2 then reframed the experience around an Apple-style home page, a relocated library, and the updated ROI, compare, recommend and chat flows.
