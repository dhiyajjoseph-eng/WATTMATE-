# WattMate AI
Both references inspected. Git origin verified on main. Reference PDFs stay local.
Testing baseline uses JUnit 4, Compose UI and Espresso, without mocking or screenshot infrastructure. Calculation tests run on the JVM.

## Phase 1 - Build offline Room ledger and emerald Compose navigation
Run the finish script to verify tests and APK before publication.
Phase 1 tested and pushed 9aca63a.

## Phase 2 - Add local accounts recovery and multi-property onboarding
Run the finish script to verify tests and APK before publication.
Previous phase tested and pushed 853ef5a

## Phase 3 - Show actual usage cost pace and explain energy health
Run the finish script to verify tests and APK before publication.
Previous phase tested and pushed 2b53696

## Phase 4 - Read image and PDF bills locally with editable meter review
Run the finish script to verify tests and APK before publication.
Previous phase tested and pushed 5b6a921

## Phase 5 - Rank appliances and compare periodic usage by day and location
Run the finish script to verify tests and APK before publication.
Previous phase tested and pushed 5c1729a

## Phase 6 - Explain usage spikes recurring periods and bill changes
Run the finish script to verify tests and APK before publication.
Previous phase tested and pushed 924ca64

## Phase 7 - Forecast units and charges with trend ranges and saved comparisons
Run the finish script to verify tests and APK before publication.
Previous phase tested and pushed e033f99

## Phase 8 - Plan monthly budgets and compare equipment schedules
Run the finish script to verify tests and APK before publication.
Previous phase tested and pushed 7e66bf8

## Phase 9 - Answer offline usage questions and personalize saving plans
Run the finish script to verify tests and APK before publication.
Previous phase tested and pushed 826c9ae

## Phase 10 - Record alerts export monthly PDF reports and show carbon and achievements
Run the finish script to verify tests and APK before publication.

## Verification after Phase 10
All ten phase commits were built and pushed to main. The final Android implementation is 1aaafd0. The unit report shows 11 passing tests including one starter test. Both Gradle tasks passed. The college setup script was exercised on the development checkout, not on a separate college computer.

The Figma board was inspected and 86 individual 3x crops rendered locally under build/figma. The UI combines related frames into shared workflows. Pixel parity is unverified. No device was attached and only about 560 MB of available memory remained, so emulator launch, actual bill recognition, export and navigation still require device testing.

| Module | Done | Partial and why |
|---|---|---|
| 1. Accounts | Residential/commercial registration, tailored setup, profile details, multi-property switching, salted local sign-in and recovery | Device-local accounts only. No cross-device account sync was requested. |
| 2. Dashboard | Personalization, direction summary, thresholds, countdown and accrued estimate, health score, prior-month comparison, insight cards | Calendar-month cycles only. |
| 3. Data | Image/PDF OCR path, meter differences, duplicate period warning, chronological history, manual corrections before save, multiple meters | Extraction uses English label patterns. Billing periods need manual date confirmation. |
| 4. Appliances | Energy and cost, ranking, standby, schedule tips, equipment mapping | Replacement assumes 20% lower operating watts instead of a model database. |
| 5. Monitoring | Recurring time bands, peak day, period comparison, calendar, spikes, location comparison and monthly target | Requires recorded daily data. |
| 6. Analytics | Baseline anomaly flag, habit analysis, bill increase check, trigger explanation, possible waste, high usage warning | Historical self-benchmark only. No verified peer profiles supplied. |
| 7. Forecast | Statistical bill and future unit projections, ranges, budget warning, seasonal weighting, property-specific tariffs, saved prediction vs actual | Flat energy rate plus fixed fee. Seasonal signal uses prior-year month when available. |
| 8. Planning | What-if schedules, budget planner, balance forecast, schedule comparison, savings, business operating hours, goal guidance | Simulates one device at a time. |
| 9. Assistant | Offline Q&A, personalized advice, common natural language queries, saving plan, schedule tips, savings impact, business guidance | Rule matching covers known topics only. |
| 10. Reports | In-app alerts, editable thresholds, monthly summary, sourced carbon estimate, target recognition, month comparison, PDF export path, read history | Alerts run while a property is open. No background notifications. Achievements are calculated for selected months. |

Carbon reference: [NITI Aayog Power, Annex E](https://www.niti.gov.in/sites/default/files/2026-02/Scenarios-Towards-Viksit-Bharat-and-Net-Zero-Sectoral-Insights-Power.pdf#page=118).
