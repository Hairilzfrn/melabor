# Plan — Malaysia Student Investment Library (Spring Boot)

> Planner's note on assumptions (flagging per the "ask me if unsure" instruction, rather than blocking):
> 1. **No Java Collections rule.** The original `investment-suggestion-plan.md` used `Map`/`LinkedHashMap` for the allocation math. That's forbidden by Guideline 1, so it's rewritten below with plain arrays + parallel `int[]`/counter variables.
> 2. **"Scanner text menu" (Guideline 2).** The Main Plan section explicitly commits to a fully web-based Spring Boot + HTML architecture instead. This plan follows that decision — there is no console menu. Flag if a console mode is actually still required.
> 3. **History/saved data via `localStorage` only.** Guideline 1 ("File I/O: all data must be saved to text files and reloaded correctly") is stricter than the original sub-plan. Saved investments and suggestion history are now written to text files on the server (`data/saved.txt`, `data/suggestion_history.txt`) in addition to being rendered client-side. `localStorage` is dropped as the system of record.
> 4. **Styling.** All pages use **Tailwind CSS** (via CDN script, no build step, matching the hackathon's "no external libraries for core logic" rule which only restricts Java/JSON parsing, not frontend CSS). The existing hand-built `index.html` gets its custom CSS re-expressed as Tailwind utility classes plus a small `globals.css`.

---

## 1. The Five Features → Pages

| # | Feature | Page folder | Backend package |
|---|---|---|---|
| 1 | Library of Investments (already prototyped in the uploaded HTML) | `/` (`index.html`) | `index` (home) + `library/` |
| 2 | Estimated ROI graph | `roi/` | `roi/` |
| 3 | Comparison between investments | `compare/` | `compare/` |
| 4 | Personalized Investment Recommendation | `recommend/` | `recommend/` |
| 5 | AI Chatbot ("Melaboss") | `chatbot/` | `chatbot/` |

Each feature keeps the **1-to-1 HTML ↔ Java file mapping** from the hackathon's Minimalist Architecture rule: one `page.html`, one `page.js`, one `page.java` (a `@Controller`/`@RestController`) per feature, all styled with Tailwind utility classes and sharing `globals.css`.

---

## 2. Directory Structure

```
investment-app/
├── README.md
├── mvnw / mvnw.cmd
├── pom.xml
├── data/
│   ├── investments.txt          # library dataset (already provided)
│   ├── saved.txt                # ids of saved investments, one per line
│   ├── allocation-config.txt    # risk profile → % split, plain-text table (see §5.3)
│   ├── suggestion_history.txt   # saved personalized suggestions, pipe-delimited
│   ├── ai_log.txt               # every AI reply shown to a user
│   └── config.txt               # API key for AIHelper (git-ignored)
├── src/main/java/com/example/investmentapp/
│   ├── index.java                       # Spring Boot @SpringBootApplication entry point
│   ├── model/
│   │   ├── Investment.java              # abstract parent
│   │   ├── FixedUnitInvestment.java     # extends Investment (ASB/ASM)
│   │   ├── RateBasedInvestment.java     # extends Investment (Tabung Haji, i-Simpan, Moomoo cash)
│   │   ├── MarketInvestment.java        # extends Investment (ETFs, gold)
│   │   ├── RiskAnswer.java              # one questionnaire answer
│   │   └── AllocationRule.java          # one risk-band → % split row
│   ├── exception/
│   │   ├── InvestmentDataException.java # malformed investments.txt row
│   │   ├── InvestmentNotFoundException.java
│   │   └── AIServiceException.java      # mandatory AI fallback exception
│   ├── ai/
│   │   └── AIHelper.java                # the one allowed AI entry point
│   ├── library/
│   │   ├── InvestmentRepository.java    # loads investments.txt into Investment[] + counter
│   │   ├── SavedStore.java              # reads/writes data/saved.txt
│   │   └── page.java                    # @RestController: GET /api/investments, /{id}, /{id}/estimate, /{id}/save
│   ├── roi/
│   │   ├── RoiCalculator.java           # compound-interest + contribution math
│   │   └── page.java                    # @RestController: GET /api/roi?...
│   ├── compare/
│   │   ├── ComparisonService.java       # builds side-by-side stat rows for 2+ ids
│   │   └── page.java                    # @RestController: GET /api/compare?ids=a,b
│   ├── recommend/
│   │   ├── RiskScoringService.java      # 6 answers -> score -> band
│   │   ├── AllocationConfigLoader.java  # loads allocation-config.txt into AllocationRule[]
│   │   ├── SuggestionService.java       # band + amount -> RM breakdown (array-based rounding)
│   │   ├── SuggestionHistoryStore.java  # reads/writes suggestion_history.txt
│   │   └── page.java                    # @RestController: POST /api/suggestions, GET/DELETE /api/suggestions/history
│   └── chatbot/
│       ├── AiLogStore.java              # appends to ai_log.txt
│       └── page.java                    # @RestController: POST /api/chat
└── src/main/resources/
    ├── application.properties
    └── static/
        ├── globals.css               # Google Fonts import + the few things Tailwind can't do (risk-bar colors)
        ├── index.html                # Feature 1 — already built, re-skinned with Tailwind
        ├── roi/
        │   ├── page.html
        │   └── page.js
        ├── compare/
        │   ├── page.html
        │   └── page.js
        ├── recommend/
        │   ├── page.html
        │   └── page.js
        └── chatbot/
            ├── page.html
            └── page.js
```

Every `page.html` loads Tailwind the same way:

```html
<script src="https://cdn.tailwindcss.com"></script>
<script>
  tailwind.config = {
    theme: {
      extend: {
        colors: {
          paper: '#F1F4F2', surface: '#FFFFFF', ink: '#14263B', muted: '#52627A',
          line: '#D2DAD7', navy: '#10243A', teal: '#0E5A57', tint: '#DDEDEA',
          r1: '#1E8E6E', r2: '#6FA83A', r3: '#D9A21B', r4: '#E0742B', r5: '#C2412D',
        },
        fontFamily: {
          display: ['"Bricolage Grotesque"', 'system-ui', 'sans-serif'],
          body: ['"Atkinson Hyperlegible"', 'system-ui', 'sans-serif'],
        },
      },
    },
  };
</script>
<link rel="stylesheet" href="/globals.css">
```
`globals.css` then only needs the `@import` for the two Google Fonts (Tailwind's CDN build can't pull in non-default fonts on its own) — everything else (layout, spacing, colors, the chip/card/risk-meter look from the prototype) becomes Tailwind utility classes directly in each `page.html`, e.g. the risk meter segments become `<span class="h-2 flex-1 rounded-sm bg-r3"></span>` instead of the `.seg.on.l3` custom class.

---

## 3. Class Design (meets the ≥10 class / inheritance / custom exception rules)

**Inheritance hierarchy** (Feature 1, drives the risk-estimate logic differently per type):
- `Investment` (abstract): fields `id, name, group, platform, shariahType, shariahStatus, startFrom, minimumEntry[], returns[], returnLow, returnHigh, riskMin, riskMax, riskSummary, liquidity, whoCanJoin, eligibility[], minAmount, maxAmount`; abstract method `double[] estimateOneYear(double amount)` returning `{low, high}`, and `String returnType()`.
- `FixedUnitInvestment extends Investment` — overrides `estimateOneYear` using sen-per-unit math (ASB/ASM rows).
- `RateBasedInvestment extends Investment` — overrides using simple % p.a. compounding.
- `MarketInvestment extends Investment` — overrides to throw `InvestmentDataException`-free "no estimate" response (return type is `MARKET`, matches `canEstimate=false` in the existing frontend).

**Custom exceptions:**
- `AIServiceException` (mandatory) — thrown by `AIHelper` on missing key / network failure.
- `InvestmentDataException` — malformed row in `investments.txt`.
- `InvestmentNotFoundException` — unknown `id` requested via the API (maps to the 404 the existing frontend already expects).

**The ~12+ classes:** `Investment`, `FixedUnitInvestment`, `RateBasedInvestment`, `MarketInvestment`, `RiskAnswer`, `AllocationRule`, `InvestmentDataException`, `InvestmentNotFoundException`, `AIServiceException`, `AIHelper`, `InvestmentRepository`, `SavedStore`, `RoiCalculator`, `ComparisonService`, `RiskScoringService`, `AllocationConfigLoader`, `SuggestionService`, `SuggestionHistoryStore`, `AiLogStore`, plus the 5 `page.java` controllers and `index.java` — comfortably over 10.

**Arrays, not Collections, everywhere:** e.g.
```java
public class InvestmentRepository {
    private Investment[] investments = new Investment[100];
    private int count = 0;

    public void add(Investment inv) {
        if (count == investments.length) investments = grow(investments);
        investments[count++] = inv;
    }
    public Investment findById(String id) throws InvestmentNotFoundException {
        for (int i = 0; i < count; i++) if (investments[i].getId().equals(id)) return investments[i];
        throw new InvestmentNotFoundException(id);
    }
}
```

---

## 4. Feature Flows

### Feature 1 — Library (already built, now wired to Java)
```
index.html (Tailwind) --fetch--> GET /api/investments?filter=...
                                  GET /api/investments/{id}
                                  GET /api/investments/{id}/estimate?amount=
                                  POST/DELETE /api/investments/{id}/save
library/page.java --> InvestmentRepository (reads data/investments.txt on startup)
                   --> SavedStore (reads/writes data/saved.txt)
```
`InvestmentRepository` parses each `|`-delimited line into the right subclass by the leading `TYPE` column (`FIXED_UNIT` / `RATE_BASED` / `MARKET`), throwing `InvestmentDataException` on a bad row (caught at startup, logged, row skipped rather than crashing).

### Feature 2 — ROI graph
```
User picks an investment + monthly contribution + horizon (months/years)
  --> POST/GET /api/roi  --> RoiCalculator.project(investment, monthlyContribution, months)
  --> returns 3 arrays: bestCase[], average[], conservative[] (one value per month)
  --> roi/page.js renders with an inline chart (no external charting lib needed;
      a simple Canvas/SVG line chart keeps us within "no extra libraries" spirit,
      Chart.js via CDN is also fine if preferred — flag which you want)
```
`RoiCalculator` applies compound interest per month using `returnLow`/`returnHigh` (and the midpoint for "average") plus the recurring contribution, pure array math, no Collections.

### Feature 3 — Comparison (e.g. ASB vs Gold)
```
compare/page.html: pick 2+ investments from a multi-select
  --> GET /api/compare?ids=asb-1,maybank-miga-i
  --> ComparisonService builds a row per attribute (start, risk, returns, liquidity, who can join)
  --> compare/page.js renders a Tailwind grid/table, one column per investment
```

### Feature 4 — Personalized Recommendation
```
recommend/page.html: amount input + 6-question risk quiz (same questions/scoring as
  investment-suggestion-plan.md, reused directly)
  --> POST /api/suggestions { amount, answers[6] }
  --> RiskScoringService: sum -> band (Conservative/Moderate/Aggressive)
  --> AllocationConfigLoader: data/allocation-config.txt -> AllocationRule[]
  --> SuggestionService: % split -> RM amounts, rounded to nearest RM5,
      remainder folded into the largest bucket (array version, no Map):

      double[] raw = new double[n];
      int[] rounded = new int[n];
      for (i) raw[i] = amount * pct[i] / 100.0;
      for (i) rounded[i] = (int) (Math.round(raw[i] / 5.0) * 5);
      int diff = Math.round(amount) - sum(rounded);
      int largestIdx = indexOfMax(rounded);
      rounded[largestIdx] += diff;

  --> SuggestionHistoryStore appends the result to data/suggestion_history.txt
  --> recommend/page.js shows the RM breakdown + a simple chart, and a "History" tab
      that lists past suggestions read via GET /api/suggestions/history
```

### Feature 5 — AI Chatbot "Melaboss"
```
chatbot/page.html: chat box, scoped disclaimer shown once ("not official financial advice")
  --> POST /api/chat { message }
  --> chatbot/page.java builds an investment-scoped prompt, calls AIHelper.ask(prompt)
  --> AIHelper reads API key from data/config.txt, calls Google Studio API via
      HttpURLConnection, parses the JSON reply with indexOf/substring (no libraries)
  --> On missing key / network failure: AIHelper throws AIServiceException
  --> page.java catches it, returns a clear fallback message to the frontend
  --> Every reply actually shown to the user is appended to data/ai_log.txt via AiLogStore
```

---

## 5. Data Files

### 5.1 `data/investments.txt`
Already defined and provided — parsed as-is by `InvestmentRepository` (format documented in its own header comments, unchanged).

### 5.2 `data/saved.txt`
One investment `id` per line. `SavedStore` reads into a `String[]` + counter on each request (small file, simplicity over performance is fine here).

### 5.3 `data/allocation-config.txt` (replaces the JSON config — plain text, array-friendly)
```
# profile|minScore|maxScore|riskFreePct|asbPct|tabungHajiPct|goldPct
CONSERVATIVE|6|9|40|35|20|5
MODERATE|10|14|20|35|25|20
AGGRESSIVE|15|18|10|25|25|40
```
`AllocationConfigLoader` reads this into an `AllocationRule[]`.

### 5.4 `data/suggestion_history.txt`
```
# timestamp|amount|profile|score|riskFreeAmt|asbAmt|tabungHajiAmt|goldAmt
2026-12-07T10:15:00|233|MODERATE|12|45|83|60|45
```

### 5.5 `data/ai_log.txt`
```
# timestamp|userMessage|aiReply
```

### 5.6 `data/config.txt`
```
GOOGLE_STUDIO_API_KEY=your-key-here
```
Git-ignored; README documents how the evaluator should create this file locally.

---

## 6. API Summary

| Method | Endpoint | Feature |
|---|---|---|
| GET | `/api/investments?filter=` | 1 |
| GET | `/api/investments/{id}` | 1 |
| GET | `/api/investments/{id}/estimate?amount=` | 1 |
| POST/DELETE | `/api/investments/{id}/save` | 1 |
| GET | `/api/roi?id=&monthly=&months=` | 2 |
| GET | `/api/compare?ids=a,b,c` | 3 |
| POST | `/api/suggestions` | 4 |
| GET/DELETE | `/api/suggestions/history` | 4 |
| POST | `/api/chat` | 5 |

---

## 7. Build Order for Agents

1. `Investment` hierarchy + `InvestmentRepository` (parses existing `investments.txt`) + `InvestmentDataException`/`InvestmentNotFoundException`.
2. `library/page.java` endpoints + `SavedStore`; re-skin the provided `index.html` into Tailwind, confirm it still talks to the same `/api/investments...` routes (no frontend logic changes needed, just styling).
3. `RoiCalculator` + `roi/` page.
4. `ComparisonService` + `compare/` page.
5. `RiskScoringService`, `AllocationConfigLoader`, `SuggestionService`, `SuggestionHistoryStore` + `recommend/` page (quiz UI).
6. `AIHelper`, `AIServiceException`, `AiLogStore` + `chatbot/` page.
7. Cross-check every page against Guideline 1–4 (arrays only, ≥10 classes, inheritance exercised, custom exceptions thrown/caught, all data reloads correctly on restart).

---

## 8. Open Questions for You

- **Charting library for Feature 2's graph:** plain inline SVG/Canvas (zero dependencies) or Chart.js via CDN (easier visuals, one external script)?
- **Console/Scanner mode:** confirm it's genuinely dropped in favor of the web UI, per the Main Plan section overriding Guideline 2.
- Any preference on whether `recommend/`'s history view is per-browser (cookie/session id) or just one shared list for the demo?
