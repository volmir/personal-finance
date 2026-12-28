# Deferred maintenance / Backlog

This list records future work for owner review. It is not an active orchestrator queue, does not authorize implementation or a release, and must not change the published v1.0.4 APK or tag. Revisit only when the owner decides to prepare another release.

## Intellectual-property and attribution review (2026-12-28)

- [ ] **IP-01 — CFS localization cleanup.** Replace recognizable wording derived from Pavel Komarovsky's [2023 article](https://habr.com/ru/articles/712642/) with independently written language in all six `Strings??.kt` locales. Review both `metricCfsDesc` and the `cfsStage*` strings, audit/export text, and store materials/screenshots as applicable. Preserve numeric thresholds, scoring, and formula. In particular, avoid suggesting that CFS >= 30 alone establishes financial independence, since FIRE is assessed separately. Verify all six locales with localization tests; refresh release screenshots as required by `AGENTS.md` only for an owner-approved future release.
- [ ] **IP-02 — Fidelity attribution and presentation review.** Retain the non-affiliation disclaimer, identify the published age-based savings milestones by title (Fidelity Viewpoints, *How much do I need to retire?*), distinguish the app's linear interpolation, 0.5x at age 25, capital definition and scoring from Fidelity's original guidelines, and review trademark/reference and linking terms before adding external links or changing in-app branding. Do not copy Fidelity graphics, text, calculators, or logos; do not imply endorsement. Preserve existing calculation behavior unless separately approved.

## Demonstration profile terminology

- [ ] **DOC-01 — Clarify initial example data.** The owner confirmed that the initial values are fictional, illustrative financial figures, not US population averages or statistics from the Federal Reserve or BLS. In the next owner-approved release, remove the inaccurate source/average comments from `FinancialData.kt` and review `usAverageData()` and any other labels that imply empirical averages. Preserve all existing default values, behavior, persistence and compatibility; do not change published releases. The README and app description already reflect the corrected provenance.
