# Things that would help from you

Nothing here blocks running or testing the app. Working defaults are already in place. These are the items where your confirmation or a real asset would improve accuracy or fidelity.

## 1. Original prototype and dataset (optional, would improve fidelity)

`docs/plan.md` says the project already had a hand-built `index.html` and a `data/investments.txt` with 13+ rows. Neither file existed anywhere in the workspace, so I built both:

- A Tailwind investment library page at `/`.
- A 13-row Malaysia-focused dataset in `data/investments.txt` (ASB, ASM, Tabung Haji, i-Simpan, Moomoo Cash Plus, Versa Cash, Maybank FD, MIGA-i, Public Gold, Kenanga Growth, Principal DALI, VOO, Bitcoin).

If you still have the original files, drop them in `data/investments.txt` and replace `src/main/resources/static/index.html` (plus `library/page.js` if the prototype's interaction differs). The parser expects the 20-column format documented at the top of `investments.txt`.

## 2. Google AI Studio key (needed only for live chatbot answers)

The chatbot works without a key: it returns a clear offline fallback and logs it. To get live answers, put a key in `data/config.txt`:

```text
GOOGLE_STUDIO_API_KEY=your-key-here
```

Alternatively set the `GOOGLE_STUDIO_API_KEY` environment variable. `data/config.txt` is git-ignored.

## 3. Confirm shared history is acceptable

The recommendation history is one shared list stored in `data/suggestion_history.txt`, as suggested by the plan's "shared list for the demo" option. If you want per-browser or per-student history, say so and I will add a session/cookie id column.

## 4. Confirm the console/Scanner menu is dropped

The application is fully web-based, per the plan's main architecture section. There is no console menu. If the assessment still expects a Scanner text menu, tell me and I will add it as a separate entry point without disturbing the web UI.

## 5. Offline demo consideration

Tailwind CSS and the two Google Fonts load from CDNs, which is what the plan specifies. If the presentation machine will be offline, tell me before the demo. I can vendor a built Tailwind stylesheet and local font files so the pages still look right without internet. The Java app itself runs offline.

## 6. Optional product-term review

The seeded return ranges, fees, eligibility and liquidity notes are educational approximations. If you want the dataset to match current official product pages exactly, send the source figures and I will update `data/investments.txt`.
