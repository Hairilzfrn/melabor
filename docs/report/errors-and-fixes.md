# Errors and fixes — Melabor

Date: 2026-12-07

No unresolved application errors remain. Every issue below was reproduced, fixed, and covered by the final Maven or browser test run.

## 1. Spring bean name collision (would have stopped startup)

Five controllers are intentionally named `page` to keep the plan's one-file-per-feature mapping. Spring's default bean name for each is `page`, so the context could not register all five.

Fix: each controller now has an explicit unique bean name:

- `libraryPage`
- `roiPage`
- `comparePage`
- `recommendPage`
- `chatbotPage`

The class and file names remain `page.java` as required.

## 2. Suggestion test expected the wrong RM amounts

The aggressive test requested RM500 but expected the RM1,000 split (100 / 250 / 250 / 400). The real split for RM500 is 50 / 125 / 125 / 200.

Fix: corrected the test expectation. The service behaviour was already correct; this was a test-authoring error.

## 3. Menu button visible on desktop

The mobile menu button stayed visible at 1280px. Tailwind's `inline-flex` utility and the component's `.menu-button { display: none; }` rule had equal specificity, and the generated Tailwind stylesheet came later, so `inline-flex` won.

Fix: added `lg:hidden` to the button and changed the shared rule to `display: none !important` inside the desktop media query. Verified with a 1280px Playwright run and the mobile-menu check.

## 4. Risk meter segments all gray

`.risk-1`–`.risk-5` were declared before `.risk-segment`, and `.risk-segment` set `background: var(--line)` later at the same specificity. The gray rule won for every segment.

Fix: added `.risk-segment.risk-1`–`.risk-segment.risk-5` rules with higher specificity. The screenshots now show the active segments in the correct risk colour.

## 5. Detail estimate could not submit for RM1,000

The estimate input used `min="1"` with `step="10"`. Native constraint validation accepts 1, 11, 21, …, so the default 10 and the tested 1000 were both invalid. The browser blocked the submit handler, and the result stayed empty.

Fix: changed the estimate amount to `step="any"`. Also relaxed the ROI monthly amount and recommendation amount from fixed steps to `step="any"`, so a student can type any realistic RM value. Verified by the Playwright detail-dialog test.

## 6. Responsive navigation lost its desktop layout

JavaScript removes the `popover` attribute at wide widths. The desktop media query only targeted `.site-menu[popover]`, so after removal the navigation no longer matched the flex layout rule.

Fix: the media query now targets both `.site-menu` and `.site-menu[popover]`. The mobile-menu test confirms opening, navigation, and the hidden trigger on desktop.

## 7. Favicon 404 in the browser console

The pages did not declare an icon, so Chrome requested `/favicon.ico` and logged a 404.

Fix: added `src/main/resources/static/favicon.svg` and a `<link rel="icon" ...>` in every page. Final Playwright run reported zero console errors.

## 8. PowerShell smoke-test variable conflict (test harness only)

The first smoke-test script used `$home` for the home-page response. `$HOME` is a read-only PowerShell automatic variable, so the script failed before any HTTP call.

Fix: renamed it to `$homePage`. This did not affect the application.

## 9. No Java Collections check

A static scan for `java.util.List`, `Map`, `Set`, `Collection`, `ArrayList`, `HashMap`, `readAllLines` and `.stream(` found no hits in `src/main/java`. No fix was needed, but the check is recorded because it is an explicit plan rule.

## Final verification

- `.\mvnw.cmd test`: 11 run, 0 failures, 0 errors.
- Playwright: 10 interaction/layout checks, 0 console errors.
- Real restart persisted saved ids and suggestion history, then cleanup returned both files to an empty state.
