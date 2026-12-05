# Changelog

## Unreleased

- Use Core `2.2.0-MOTHER-MENTOR-ALPHA-86-MOH-SNAPSHOT` to bring the Child
  EID HEI save/reopen and dated standalone confirmation History fixes into
  Afya Jamii Beta.13. The batch also includes the child breastfeeding
  captions for existing Mama Kadi records.
  [UCSW-437](https://multica.ai/ucs-workspace/issues/UCSW-437) ·
  [UCSW-434](https://multica.ai/ucs-workspace/issues/UCSW-434) ·
  [CHW #1290](
  https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1290)

- Use Core `2.2.0-MOTHER-MENTOR-ALPHA-82-MOH-SNAPSHOT`, which exports
  Mother Mentor `1.0.1-SNAPSHOT`. Keep the requested NACP version name
  `1.0.0-Mother-Mentor.Beta.13` and version code 76.

- Show the standalone Negative result and both dates in a closed Child EID
  profile's Visit History. Build Afya Jamii Beta.16 (code 76), using Core's
  `2.2.0-MOTHER-MENTOR-ALPHA-81-UCSW-429-BETA16-MOH-SNAPSHOT`.
  [CHW #1281](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1281)

- Show the saved sample date, result date, outcome and ART answer in
  standalone Child EID History. Build Afya Jamii Beta.15 (code 75) with the
  same Core and Mother Mentor dependencies as Beta.14.
  [UCSW-429](https://multica.ai/ucs-workspace/issues/UCSW-429) · [CHW #1280](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1280) · [CHW #1281](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1281)

- Clear both direct Child EID HEI drafts when the maternal CTC answer changes.
  [UCSW-424](https://multica.ai/ucs-workspace/issues/UCSW-424) · [CHW #1277](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1277)
- Build NACP `1.0.0-Mother-Mentor.Beta.14` (code 74) with Core
  `2.2.0-MOTHER-MENTOR-ALPHA-80-UCSW-429-BETA14-MOH-SNAPSHOT`.
  [UCSW-429](https://multica.ai/ucs-workspace/issues/UCSW-429)
- Open Child EID Visit History after recording a standalone ART result and
  show the sample and result-recording dates.
  [UCSW-429](https://multica.ai/ucs-workspace/issues/UCSW-429) · [CHW #1280](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1280) · [CHW #1281](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1281)
- Let direct Mtoto EID enrollment choose either HEI format, with paste
  validation and optional entry.
  [CHW #1277](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1277)
- Record and confirm the date of death from the Mama Kinara profile menu, show
  it in Visit History and on closed records, and support same-day corrections.
  [CHW #1278](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1278)
- Explain three-calendar-month strike closures and allow same-day correction.
  [CHW #1279](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1279)
- Show each child's recorded ART answer in results and visit history.
  [CHW #1280](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1280)
- Keep pending child results actionable and remove receipt-date entry and
  late-result warnings.
  [CHW #1281](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1281)
- Remove data-check notes from the monthly Mother Mentor report and show
  sign-off only in the downloaded PDF.
  [CHW #1282](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1282)
- Restrict Mama Kinara report access to the monthly Mama Kinara report.
  [CHW #1283](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1283)
- Advance NACP to `1.0.0-Mother-Mentor.Beta.13` (code 73) so closure replay
  recognizes new visits. Use Core
  `2.2.0-MOTHER-MENTOR-ALPHA-79-UCSW-423-UAT-MOH-SNAPSHOT`.
  [UCSW-423](https://multica.ai/ucs-workspace/issues/UCSW-423)

## Mother Mentor published dependencies — 2026-12-04

- Use Core `2.2.0-MOTHER-MENTOR-ALPHA-78-MOH-SNAPSHOT` (code 214), which
  exports Mother Mentor `1.0.0-SNAPSHOT` (code 78).
- Keep the NACP app at `1.0.0-Mother-Mentor.Beta.12` (code 72).

## Mother Mentor Todo batch

- Show the saved moved area in Visit History and on closed Mama IIT, Mtoto EID
  and Mwenzi records, with the existing facility values retained.
  [CHW #1273](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1273)
- Use Core `2.2.0-MOTHER-MENTOR-ALPHA-74-UCSW-414-TODO-BATCH-MOH-SNAPSHOT` for
  the transitive Mother Mentor batch update and corrected same-day Mama IIT
  closure replay.
  [UCSW-414](https://multica.ai/ucs-workspace/issues/UCSW-414)

## Mama Kinara client enrollment menus

- For the Mama Kinara role, show only eligible PMTCT, Mama IIT and direct Mtoto
  EID enrollment actions on client profiles. Keep the registration, location and
  deceased profile actions, and apply the 19-month limit to direct Mtoto EID in
  these menus.
  [CHW #1272](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1272)
- Apply the same role restriction when Wateja wote opens an existing HPS
  client's profile.
  [CHW #1272](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1272)
- Apply Mama Kinara enrollment eligibility and the three profile actions on
  module profile menus, including after menu refresh.
  [CHW #1275](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1275)

## All Clients for Mama Kinara providers

- Use the same effective Partner state for All Clients tags and profile
  navigation. A synced closed Partner can open the generic client profile.
  [CHW #1276](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1276)
- Use Core `2.2.0-MOTHER-MENTOR-ALPHA-76-UCSW-414-TODO-BATCH-MOH-SNAPSHOT` for
  the transitive Mother Mentor enrollment lookup.
  [CHW #1276](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1276)
- Show the applicable Mother Mentor tag and open its profile for Mama Kinara
  providers. Open the standard independent or household profile when the client
  has no applicable Mother Mentor enrollment.
  [CHW #1276](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1276)

## PMTCT enrollment wording

- Show “PMTCT Services Enrolment” in English and “Usajili wa huduma za PMTCT” in
  Kiswahili on member menus and the enrollment wizard. Use a single PMTCT action
  in the household member menu.
  [CHW #1271](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1271)

## Mother Mentor enrollment guard

- Hide enrollment actions while the corresponding Mama Kinara or Mama IIT
  episode is open. Decline stale form submissions and keep earlier closed visits
  available in History after re-enrollment.
  [CHW #1270](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1270)
- Apply Record Visit availability to the active Mama Kinara episode, even when
  the previous episode has a visit recorded on the same day.
  [CHW #1270](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1270)

## Mama Kadi feeding history

- Use Core `2.2.0-MOTHER-MENTOR-ALPHA-75-UCSW-414-TODO-BATCH-MOH-SNAPSHOT` for
  the updated Kiswahili child-feeding label in the form and Visit History.
  [CHW #1269](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1269)
- Verify that visit history shows each child's saved feeding answers in English
  and Kiswahili.
  [CHW #1269](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1269)

## Mother Mentor Batch 2 publication preparation

- Read Mapbox download credentials from local Gradle properties. Remove the tracked assignment from this release lineage. [UCSW-201](https://multica.ai/ucs-workspace/issues/UCSW-201)

## Mother Mentor Beta 12 · Batch 2

- Build the #1241–#1252 release candidate with the Child EID visit recreation and Closed partner register repairs. Keep Core Alpha 69 and app version code 72. [UCSW-201](https://multica.ai/ucs-workspace/issues/UCSW-201)

## Mother Mentor Closed partner register — 2026-11-26

- Use finalized partner visit evidence for the Closed register when the enrollment
  summary lags, and show the saved closure date with the localized status.
  [CHW #1244](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1244)

## Mother Mentor Child EID visit draft — 2026-11-25

- Preserve saved tracing and HEI section answers when Android recreates an open Child EID visit. Apply the returning section to the restored visit before the CHW saves it. [CHW #1248](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1248)

## Mother Mentor Alpha 69 integration candidate — 2026-11-25

- Use the same breastfeeding questions and answers on both Mtoto EID enrolment routes. Use Core `2.2.0-MOTHER-MENTOR-ALPHA-69-UCSW-149-HEI-BREASTFEEDING-MOH-SNAPSHOT`. [CHW #1252](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1252)

## Mother Mentor partner visit history — 2026-11-25

- Label Mwenzi visit sections and dated cards as partner visits in English
  and Kiswahili. [CHW #1251](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1251)

## Mother Mentor outcome dates in visit history — 2026-11-25

- Show the saved delivery, preterm delivery or loss date below the corresponding
  pregnancy outcome. [CHW #1250](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1250)

## Mother Mentor specify fields — 2026-11-25

- Limit text entered or pasted into Mother Mentor specify fields to 100 characters,
  with a live counter and Save validation. [CHW #1249](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1249)

## Mother Mentor Alpha 68 integration candidate — 2026-11-25

- Open documented pending confirmation samples on the confirmation result form
  using Core `2.2.0-MOTHER-MENTOR-ALPHA-68-UCSW-147-CONFIRMATION-RESULT-MOH-SNAPSHOT`. [CHW #1248](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1248)

## Mother Mentor Alpha 67 integration candidate — 2026-11-25

- Localize child-sex captions in HEI registration, child lists and visit
  History, including older saved answers. Use Core `2.2.0-MOTHER-MENTOR-ALPHA-67-UCSW-148-CHILD-SEX-CAPTIONS-MOH-SNAPSHOT`. [CHW #1247](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1247)

## Mother Mentor Alpha 66 integration candidate — 2026-11-25

- Use the same localized post-weaning test name in Mother Mentor forms, lists
  and History. Apply the after-nine-month eligibility rule in Core
  `2.2.0-MOTHER-MENTOR-ALPHA-66-UCSW-146-POST-WEANING-CUTOFF-MOH-SNAPSHOT`. [CHW #1246](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1246)

## Mother Mentor Alpha 65 integration candidate — 2026-11-25

- Leave the Mtoto EID due-test display blank until the weaning date is available
  when breastfeeding has stopped. Use Core `2.2.0-MOTHER-MENTOR-ALPHA-65-UCSW-140-MTOTO-EID-DUE-TEST-MOH-SNAPSHOT`. [CHW #1245](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1245)

## Mother Mentor Alpha 64 integration candidate — 2026-11-25

- Record not-found outcomes on open post-acceptance Mwenzi visits with reason-specific closure using
  Core `2.2.0-MOTHER-MENTOR-ALPHA-64-UCSW-139-MWENZI-EXIT-ALIGNMENT-MOH-SNAPSHOT`. [CHW #1242](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1242)
- Show the child's sex in the app language during HEI registration while preserving
  the stored sex value. [CHW #1243](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1243)
- Format the HEI birth date and closed Mwenzi date as DD-MM-YYYY, show the
  localized breastfeeding status in Mama Kadi history, and use the localized
  Kaya title with a location-only profile subtitle. [CHW #1244](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1244)

## Mother Mentor Alpha 62 integration candidate — 2026-11-25

- Open the selected Mtoto EID visit in History to correct its weaning date
  while preserving visit order. Use Core `2.2.0-MOTHER-MENTOR-ALPHA-62-UCSW-142-WEANING-DATE-RECONCILED-MOH-SNAPSHOT`. [CHW #1241](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1241)

## Mother Mentor Alpha 61 integration candidate — 2026-11-25

- Record a finalized Mwenzi tracing death on the linked adult household
  member and retain the partner's completed visits in Closed History. Use Core
  `2.2.0-MOTHER-MENTOR-ALPHA-61-UCSW-151-MWENZI-DEATH-MOH-SNAPSHOT`.
  [CHW #1238][m8]

## Mother Mentor Alpha 57 integration candidate — 2026-11-24

Core snapshot
2.2.0-MOTHER-MENTOR-ALPHA-57-UCSW-131-THIRD-EVENT-SAVE-CONFIRMATION-MOH-SNAPSHOT

- Exclude removed household members from the Members list when their death date
  is recorded. Keep the child's closed Mtoto EID record and visit history
  available. [CHW #1238][m8]
- Confirm before saving a third consecutive event that closes a Kaya, Mtoto EID,
  Mwenzi, or Mama IIT record. [CHW #1240][m0]
- Verify direct saves for successful Mtoto EID exits and reason-only
  confirmation for third-strike exits. [CHW #1240][m0]
- Require the separate Mama IIT death confirmation before saving a staged death
  when the closure preview is still active. [CHW #1239][m9] · [CHW #1240][m0]

## Mother Mentor Alpha 56 integration candidate — 2026-11-24

- Show count-free Mother Mentor follow-up statuses and use Core
  `2.2.0-MOTHER-MENTOR-ALPHA-56-UCSW-130-HIDE-DEVELOPER-NOTES-MOH-SNAPSHOT` for
  the form cleanup. [CHW #1239][m9]

## Mother Mentor Alpha 55 integration candidate — 2026-11-24

- Apply the profile death action to the correct household member after a Mother
  Mentor death visit. Hide the deceased row's due dot and service entry while
  preserving visit history. Use Core
  `2.2.0-MOTHER-MENTOR-ALPHA-55-UCSW-129-HOUSEHOLD-DEATH-STATUS-MOH-SNAPSHOT` .
  [CHW #1238][m8]

## Mother Mentor Alpha 54 integration candidate — 2026-11-24

- Apply the inclusive 19-month child age limit when saving a new Not pregnant
  Mama Kinara enrollment or linking a child in Mtoto EID. Use CHW Core
  `2.2.0-MOTHER-MENTOR-ALPHA-54-UCSW-127-19-MONTH-CUTOFF-MOH-SNAPSHOT` .
  [CHW #1236][m6]
- Offer Mama Kinara and Mama IIT enrollment from client profiles to female
  clients aged 10 or older, with no upper age limit. [CHW #1237][m7]

[m0]: https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1240
[m6]: https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1236
[m7]: https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1237
[m8]: https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1238
[m9]: https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1239

## Mother Mentor Alpha 53 integration candidate — 2026-11-22

- Resolve the authenticated repository when Mother Mentor opens a service visit. Use CHW Core `2.2.0-MOTHER-MENTOR-ALPHA-53-UCSW-92-ENTRY-INTEGRATION-MOH-SNAPSHOT` to retain the first-visit delivery assessment for both feeding choices in NACP Beta.10 (UCSW-91 and UCSW-92).

## Mother Mentor Alpha 51 local candidate — 2026-11-22

- Use CHW Core `2.2.0-MOTHER-MENTOR-ALPHA-51-UCSW-92-LOCAL-MOH-SNAPSHOT` for the first-visit delivery count after breastfeeding enrollment in NACP Beta.10 (UCSW-92).

## Mother Mentor Alpha 50 — 2026-11-22

- Use CHW Core `2.2.0-MOTHER-MENTOR-ALPHA-50-MOH-SNAPSHOT` to bring the first-visit delivery count and child sections to the Mother Mentor app (UCSW-92).

## Mother Mentor Alpha 49 — 2026-11-22

- Show results and receipt dates from Mama Kadi follow-up in visit history. CHW Core `2.2.0-MOTHER-MENTOR-ALPHA-49-MOH-SNAPSHOT` supplies Mother Mentor `0.1.49-SNAPSHOT` and the questions about awaited HEI results. [CHW #1209](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1209)
- Use the revised monthly report row order, numbering, and lettered subrows in the app and exported PDF. [CHW #1211](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1211)
- Add indicators 2, 6, and 7. Indicator 7 selects mothers with a finalized visit in the reporting month and counts each recorded live birth through month-end using the actual delivery date. [CHW #1212](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1212)
- Update the counts for indicators 1, 8–15, and 19. Indicator 15 shows the full JUMLA and marks sex subtotals unavailable when the breakdown is incomplete. [CHW #1213](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1213)
