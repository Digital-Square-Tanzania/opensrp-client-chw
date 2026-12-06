package org.smartregister.chw.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.smartregister.chw.anc.domain.Visit;
import org.smartregister.chw.anc.domain.VisitDetail;
import org.smartregister.chw.mothermentor.repository.MotherMentorChildEidResultEvent;
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.mothermentor.util.DBConstants;
import org.smartregister.chw.mothermentor.util.MotherMentorDeliveryChildren;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.util.MotherMentorHistoryMapper.Row;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorHistoryMapperTest {
    @Test
    @Config(qualifiers = "sw")
    public void childArtHistoryKeepsSiblingAnswersSeparateAndIncludesStandaloneResults() {
        String key = DBConstants.KEY.CHILD_ART_STARTED;
        Visit mother = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        String first = MotherMentorDeliveryChildren.observationKey(1, key);
        String second = MotherMentorDeliveryChildren.observationKey(2, key);
        answer(mother, first, "no", "No");
        answer(mother, second, "[\"yes\"]", "Yes");
        List<Row> rows = mapper().map(mother);
        assertEquals(Collections.singletonList("Hapana"), row(rows, first).getValues());
        assertEquals(Collections.singletonList("Ndiyo"), row(rows, second).getValues());
        assertTrue(row(rows, second).getLabel().contains("Mtoto wa 2"));
        assertFalse(keys(rows).contains(key));

        for (String type : Arrays.asList(MotherMentorFollowUpType.CHILD_EID.getEventType(),
                MotherMentorChildEidResultEvent.EVENT_TYPE)) {
            Visit child = visit(type);
            answer(child, key, "no", "No");
            Row art = row(mapper().map(child), key);
            assertEquals("Mtoto ameanzishiwa matibabu (ART)?", art.getLabel());
            assertEquals(Collections.singletonList("Hapana"), art.getValues());
        }

        Visit standalone = visit(MotherMentorChildEidResultEvent.EVENT_TYPE);
        answer(standalone, DBConstants.KEY.MTOTO_PENDING_TEST_DATE, "2026-12-04", "");
        answer(standalone, DBConstants.KEY.MOTHERMENTOR_VISIT_DATE, "2026-12-05", "");
        answer(standalone, DBConstants.KEY.MTOTO_RESULT_RECEIVED_DATE, "2026-12-05", "");
        List<Row> timeline = mapper().map(standalone);
        assertEquals(Collections.singletonList("04-12-2026"),
                row(timeline, DBConstants.KEY.MTOTO_PENDING_TEST_DATE).getValues());
        assertEquals(Collections.singletonList("05-12-2026"),
                row(timeline, DBConstants.KEY.MOTHERMENTOR_VISIT_DATE).getValues());
        assertFalse(keys(timeline).contains(DBConstants.KEY.MTOTO_RESULT_RECEIVED_DATE));
    }

    @Test
    @Config(qualifiers = "en")
    public void englishHistoryReadsTheSavedPostWeaningStageInBothWorkflows() {
        assertPostWeaningHistory("3 months after stopping breastfeeding");
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliHistoryReadsTheSavedPostWeaningStageInBothWorkflows() {
        assertPostWeaningHistory("Miezi 3 baada ya kuacha kunyonya");
    }

    private void assertPostWeaningHistory(String label) {
        Visit mother = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(mother, DBConstants.KEY.ATTENDANCE_TYPE, "repeat", "");
        String sample = MotherMentorDeliveryChildren.observationKey(2, DBConstants.KEY.MAMA_HEI_TEST_TYPE);
        String displayed = MotherMentorDeliveryChildren.observationKey(2, DBConstants.KEY.MAMA_HEI_TEST_TYPE_CHOICE);
        answer(mother, sample, "three_months_after_weaning", "Miezi 15");
        assertEquals(Collections.singletonList(label), row(mapper().map(mother), displayed).getValues());
        assertEquals("three_months_after_weaning", mother.getVisitDetails().get(sample).get(0).getDetails());

        for (String schema : new String[] {"2", "3"}) {
            Visit child = visit(MotherMentorFollowUpType.CHILD_EID.getEventType());
            answer(child, DBConstants.KEY.CHILD_EID_FOLLOW_UP_SCHEMA, schema, "");
            for (String code : new String[] {"three_months_after_weaning", "miezi15"}) {
                answer(child, DBConstants.KEY.CHILD_EID_TEST_TYPE, code, "Miezi 15");
                assertEquals(Collections.singletonList(label),
                        row(mapper().map(child), DBConstants.KEY.CHILD_EID_TEST_TYPE).getValues());
                assertEquals(code, child.getVisitDetails().get(DBConstants.KEY.CHILD_EID_TEST_TYPE).get(0).getDetails());
            }
        }
    }

    @Test
    @Config(qualifiers = "en")
    public void recordedBreastfeedingPregnancyStatusShowsEnglishLabel() {
        assertBreastfeedingPregnancyStatus("Pregnancy status", "Breastfeeding");
    }

    @Test
    @Config(qualifiers = "sw")
    public void recordedBreastfeedingPregnancyStatusShowsSwahiliLabel() {
        assertBreastfeedingPregnancyStatus("Hali ya ujauzito", "Ananyonyesha");
    }

    private void assertBreastfeedingPregnancyStatus(String label, String expected) {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, DBConstants.KEY.ATTENDANCE_TYPE, "repeat", "");
        String key = DBConstants.KEY.VISIT_PREGNANCY_STATUS;
        answer(visit, key, "[\"breast_feeding\"]", "");
        VisitDetail recorded = visit.getVisitDetails().get(key).get(0);

        Row pregnancyStatus = row(mapper().map(visit), key);

        assertEquals(label, pregnancyStatus.getLabel());
        assertEquals(Collections.singletonList(expected), pregnancyStatus.getValues());
        assertEquals("[\"breast_feeding\"]", recorded.getDetails());
        assertEquals("", recorded.getHumanReadable());
    }

    @Test
    @Config(qualifiers = "en")
    public void newMotherEntryHistoryUsesItsReasonAndHidesInternalContext() {
        List<Row> rows = newMotherEntryHistory();
        assertEquals("Visit type", row(rows, DBConstants.KEY.ATTENDANCE_TYPE).getLabel());
        assertEquals("Reason", row(rows, DBConstants.KEY.MAMA_NOT_FOUND_REASON).getLabel());
        assertEquals(Collections.singletonList("Transferred to another facility"),
                row(rows, DBConstants.KEY.MAMA_NOT_FOUND_REASON).getValues());
    }

    @Test
    @Config(qualifiers = "en")
    public void partnerClosureReasonAndDateRemainReadableWithoutExposingCounters() {
        assertClosureHistory("Closure reason", "Moved from area");
    }

    @Test
    @Config(qualifiers = "sw")
    public void newMotherEntryHistoryTranslatesReasonAndPreservesFacilityText() {
        List<Row> rows = newMotherEntryHistory();
        assertEquals("Aina ya Hudhurio", row(rows, DBConstants.KEY.ATTENDANCE_TYPE).getLabel());
        assertEquals("Sababu", row(rows, DBConstants.KEY.MAMA_NOT_FOUND_REASON).getLabel());
        assertEquals(Collections.singletonList("Amehamia kituo kingine"),
                row(rows, DBConstants.KEY.MAMA_NOT_FOUND_REASON).getValues());
    }

    @Test
    @Config(qualifiers = "sw")
    public void siblingResultsUseDistinctLocalizedRowsInOneVisit() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, DBConstants.KEY.ATTENDANCE_TYPE, "repeat", "");
        String first = MotherMentorDeliveryChildren.observationKey(1, DBConstants.KEY.MAMA_HEI_TEST_RESULT);
        String second = MotherMentorDeliveryChildren.observationKey(2, DBConstants.KEY.MAMA_HEI_TEST_RESULT);
        answer(visit, first, "negative", "");
        answer(visit, second, "positive", "");

        List<Row> rows = mapper().map(visit);
        assertTrue(row(rows, first).getLabel().startsWith("Mtoto wa 1 · "));
        assertEquals(Collections.singletonList("Hasi"), row(rows, first).getValues());
        assertTrue(row(rows, second).getLabel().startsWith("Mtoto wa 2 · "));
        assertEquals(Collections.singletonList("Chanya"), row(rows, second).getValues());
    }

    private List<Row> newMotherEntryHistory() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, DBConstants.KEY.MAMA_ENROLLMENT_ID, "private-enrollment-uuid", "");
        answer(visit, DBConstants.KEY.MAMA_ENROLLMENT_PREGNANCY_STATUS, "pregnant", "");
        answer(visit, DBConstants.KEY.ATTENDANCE_TYPE, "repeat", "");
        answer(visit, DBConstants.KEY.FOLLOW_UP_STATUS, "not_found", "");
        answer(visit, DBConstants.KEY.MAMA_NOT_FOUND_REASON, "moved_facility", "");
        answer(visit, DBConstants.KEY.MAMA_KITUO_KIPYA, "Hospital A", "");
        answer(visit, DBConstants.KEY.MAMA_KITUO_ANACHOHAMIA, "internal auxiliary", "");
        List<Row> rows = mapper().map(visit);
        assertEquals(Arrays.asList(DBConstants.KEY.ATTENDANCE_TYPE, DBConstants.KEY.FOLLOW_UP_STATUS,
                DBConstants.KEY.MAMA_NOT_FOUND_REASON, DBConstants.KEY.MAMA_KITUO_KIPYA), keys(rows));
        assertEquals(Collections.singletonList("Hospital A"), row(rows, DBConstants.KEY.MAMA_KITUO_KIPYA).getValues());
        return rows;
    }

    @Test
    @Config(qualifiers = "sw")
    public void partnerClosureHistoryUsesSwahiliLabelsAndReason() {
        assertClosureHistory("Sababu ya kufungwa", "Amehama eneo");
    }

    private void assertClosureHistory(String expectedLabel, String expectedReason) {
        Visit visit = visit(MotherMentorFollowUpType.PARTNER.getEventType());
        answer(visit, DBConstants.KEY.MWENZI_STATUS, "moved", "");
        answer(visit, DBConstants.KEY.MWENZI_SABABU_YA_KUFUNGWA, "[\"moved\"]", "");
        answer(visit, DBConstants.KEY.MWENZI_TAREHE_YA_KUFUNGWA, "2026-11-04", "");
        answer(visit, DBConstants.KEY.MWENZI_COUNTER_HAJAPATIKANA, "1", "");
        List<Row> rows = mapper().map(visit);
        assertEquals(Arrays.asList(DBConstants.KEY.MWENZI_SABABU_YA_KUFUNGWA,
                DBConstants.KEY.MWENZI_TAREHE_YA_KUFUNGWA), keys(rows));
        assertEquals(expectedLabel, rows.get(0).getLabel());
        assertEquals(Collections.singletonList(expectedReason), rows.get(0).getValues());
        assertEquals(Collections.singletonList("04-11-2026"), rows.get(1).getValues());
    }

    @Test
    @Config(qualifiers = "en")
    public void householdClosureHistoryShowsOnlyLocalizedReasonAndDate() {
        assertHouseholdClosureHistory("Reason for closure", "Moved from area", "Closure date");
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliHouseholdClosureHistoryShowsOnlyLocalizedReasonAndDate() {
        assertHouseholdClosureHistory("Sababu ya kufungwa", "Imehama eneo", "Tarehe ya kufungwa");
    }

    private void assertHouseholdClosureHistory(String reasonLabel, String reason, String dateLabel) {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, "household_enrollment_id", "enrollment-1", "");
        answer(visit, "kaya_status", "moved", "");
        answer(visit, "kaya_sababu_ya_kufungwa", "moved", "");
        answer(visit, "kaya_tarehe_ya_kufungwa", "2026-11-01", "");
        answer(visit, "kaya_counter_nyumba_imefungwa", "0", "");
        answer(visit, "kaya_counter_nyingine", "0", "");
        answer(visit, "kaya_counter_haijapatikana", "1", "");
        answer(visit, "comments", "Original comment", "");
        List<Row> rows = mapper().map(visit);
        assertEquals(Arrays.asList("kaya_sababu_ya_kufungwa", "kaya_tarehe_ya_kufungwa", "comments"), keys(rows));
        assertEquals(reasonLabel, row(rows, "kaya_sababu_ya_kufungwa").getLabel());
        assertEquals(Collections.singletonList(reason), row(rows, "kaya_sababu_ya_kufungwa").getValues());
        assertEquals(dateLabel, row(rows, "kaya_tarehe_ya_kufungwa").getLabel());
        assertEquals(Collections.singletonList("01-11-2026"), row(rows, "kaya_tarehe_ya_kufungwa").getValues());
    }

    @Test
    @Config(qualifiers = "en")
    public void serviceQuestionsFollowActionAndFormOrderIncludingNewAttendanceFields() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, "comments", "Review next month, with partner", "");
        answer(visit, "next_appointment_date", "23-11-2026", "");
        answer(visit, "referral_other", "Other referral, full text", "");
        answer(visit, "type_of_referral_given", "[legal_support, nutrition]", "");
        answer(visit, "referral_given", "yes", "Ndiyo");
        answer(visit, "education_other", "Other topic, full text", "");
        answer(visit, "topics_being_provided", "[nutrition, medication_adherence]", "");
        answer(visit, "way_education_provided", "personal", "Binafsi");
        answer(visit, "education_provided", "yes", "Ndiyo");
        answer(visit, "has_been_linked_to_psychosocial_support_group", "yes", "Ndiyo");
        answer(visit, "new_pmtct_art_initiation", "yes", "Ndiyo");
        answer(visit, "attendance_type", "new", "Mpya");

        List<Row> rows = mapper().map(visit);

        assertEquals(
                Arrays.asList(
                        "attendance_type", "new_pmtct_art_initiation",
                        "has_been_linked_to_psychosocial_support_group", "education_provided",
                        "way_education_provided", "topics_being_provided", "education_other",
                        "referral_given", "type_of_referral_given", "referral_other",
                        "next_appointment_date", "comments"),
                keys(rows));
        assertEquals("Visit type", row(rows, "attendance_type").getLabel());
        assertEquals(Collections.singletonList("Individual"), row(rows, "way_education_provided").getValues());
        assertEquals(Arrays.asList("Nutrition", "Medication adherence"), row(rows, "topics_being_provided").getValues());
        assertEquals(Collections.singletonList("Other topic, full text"), row(rows, "education_other").getValues());
        assertEquals(Collections.singletonList("23-11-2026"), row(rows, "next_appointment_date").getValues());
        assertEquals(Collections.singletonList("Review next month, with partner"), row(rows, "comments").getValues());
        assertFalse(row(rows, "comments").isMultiValue());
    }

    @Test
    @Config(qualifiers = "sw")
    public void rawOptionCodesTranslateToSwahiliWithoutTranslatingFreeText() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, "attendance_type", "repeat", "New");
        answer(visit, "attendance_type", "repeat", "Marudio");
        answer(visit, "follow_up_status", "found", "Found");
        answer(visit, "way_education_provided", "personal", "Individual");
        answer(visit, "topics_being_provided", "[\"family_planning\",\"tb\"]", "");
        answer(visit, "comments", "yes, keep the original comment", "");

        List<Row> rows = mapper().map(visit);

        assertEquals("Aina ya Hudhurio", row(rows, "attendance_type").getLabel());
        assertEquals(Collections.singletonList("Marudio"), row(rows, "attendance_type").getValues());
        assertEquals(Collections.singletonList("Amepatikana"), row(rows, "follow_up_status").getValues());
        assertEquals(Collections.singletonList("Binafsi"), row(rows, "way_education_provided").getValues());
        assertEquals(Arrays.asList("Uzazi wa mpango", "Kifua kikuu"), row(rows, "topics_being_provided").getValues());
        assertEquals(Collections.singletonList("yes, keep the original comment"), row(rows, "comments").getValues());
    }

    @Test
    @Config(qualifiers = "en")
    public void legacyLocalizedDisplayAnswersResolveThroughTheFieldsOwnOptions() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, "attendance_type", "", "Mpya");
        answer(visit, "education_provided", "", "Ndiyo");
        answer(visit, "way_education_provided", "", "Kikundi");
        answer(visit, "topics_being_provided", "", "Uzazi wa mpango, Lishe");

        List<Row> rows = mapper().map(visit);

        assertEquals(Collections.singletonList("New"), row(rows, "attendance_type").getValues());
        assertEquals(Collections.singletonList("Yes"), row(rows, "education_provided").getValues());
        assertEquals(Collections.singletonList("Group"), row(rows, "way_education_provided").getValues());
        assertEquals(Arrays.asList("Family planning", "Nutrition"), row(rows, "topics_being_provided").getValues());
    }

    @Test
    @Config(qualifiers = "sw")
    public void historicPersonalLabelUsesTheCurrentFieldsSwahiliOption() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, "way_education_provided", "", "Personal");

        assertEquals(Collections.singletonList("Binafsi"), row(mapper().map(visit), "way_education_provided").getValues());
    }

    @Test
    @Config(qualifiers = "en")
    public void historicSwahiliLostStatusCanBeReadInEnglish() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, "follow_up_status", "", "Amepotea");

        assertEquals(
                "lost to follow-up",
                row(mapper().map(visit), "follow_up_status").getValues().get(0).toLowerCase(Locale.ROOT));
    }

    @Test
    @Config(qualifiers = "en")
    public void householdHistoryUsesItsFormOrderAndCoalescesStepPrefixedAliases() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, "step1:comments", "Old comment", "");
        answer(visit, "comments", "Current comment, kept intact", "");
        answer(visit, "step1:purpose_of_visit", "new_registration", "");
        answer(visit, "purpose_of_visit", "routine_follow_up", "");
        answer(visit, "household_members_found", "3", "");
        answer(visit, "counselled_male", "1", "");
        answer(visit, "step1:participants", "[mother, partner]", "");
        answer(visit, "topics_taught", "[nutrition]", "");
        answer(visit, "household_referral_given", "no", "");

        List<Row> rows = mapper().map(visit);

        assertEquals(
                Arrays.asList(
                        "purpose_of_visit", "household_members_found", "counselled_male",
                        "participants", "topics_taught", "household_referral_given", "comments"),
                keys(rows));
        assertEquals(Collections.singletonList("Follow up household progress"), row(rows, "purpose_of_visit").getValues());
        assertEquals(Arrays.asList("Mother", "Partner"), row(rows, "participants").getValues());
        assertEquals(Collections.singletonList("3"), row(rows, "household_members_found").getValues());
        assertEquals(Collections.singletonList("Current comment, kept intact"), row(rows, "comments").getValues());
    }

    @Test
    public void checkboxesAcceptBracketedGroupsButScalarCommentsKeepCommas() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, "topics_being_provided", "[nutrition],[],[family_planning]", "");
        answer(visit, "comments", "Nutrition, family planning; no extra visit", "");

        List<Row> rows = mapper().map(visit);

        assertEquals(Arrays.asList("Nutrition", "Family planning"), row(rows, "topics_being_provided").getValues());
        assertTrue(row(rows, "topics_being_provided").isMultiValue());
        assertEquals(Collections.singletonList("Nutrition, family planning; no extra visit"), row(rows, "comments").getValues());
    }

    @Test
    public void literalJsonLookingCommentsAreNotDecodedAsAnswerArrays() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        String comment = "[\"Follow up, travel\"]";
        answer(visit, "comments", comment, "");

        assertEquals(Collections.singletonList(comment), row(mapper().map(visit), "comments").getValues());
    }

    @Test
    public void partialHouseholdDraftWithOnlyZeroFoundMembersStillUsesHouseholdWorkflow() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, "step2:household_members_found", "0", "");

        assertTrue(MotherMentorHistoryMapper.isHouseholdVisit(visit));
        assertEquals(Collections.singletonList("household_members_found"), keys(mapper().map(visit)));
        assertEquals(Collections.singletonList("0"), row(mapper().map(visit), "household_members_found").getValues());
    }

    @Test
    public void removedOptionKeepsItsSavedLabelIncludingCommas() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, "topics_being_provided", "[\"retired_option\"]", "[\"Archived topic, full phrase\"]");

        assertEquals(
                Collections.singletonList("Archived topic, full phrase"),
                row(mapper().map(visit), "topics_being_provided").getValues());
    }

    @Test
    public void partnerHistoryKeepsRecordedLegacyReasonBetweenStatusAndArrival() {
        Visit visit = visit(MotherMentorFollowUpType.PARTNER.getEventType());
        answer(visit, "comments", "Reached, will attend", "");
        answer(visit, "partner_arrived_at_facility", "yes", "");
        answer(visit, "partner_non_attendance_reason", "transport_cost", "");
        answer(visit, "follow_up_status", "found", "");

        assertEquals(
                Arrays.asList("follow_up_status", "partner_non_attendance_reason", "partner_arrived_at_facility", "comments"),
                keys(mapper().map(visit)));
    }

    @Test
    @Config(qualifiers = "sw")
    public void childEidHistoryFollowsStatusTestArrivalAndCommentOrder() {
        Visit visit = visit(MotherMentorFollowUpType.CHILD_EID.getEventType());
        answer(visit, "comments", "At the facility", "");
        answer(visit, "child_eid_arrived_at_facility", "yes", "");
        answer(visit, "child_eid_test_type", "nine_months", "9 months");
        answer(visit, "follow_up_status", "found", "Found");

        List<Row> rows = mapper().map(visit);

        assertEquals(Arrays.asList("follow_up_status", "child_eid_test_type", "child_eid_arrived_at_facility", "comments"), keys(rows));
        assertEquals(Collections.singletonList("Miezi 9"), row(rows, "child_eid_test_type").getValues());
        assertEquals(Collections.singletonList("Ndiyo"), row(rows, "child_eid_arrived_at_facility").getValues());
    }

    @Test
    public void iitHistoryFollowsStatusReasonReturnAndComments() {
        Visit visit = visit(MotherMentorFollowUpType.MOTHER_IIT.getEventType());
        answer(visit, "comments", "Review next month", "");
        answer(visit, "returned_to_facility", "yes", "");
        answer(visit, "service_interruption_reason", "forgot", "");
        answer(visit, "follow_up_status", "found", "");

        assertEquals(
                Arrays.asList("follow_up_status", "service_interruption_reason", "returned_to_facility", "comments"),
                keys(mapper().map(visit)));
    }

    @Test
    @Config(qualifiers = "en")
    public void oldGenericServiceEventsUseTheirRecordedFollowUpWorkflow() {
        Visit partner = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(partner, "follow_up_status", "found", "");
        answer(partner, "partner_arrived_at_facility", "yes", "");
        Visit child = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(child, "follow_up_status", "found", "");
        answer(child, "child_eid_test_type", "nine_months", "");
        Visit mother = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(mother, "follow_up_status", "found", "");
        answer(mother, "returned_to_facility", "yes", "");

        assertEquals(Collections.singletonList("Yes"), row(mapper().map(partner), "partner_arrived_at_facility").getValues());
        assertEquals(Collections.singletonList("9 months"), row(mapper().map(child), "child_eid_test_type").getValues());
        assertEquals(Collections.singletonList("Yes"), row(mapper().map(mother), "returned_to_facility").getValues());

        // Household evidence takes priority even when a legacy generic encounter has extra data.
        answer(partner, "household_members_found", "0", "");
        assertTrue(MotherMentorHistoryMapper.isHouseholdVisit(partner));
        assertEquals("household_members_found", mapper().map(partner).get(0).getKey());
    }

    @Test
    public void namedChildFollowUpKeepsItsWorkflowWhenOldPartnerAnswersRemain() {
        Visit visit = visit(MotherMentorFollowUpType.CHILD_EID.getEventType());
        answer(visit, "follow_up_status", "found", "");
        answer(visit, "child_eid_test_type", "nine_months", "");
        answer(visit, "partner_arrived_at_facility", "yes", "");
        answer(visit, "comments", "Attend for the child's test", "");

        List<Row> rows = mapper().map(visit);

        assertEquals("child_eid_test_type", rows.get(1).getKey());
        assertEquals(Collections.singletonList("9 months"), row(rows, "child_eid_test_type").getValues());
    }

    @Test
    public void hiddenFlagsAndInternalFieldsStayHiddenWhileLabelledHistoricalAnswersRemain() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, "mothermentor_reporting_version", "2", "");
        answer(visit, "primary_mothermentor_client", "true", "");
        answer(visit, "art_initiated_before_visit", "true", "");
        answer(visit, "entity_id", "internal-id", "");
        answer(visit, "unknown_internal_flag", "private", "");
        answer(visit, "visit_number", "123", "");
        answer(visit, "service_interruption_reason_other", "Old reason, original text", "");
        answer(visit, "comments", "Yes", "");

        List<Row> rows = mapper().map(visit);

        assertEquals(Arrays.asList("service_interruption_reason_other", "comments"), keys(rows));
        assertEquals(Collections.singletonList("Old reason, original text"), row(rows, "service_interruption_reason_other").getValues());
        assertEquals(Collections.singletonList("Yes"), row(rows, "comments").getValues());
    }

    @Test
    @Config(qualifiers = "en")
    public void statusOnlyHouseholdHistoryKeepsEnglishQuestionOrderAndHidesSchema() {
        checkHouseholdStatusHistory(false);
    }

    @Test
    @Config(qualifiers = "sw")
    public void statusOnlyHouseholdHistoryKeepsSwahiliQuestionOrderAndHidesSchema() {
        checkHouseholdStatusHistory(true);
    }

    private void checkHouseholdStatusHistory(boolean swahili) {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, DBConstants.KEY.HOUSEHOLD_FOLLOW_UP_SCHEMA, "2", "");
        answer(visit, "step1:" + DBConstants.KEY.HOUSEHOLD_VISIT_TYPE, "repeat", "");
        answer(visit, DBConstants.KEY.HOUSEHOLD_FOLLOW_UP_STATUS, "not_found", "");
        answer(visit, DBConstants.KEY.HOUSEHOLD_NOT_FOUND_REASON, "other", "");
        answer(visit, DBConstants.KEY.HOUSEHOLD_NOT_FOUND_REASON_OTHER, "Work, travel", "");
        answer(visit, DBConstants.KEY.COMMENTS, "Return next week", "");
        assertTrue(MotherMentorHistoryMapper.isHouseholdVisit(visit));
        List<Row> rows = mapper().map(visit);
        assertEquals(Arrays.asList(DBConstants.KEY.HOUSEHOLD_VISIT_TYPE,
                DBConstants.KEY.HOUSEHOLD_FOLLOW_UP_STATUS, DBConstants.KEY.HOUSEHOLD_NOT_FOUND_REASON,
                DBConstants.KEY.HOUSEHOLD_NOT_FOUND_REASON_OTHER, DBConstants.KEY.COMMENTS), keys(rows));
        assertEquals(Collections.singletonList(swahili ? "Tembeleo la Marudio" : "Follow-up Visit"),
                row(rows, DBConstants.KEY.HOUSEHOLD_VISIT_TYPE).getValues());
        assertEquals(Collections.singletonList(swahili ? "Haijapatikana" : "Not found"),
                row(rows, DBConstants.KEY.HOUSEHOLD_FOLLOW_UP_STATUS).getValues());
        assertEquals(swahili ? "Hali ya Ziara ya Kaya" : "Household Visit Status",
                row(rows, DBConstants.KEY.HOUSEHOLD_FOLLOW_UP_STATUS).getLabel());
        assertEquals(Collections.singletonList("Work, travel"),
                row(rows, DBConstants.KEY.HOUSEHOLD_NOT_FOUND_REASON_OTHER).getValues());
    }

    @Test
    @Config(qualifiers = "en")
    public void newHouseholdRoleHistoryShowsCountsWithoutInternalFormatOrLegacySexFields() {
        assertRoleHistory("Number — Child", "Number — Other", "Partner");
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliRoleHistoryUsesMwenziAndRoleCountLabels() {
        assertRoleHistory("Idadi — Mtoto", "Idadi — Mwingine", "Mwenzi");
    }

    private void assertRoleHistory(String childLabel, String otherLabel, String partnerLabel) {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, "household_counselling_schema", "2", "");
        answer(visit, "participants", "[mother, partner, child, other]", "");
        answer(visit, "counselled_child_count", "2", "");
        answer(visit, "counselled_other_count", "1", "");
        answer(visit, "other", "Neighbour, original identification", "");
        answer(visit, "counselled_total", "5", "");
        List<Row> rows = mapper().map(visit);
        assertTrue(MotherMentorHistoryMapper.isHouseholdVisit(visit));
        assertFalse(MotherMentorHistoryMapper.isLegacyHouseholdVisit(visit));
        assertEquals(childLabel, row(rows, "counselled_child_count").getLabel());
        assertEquals(otherLabel, row(rows, "counselled_other_count").getLabel());
        assertEquals(Collections.singletonList("2"), row(rows, "counselled_child_count").getValues());
        assertEquals(Collections.singletonList("5"), row(rows, "counselled_total").getValues());
        assertTrue(row(rows, "participants").getValues().contains(partnerLabel));
        assertFalse(keys(rows).contains("household_counselling_schema"));
        assertFalse(keys(rows).contains("counselled_male"));
        assertFalse(keys(rows).contains("counselled_female"));
    }

    @Test
    @Config(qualifiers = "en")
    public void legacyHouseholdHistoryKeepsOriginalCountsWithLegacyLabels() {
        assertLegacyHistory("legacy format", "Partner");
    }

    @Test
    @Config(qualifiers = "sw")
    public void legacySwahiliHistoryDisplaysCurrentMwenziWithoutRewritingSavedMwenza() {
        assertLegacyHistory("muundo wa zamani", "Mwenzi");
    }

    private void assertLegacyHistory(String legacyLabel, String partnerLabel) {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, "household_members_found", "9", "");
        answer(visit, "counselled_male", "3", "");
        answer(visit, "counselled_female", "4", "");
        answer(visit, "counselled_total", "7", "");
        answer(visit, "participants", "[mother, Mwenza]", "");
        List<Row> rows = mapper().map(visit);
        assertTrue(MotherMentorHistoryMapper.isLegacyHouseholdVisit(visit));
        for (String key : Arrays.asList("household_members_found", "counselled_male",
                "counselled_female", "counselled_total")) {
            assertTrue(row(rows, key).getLabel().contains(legacyLabel));
        }
        assertEquals(Collections.singletonList("9"), row(rows, "household_members_found").getValues());
        assertEquals(Collections.singletonList("3"), row(rows, "counselled_male").getValues());
        assertEquals(Collections.singletonList("4"), row(rows, "counselled_female").getValues());
        assertEquals(Collections.singletonList("7"), row(rows, "counselled_total").getValues());
        assertTrue(row(rows, "participants").getValues().contains(partnerLabel));
        assertEquals("[mother, Mwenza]", visit.getVisitDetails().get("participants").get(0).getDetails());
        assertFalse(keys(rows).contains("counselled_child_count"));
    }

    @Test
    @Config(qualifiers = "en")
    public void mamaIitHistoryShowsTheEnglishReturnAgreement() {
        assertIitAgreementHistory("Travelled", "Agreed to return to the facility");
    }

    @Test
    @Config(qualifiers = "sw")
    public void mamaIitHistoryShowsTheSwahiliReturnAgreement() {
        assertIitAgreementHistory("Safari", "Amekubali kurudi kituoni");
    }

    private void assertIitAgreementHistory(String reason, String agreement) {
        Visit visit = visit(MotherMentorFollowUpType.MOTHER_IIT.getEventType());
        answer(visit, DBConstants.KEY.IIT_FOLLOW_UP_SCHEMA, "2", "");
        answer(visit, DBConstants.KEY.IIT_ENROLLMENT_ID, "private-episode", "");
        answer(visit, DBConstants.KEY.IIT_RETURN_STATE, "none", "");
        answer(visit, DBConstants.KEY.FOLLOW_UP_STATUS, "found", "");
        answer(visit, DBConstants.KEY.SERVICE_INTERRUPTION_REASON, "travel_or_moved", "");
        answer(visit, DBConstants.KEY.IIT_RETURN_AGREEMENT, "agreed", "");
        List<Row> rows = mapper().map(visit);
        assertEquals(Collections.singletonList(reason),
                row(rows, DBConstants.KEY.SERVICE_INTERRUPTION_REASON).getValues());
        assertEquals(Collections.singletonList(agreement),
                row(rows, DBConstants.KEY.IIT_RETURN_AGREEMENT).getValues());
        assertFalse(keys(rows).contains(DBConstants.KEY.IIT_RETURN_STATE));
        assertFalse(keys(rows).contains(DBConstants.KEY.IIT_ENROLLMENT_ID));
    }

    private MotherMentorHistoryMapper mapper() {
        return new MotherMentorHistoryMapper(RuntimeEnvironment.application);
    }

    @Test
    @Config(qualifiers = "en")
    public void legacyChildStatusOptionsStayReadableAfterTheNewStatusFormReplacesThem() {
        assertLegacyChildStatuses(new String[] {"Deceased", "Moved to another facility",
                "Refused to return", "Still being followed up"});
    }

    @Test
    @Config(qualifiers = "sw")
    public void legacyChildStatusOptionsUseTheOriginalSwahiliTranslations() {
        assertLegacyChildStatuses(new String[] {"Amefariki", "Amehamia kituo kingine",
                "Amekataa kurudi", "Bado anafuatiliwa"});
    }

    private void assertLegacyChildStatuses(String[] expected) {
        String[] codes = {"deceased", "transferred_facility", "refused_return", "under_follow_up"};
        for (String schema : new String[] {"", "2"}) {
            for (int i = 0; i < codes.length; i++) {
                Visit visit = visit(MotherMentorFollowUpType.CHILD_EID.getEventType());
                if (!schema.isEmpty()) answer(visit, DBConstants.KEY.CHILD_EID_FOLLOW_UP_SCHEMA, schema, "");
                answer(visit, DBConstants.KEY.FOLLOW_UP_STATUS, codes[i], "stale untranslated label");
                List<Row> rows = mapper().map(visit);
                assertEquals(Collections.singletonList(DBConstants.KEY.FOLLOW_UP_STATUS), keys(rows));
                assertEquals(Collections.singletonList(expected[i]), rows.get(0).getValues());
            }
        }
    }

    @Test
    @Config(qualifiers = "en")
    public void newChildHistoryUsesNestedQuestionsAndHidesEpisodeMetadata() {
        assertNewChildHistory("Child status", "Child is alive");
    }

    @Test
    @Config(qualifiers = "sw")
    public void newChildHistoryUsesNestedSwahiliQuestionsAndHidesEpisodeMetadata() {
        assertNewChildHistory("Hali ya mtoto", "Mtoto yupo hai");
    }

    @Test
    @Config(qualifiers = "en")
    public void englishChildSexHistoryDisplaysCurrentAndLegacyAnswers() {
        assertChildSexHistory("Male", "Female", "Sex");
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliChildSexHistoryDisplaysCurrentAndLegacyAnswers() {
        assertChildSexHistory("Wa kiume", "Wa kike", "Jinsi");
    }

    private void assertChildSexHistory(String male, String female, String label) {
        String sex = MotherMentorDeliveryChildren.SEX;
        String second = MotherMentorDeliveryChildren.observationKey(2, sex);
        Visit mama = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(mama, sex, "male", "Female (Girl)");
        answer(mama, second, "[\"Ke (Msichana)\"]", "");
        List<Row> rows = mapper().map(mama);
        assertEquals(Collections.singletonList(male), row(rows, sex).getValues());
        assertEquals(Collections.singletonList(female), row(rows, second).getValues());
        assertEquals("male", mama.getVisitDetails().get(sex).get(0).getDetails());
        assertEquals("Female (Girl)", mama.getVisitDetails().get(sex).get(0).getHumanReadable());
        assertEquals("[\"Ke (Msichana)\"]", mama.getVisitDetails().get(second).get(0).getDetails());

        Visit hei = visit(MotherMentorFollowUpType.CHILD_EID.getEventType());
        answer(hei, DBConstants.KEY.CHILD_SEX, "", "Me (Mvulana)");
        Row child = row(mapper().map(hei), DBConstants.KEY.CHILD_SEX);
        assertEquals(label, child.getLabel());
        assertEquals(Collections.singletonList(male), child.getValues());
        assertEquals("Me (Mvulana)", hei.getVisitDetails().get(DBConstants.KEY.CHILD_SEX).get(0).getHumanReadable());
        answer(hei, DBConstants.KEY.CHILD_SEX, "female", "");
        assertEquals(Collections.singletonList(female),
                row(mapper().map(hei), DBConstants.KEY.CHILD_SEX).getValues());
    }

    private void assertNewChildHistory(String label, String expectedValue) {
        Visit visit = visit(MotherMentorFollowUpType.CHILD_EID.getEventType());
        answer(visit, DBConstants.KEY.CHILD_EID_FOLLOW_UP_SCHEMA, "3", "");
        answer(visit, DBConstants.KEY.MTOTO_ENROLLMENT_ID, "private-child-episode", "");
        answer(visit, DBConstants.KEY.MTOTO_MOTHER_ENROLLMENT_ID, "private-mother-episode", "");
        answer(visit, DBConstants.KEY.MTOTO_RUFAA_STATE_BEFORE, "none", "");
        answer(visit, DBConstants.KEY.FOLLOW_UP_STATUS, "found", "");
        answer(visit, DBConstants.KEY.MAMA_CHILD_STATUS, "alive", "");
        List<Row> rows = mapper().map(visit);
        assertEquals(Arrays.asList(DBConstants.KEY.FOLLOW_UP_STATUS, DBConstants.KEY.MAMA_CHILD_STATUS), keys(rows));
        assertEquals(label, row(rows, DBConstants.KEY.MAMA_CHILD_STATUS).getLabel());
        assertEquals(Collections.singletonList(expectedValue), row(rows, DBConstants.KEY.MAMA_CHILD_STATUS).getValues());
    }

    @Test
    @Config(qualifiers = "sw")
    public void legacyGenericChildVisitStillUsesItsLegacyStatusForm() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, DBConstants.KEY.CHILD_EID_FOLLOW_UP_SCHEMA, "2", "");
        answer(visit, DBConstants.KEY.CHILD_EID_TEST_TYPE, "nine_months", "");
        answer(visit, DBConstants.KEY.FOLLOW_UP_STATUS, "transferred_facility", "stale untranslated label");
        assertEquals(Collections.singletonList("Amehamia kituo kingine"),
                row(mapper().map(visit), DBConstants.KEY.FOLLOW_UP_STATUS).getValues());
    }

    @Test @Config(qualifiers = "en")
    public void childHeiHistoryUsesEnglishQuestionsAndRetainsTheSavedAgreement() {
        assertChildHeiHistory("Breastfeeding status", "Breastfeeding", "Test referral status",
                "Caregiver agreed to take the child to the facility");
    }

    @Test @Config(qualifiers = "sw")
    public void childHeiHistoryUsesSwahiliQuestionsAndRetainsTheSavedAgreement() {
        assertChildHeiHistory("Hali ya unyonyeshaji", "Ananyonyeshwa", "Hali ya rufaa ya kipimo",
                "Mlezi amekubali kumpeleka mtoto kituoni");
    }

    @Test @Config(qualifiers = "en")
    public void mtotoEidHistoryDistinguishesNeverBreastfedFromStoppedInEnglish() {
        assertMtotoEidFeeding("Breastfeeding status", "Never breastfed", "Stopped breastfeeding");
    }

    @Test @Config(qualifiers = "sw")
    public void mtotoEidHistoryDistinguishesNeverBreastfedFromStoppedInSwahili() {
        assertMtotoEidFeeding("Hali ya unyonyeshaji", "Hajawahi kunyonyeshwa", "Ameacha kunyonyeshwa");
    }

    private void assertMtotoEidFeeding(String label, String neverBreastfed, String stopped) {
        Visit visit = visit(MotherMentorFollowUpType.CHILD_EID.getEventType());
        answer(visit, DBConstants.KEY.CHILD_EID_FOLLOW_UP_SCHEMA, "3", "");
        answer(visit, DBConstants.KEY.FOLLOW_UP_STATUS, "found", "");
        answer(visit, DBConstants.KEY.MAMA_CHILD_STATUS, "alive", "");
        answer(visit, DBConstants.KEY.MTOTO_RUFAA_STATE_BEFORE, "none", "");
        String key = DBConstants.KEY.MAMA_BREASTFEEDING_STATUS;
        for (String code : Arrays.asList("never_breastfed", "not_breastfeeding")) {
            answer(visit, key, code, "legacy caption");
            Row feeding = row(mapper().map(visit), key);
            assertEquals(label, feeding.getLabel());
            assertEquals(Collections.singletonList("never_breastfed".equals(code) ? neverBreastfed : stopped),
                    feeding.getValues());
            assertEquals(code, visit.getVisitDetails().get(key).get(0).getDetails());
        }
    }

    @Test @Config(qualifiers = "en")
    public void mamaKadiHistoryUsesCurrentEnglishLabelsForSavedFeedingCodes() {
        assertMamaKadiFeedingAnswer("breastfeeding", "Breastfeeding", "Is breastfed");
        assertMamaKadiFeedingAnswer("never_breastfed", "legacy caption", "Never breastfed");
        assertMamaKadiFeedingAnswer("not_breastfeeding", "Stopped breastfeeding", "Has stopped breastfeeding (weaned)");
    }

    @Test @Config(qualifiers = "sw")
    public void mamaKadiHistoryUsesCurrentSwahiliLabelsForSavedFeedingCodes() {
        assertMamaKadiFeedingAnswer("breastfeeding", "Ananyonyesha", "Ananyonyeshwa");
        assertMamaKadiFeedingAnswer("never_breastfed", "legacy caption", "Hajawahi kunyonyesha");
        assertMamaKadiFeedingAnswer("not_breastfeeding", "Ameacha kunyonyesha", "Ameacha kunyonya");
    }

    private void assertMamaKadiFeedingAnswer(String code, String savedLabel, String label) {
        String field = DBConstants.KEY.MAMA_BREASTFEEDING_STATUS;
        for (String key : Arrays.asList(field, MotherMentorDeliveryChildren.observationKey(1, field))) {
            Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
            answer(visit, DBConstants.KEY.ATTENDANCE_TYPE, "repeat", "");
            answer(visit, key, code, savedLabel);
            assertEquals(Collections.singletonList(label), row(mapper().map(visit), key).getValues());
            assertEquals(code, visit.getVisitDetails().get(key).get(0).getDetails());
        }
    }

    @Test @Config(qualifiers = "en")
    public void linkedChildResultAndTestDateRemainOnTheOriginalVisitInEnglish() {
        assertLinkedChildResult("Negative");
    }

    @Test @Config(qualifiers = "sw")
    public void linkedChildResultAndTestDateRemainOnTheOriginalVisitInSwahili() {
        assertLinkedChildResult("Hasi");
    }

    private void assertLinkedChildResult(String result) {
        Visit visit = visit(MotherMentorFollowUpType.CHILD_EID.getEventType());
        answer(visit, DBConstants.KEY.CHILD_EID_FOLLOW_UP_SCHEMA, "3", "");
        answer(visit, DBConstants.KEY.MAMA_HEI_TEST_DATE, "2026-11-01", "");
        answer(visit, DBConstants.KEY.MAMA_HEI_TEST_RESULT, "pending", "");
        answer(visit, DBConstants.KEY.MTOTO_RECEIVED_RESULT, "negative", "");
        answer(visit, DBConstants.KEY.MTOTO_RESULT_RECEIVED_DATE, "2026-11-13", "");
        List<Row> rows = mapper().map(visit);
        assertEquals(Collections.singletonList("01-11-2026"),
                row(rows, DBConstants.KEY.MAMA_HEI_TEST_DATE).getValues());
        assertEquals(Collections.singletonList(result),
                row(rows, DBConstants.KEY.MTOTO_RECEIVED_RESULT).getValues());
        assertFalse(keys(rows).contains(DBConstants.KEY.MTOTO_RESULT_RECEIVED_DATE));
    }

    private void assertChildHeiHistory(String bfLabel, String bfValue, String agreementLabel, String agreementValue) {
        Visit visit = visit(MotherMentorFollowUpType.CHILD_EID.getEventType());
        answer(visit, DBConstants.KEY.CHILD_EID_FOLLOW_UP_SCHEMA, "3", "");
        answer(visit, DBConstants.KEY.FOLLOW_UP_STATUS, "found", "");
        answer(visit, DBConstants.KEY.MAMA_CHILD_STATUS, "alive", "");
        answer(visit, DBConstants.KEY.MAMA_BREASTFEEDING_STATUS, "breastfeeding", "stale label");
        answer(visit, DBConstants.KEY.MTOTO_REFERRAL_AGREEMENT, "agreed", "stale label");
        answer(visit, DBConstants.KEY.MTOTO_RUFAA_STATE_BEFORE, "none", "");
        answer(visit, DBConstants.KEY.MTOTO_RUFAA_TEST, "miezi9", "");
        answer(visit, DBConstants.KEY.MAMA_HEI_TEST_HISTORY, "private context", "");
        List<Row> rows = mapper().map(visit);
        assertEquals(Arrays.asList(DBConstants.KEY.FOLLOW_UP_STATUS, DBConstants.KEY.MAMA_CHILD_STATUS,
                DBConstants.KEY.MAMA_BREASTFEEDING_STATUS, DBConstants.KEY.MTOTO_REFERRAL_AGREEMENT), keys(rows));
        assertEquals(bfLabel, row(rows, DBConstants.KEY.MAMA_BREASTFEEDING_STATUS).getLabel());
        assertEquals(Collections.singletonList(bfValue), row(rows, DBConstants.KEY.MAMA_BREASTFEEDING_STATUS).getValues());
        assertEquals(agreementLabel, row(rows, DBConstants.KEY.MTOTO_REFERRAL_AGREEMENT).getLabel());
        assertEquals(Collections.singletonList(agreementValue), row(rows, DBConstants.KEY.MTOTO_REFERRAL_AGREEMENT).getValues());
    }

    private Visit visit(String type) {
        Visit visit = new Visit();
        visit.setVisitType(type);
        visit.setVisitDetails(new LinkedHashMap<>());
        return visit;
    }

    @Test
    @Config(qualifiers = "en")
    public void outcomeDatesUseSavedObservationsAndPreserveTheirRawValues() {
        Visit delivery = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(delivery, DBConstants.KEY.MAMA_PREGNANCY_OUTCOME, "[\"delivered\"]", "Amejifungua");
        String savedDate = "2026-10-04T23:30:00-03:00";
        String storedKey = "step1:" + DBConstants.KEY.MAMA_TAREHE_KUJIFUNGUA;
        answer(delivery, storedKey, savedDate, "");
        answer(delivery, DBConstants.KEY.MAMA_DELIVERY_DATE_INPUT, "05-10-2026", "");

        List<Row> deliveryRows = mapper().map(delivery);
        assertEquals(Arrays.asList(DBConstants.KEY.MAMA_PREGNANCY_OUTCOME,
                DBConstants.KEY.MAMA_DELIVERY_DATE_INPUT), keys(deliveryRows));
        assertEquals(Collections.singletonList("04-10-2026"), deliveryRows.get(1).getValues());
        assertEquals(savedDate, delivery.getVisitDetails().get(storedKey).get(0).getDetails());
        assertEquals("05-10-2026", delivery.getVisitDetails().get(DBConstants.KEY.MAMA_DELIVERY_DATE_INPUT)
                .get(0).getDetails());

        Visit loss = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(loss, DBConstants.KEY.MAMA_PREGNANCY_OUTCOME, "pregnancy_loss", "");
        answer(loss, DBConstants.KEY.MAMA_PREGNANCY_LOSS_DATE, "2026-10-06", "");
        answer(loss, DBConstants.KEY.MAMA_TAREHE_KUJIFUNGUA, "2026-10-09", "");

        List<Row> lossRows = mapper().map(loss);
        assertEquals(Arrays.asList(DBConstants.KEY.MAMA_PREGNANCY_OUTCOME,
                DBConstants.KEY.MAMA_PREGNANCY_LOSS_DATE), keys(lossRows));
        assertEquals(Collections.singletonList("06-10-2026"), lossRows.get(1).getValues());
        assertEquals("2026-10-06", loss.getVisitDetails().get(DBConstants.KEY.MAMA_PREGNANCY_LOSS_DATE)
                .get(0).getDetails());
    }

    @Test
    @Config(qualifiers = "sw")
    public void legacyPretermOutcomeUsesItsOwnSavedDateAliasAndLocalizedCaption() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        answer(visit, DBConstants.KEY.MAMA_PREGNANCY_OUTCOME, "", "Delivered preterm");
        answer(visit, DBConstants.KEY.MAMA_PRETERM_DELIVERY_DATE_INPUT, "07/10/2026", "");
        answer(visit, DBConstants.KEY.MAMA_DELIVERY_DATE_INPUT, "08-10-2026", "");

        List<Row> rows = mapper().map(visit);

        assertEquals(Arrays.asList(DBConstants.KEY.MAMA_PREGNANCY_OUTCOME,
                DBConstants.KEY.MAMA_PRETERM_DELIVERY_DATE_INPUT), keys(rows));
        assertEquals(Collections.singletonList("Amejifungua kabla ya wakati (njiti)"), rows.get(0).getValues());
        assertEquals("Tarehe ya kujifungua", rows.get(1).getLabel());
        assertEquals(Collections.singletonList("07-10-2026"), rows.get(1).getValues());
    }

    @Test
    public void legacyOutcomesWithoutTheirOwnRecordedDateHaveNoOutcomeDateRow() {
        for (String outcome : Arrays.asList("delivered", "preterm", "pregnancy_loss")) {
            Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
            visit.setDate(new Date(1_800_000_000_000L));
            answer(visit, DBConstants.KEY.MAMA_PREGNANCY_OUTCOME, outcome, "");
            if ("pregnancy_loss".equals(outcome)) {
                answer(visit, DBConstants.KEY.MAMA_PREGNANCY_LOSS_DATE, "[]", "");
                answer(visit, DBConstants.KEY.MAMA_TAREHE_KUJIFUNGUA, "2026-10-09", "");
            }
            assertEquals(outcome, Collections.singletonList(DBConstants.KEY.MAMA_PREGNANCY_OUTCOME),
                    keys(mapper().map(visit)));
        }
    }

    private void answer(Visit visit, String key, String raw, String readable) {
        VisitDetail detail = new VisitDetail();
        detail.setVisitKey(key);
        detail.setDetails(raw);
        detail.setHumanReadable(readable);
        visit.getVisitDetails().put(key, Collections.singletonList(detail));
    }

    private Row row(List<Row> rows, String key) {
        for (Row row : rows) if (key.equals(row.getKey())) return row;
        throw new AssertionError("Missing history row: " + key);
    }

    private List<String> keys(List<Row> rows) {
        List<String> keys = new ArrayList<>();
        for (Row row : rows) keys.add(row.getKey());
        return keys;
    }
}
