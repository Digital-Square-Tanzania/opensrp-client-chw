package org.smartregister.chw.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.text.Spanned;
import android.text.style.BulletSpan;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.joda.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.robolectric.Robolectric;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.BaseUnitTest;
import org.smartregister.chw.R;
import org.smartregister.chw.anc.domain.Visit;
import org.smartregister.chw.anc.domain.VisitDetail;
import org.smartregister.chw.anc.util.AppExecutors;
import org.smartregister.chw.core.application.CoreChwApplication;
import org.smartregister.chw.interactor.MotherMentorMedicalHistoryInteractor;
import org.smartregister.chw.mothermentor.MotherMentorLibrary;
import org.smartregister.chw.mothermentor.domain.MemberObject;
import org.smartregister.chw.mothermentor.dao.MotherMentorChildEidDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.chw.mothermentor.repository.MotherMentorChildEidRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorChildEidResultEvent;
import org.smartregister.chw.mothermentor.repository.MotherMentorHouseholdClosureRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherChildRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherClosureRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherResultEvent.Answers;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherResultEvent.Entry;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherResultEvent.PendingTest;
import org.smartregister.chw.mothermentor.repository.VisitDetailsRepository;
import org.smartregister.chw.mothermentor.repository.VisitRepository;
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.mothermentor.util.DBConstants;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.mothermentor.util.MotherMentorVisitCompletion;
import org.smartregister.chw.mothermentor.util.MotherMentorHouseholdClosure;
import org.smartregister.chw.mothermentor.util.MotherMentorHeiSchedule.Stage;
import org.smartregister.chw.mothermentor.repository.MotherMentorPartnerClosureRepository;
import org.smartregister.chw.mothermentor.dao.MotherMentorPartnerFollowUpDao;
import org.smartregister.chw.mothermentor.util.MotherMentorPartnerClosure;
import org.smartregister.chw.util.MotherMentorTestAssets;
import org.smartregister.repository.AllSharedPreferences;
import org.smartregister.repository.Repository;
import org.smartregister.sync.helper.ECSyncHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Exercises the actual history views and edit intents using the packaged library forms. */
@Config(sdk = 28)
public class MotherMentorMedicalHistoryRenderTest extends BaseUnitTest {
    private static final String COMMENTS = "Counselled mother, partner and child, next visit agreed.";
    private final List<ActivityController<Activity>> controllers = new ArrayList<>();
    private MockedStatic<MotherMentorDao> deathLookup;
    private MockedStatic<MotherMentorHouseholdClosureRepository> closureRepository;
    private MockedStatic<MotherMentorMotherClosureRepository> motherClosureRepository;
    private MotherMentorHouseholdClosure closure = MotherMentorHouseholdClosure.active();
    private boolean currentEnrollment = true;

    @Before
    public void configureClosureRepositories() {
        deathLookup = Mockito.mockStatic(MotherMentorDao.class);
        closureRepository = Mockito.mockStatic(MotherMentorHouseholdClosureRepository.class);
        motherClosureRepository = Mockito.mockStatic(MotherMentorMotherClosureRepository.class);
        closureRepository.when(() -> MotherMentorHouseholdClosureRepository.getState(
                Mockito.any(), Mockito.anyString(), Mockito.isNull())).thenAnswer(call -> closure);
        closureRepository.when(() -> MotherMentorHouseholdClosureRepository.belongsToCurrentEnrollment(
                Mockito.any(), Mockito.anyString(), Mockito.any())).thenAnswer(call -> currentEnrollment);
    }

    @After
    public void closeClosureRepositories() {
        deathLookup.close();
        closureRepository.close();
        motherClosureRepository.close();
    }

    @Test
    public void motherHistoryUsesItsOwnMemberArgument() {
        Activity activity = activity();
        MemberObject mother = new MemberObject();

        MotherMentorMedicalHistoryActivity.startMe(activity, mother);
        Intent intent = Shadows.shadowOf(activity).getNextStartedActivity();

        assertEquals(MotherMentorMedicalHistoryActivity.class.getName(), intent.getComponent().getClassName());
        assertFalse(intent.hasExtra(org.smartregister.chw.anc.util.Constants.ANC_MEMBER_OBJECTS.MEMBER_PROFILE_OBJECT));
        assertEquals(mother, intent.getSerializableExtra("mother_mentor_history_member"));
    }

    @Test
    public void closedHouseholdAndPreviousEnrollmentHistoryAreReadOnly() {
        Activity activity = activity();
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        add(visit, "purpose_of_visit", "routine_follow_up", "Routine follow-up");
        closure = MotherMentorHouseholdClosure.active()
                .advance("repeat", "not_found", "moved", "2026-11-01");
        LinearLayout cards = render(activity, null, visit);
        assertEquals(View.GONE, edit(cards.getChildAt(0)).getVisibility());
        closure = MotherMentorHouseholdClosure.active();
        currentEnrollment = false;
        cards = render(activity, null, visit);
        assertEquals(View.GONE, edit(cards.getChildAt(0)).getVisibility());
    }

    @Test
    public void historyEditRechecksClosureAfterTheCardWasRendered() {
        Activity activity = activity();
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        add(visit, "purpose_of_visit", "routine_follow_up", "Routine follow-up");
        LinearLayout cards = render(activity, null, visit);
        View edit = edit(cards.getChildAt(0));
        assertEquals(View.VISIBLE, edit.getVisibility());
        closure = MotherMentorHouseholdClosure.active()
                .advance("repeat", "not_found", "moved", "2026-11-01");
        edit.performClick();
        org.junit.Assert.assertNull(Shadows.shadowOf(activity).getNextStartedActivity());
        assertFalse(activity.isFinishing());
    }

    @Test
    public void closedMotherHistoryKeepsVisitDetailsWithoutEdit() {
        motherClosureRepository.when(() -> MotherMentorMotherClosureRepository.isClosed(
                Mockito.any(), Mockito.eq("mother-mentor-client"))).thenReturn(true);
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        add(visit, "comments", COMMENTS, COMMENTS);
        View card = render(activity(), null, visit).getChildAt(0);

        assertNotNull(card.findViewWithTag("comments"));
        assertEquals(View.GONE, edit(card).getVisibility());
    }

    @Test
    public void motherHistoryEditRechecksClosureBeforeLeavingHistory() {
        motherClosureRepository.when(() -> MotherMentorMotherClosureRepository.isClosed(
                Mockito.any(), Mockito.eq("mother-mentor-client"))).thenReturn(false, true);
        Activity activity = activity();
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        View edit = edit(render(activity, null, visit).getChildAt(0));

        assertEquals(View.VISIBLE, edit.getVisibility());
        edit.performClick();
        assertFalse(activity.isFinishing());
        assertNull(Shadows.shadowOf(activity).getNextStartedActivity());
    }

    @Test
    @Config(qualifiers = "en")
    public void motherHistoryRendersSavedOutcomeDatesImmediatelyAfterCurrentStatusInEnglish() {
        assertMotherOutcomeDate("delivered", "Current status", "Delivered", "Date of delivery",
                "2026-10-04", "04-10-2026");
        assertMotherOutcomeDate("preterm", "Current status", "Delivered preterm", "Date of delivery",
                "05-10-2026", "05-10-2026");
        assertMotherOutcomeDate("pregnancy_loss", "Current status", "Pregnancy loss (miscarriage)",
                "Date of pregnancy loss", "2026-10-06", "06-10-2026");
    }

    @Test
    @Config(qualifiers = "sw")
    public void motherHistoryRendersSavedOutcomeDatesImmediatelyAfterCurrentStatusInSwahili() {
        assertMotherOutcomeDate("delivered", "Hali ya sasa", "Amejifungua", "Tarehe ya kujifungua",
                "2026-10-04", "04-10-2026");
        assertMotherOutcomeDate("preterm", "Hali ya sasa", "Amejifungua kabla ya wakati (njiti)",
                "Tarehe ya kujifungua", "05-10-2026", "05-10-2026");
        assertMotherOutcomeDate("pregnancy_loss", "Hali ya sasa", "Mimba imeharibika",
                "Tarehe mimba ilipoharibika", "2026-10-06", "06-10-2026");
    }

    private void assertMotherOutcomeDate(String outcome, String statusLabel, String status,
            String dateLabel, String savedDate, String expectedDate) {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        boolean loss = "pregnancy_loss".equals(outcome);
        String savedDateKey = loss ? DBConstants.KEY.MAMA_PREGNANCY_LOSS_DATE
                : DBConstants.KEY.MAMA_TAREHE_KUJIFUNGUA;
        String dateRowKey = loss ? DBConstants.KEY.MAMA_PREGNANCY_LOSS_DATE
                : ("preterm".equals(outcome) ? DBConstants.KEY.MAMA_PRETERM_DELIVERY_DATE_INPUT
                        : DBConstants.KEY.MAMA_DELIVERY_DATE_INPUT);
        add(visit, DBConstants.KEY.ATTENDANCE_TYPE, "repeat", "");
        add(visit, DBConstants.KEY.MAMA_PREGNANCY_OUTCOME, outcome, "");
        add(visit, savedDateKey, savedDate, "");
        if (!loss) add(visit, "mama_delivery_child_count", "1", "");

        View card = render(activity(), null, visit).getChildAt(0);
        LinearLayout details = card.findViewById(R.id.visit_details_layout);
        TextView statusRow = details.findViewWithTag(DBConstants.KEY.MAMA_PREGNANCY_OUTCOME);
        TextView dateRow = details.findViewWithTag(dateRowKey);

        assertNotNull(statusRow);
        assertNotNull(dateRow);
        assertEquals(statusLabel + "\n" + status + "\n", statusRow.getText().toString());
        assertEquals(dateLabel + "\n" + expectedDate + "\n", dateRow.getText().toString());
        assertEquals(details.indexOfChild(statusRow) + 1, details.indexOfChild(dateRow));
        assertEquals(savedDate, visit.getVisitDetails().get(savedDateKey).get(0).getDetails());
    }

    @Test
    @Config(qualifiers = "en")
    public void closedChildHistoryShowsEnglishReasonAndDateWithoutEdit() {
        assertClosedChildHistory("Tested — back on the HEI schedule\nClosed on 08-11-2026");
    }

    @Test
    @Config(qualifiers = "sw")
    public void closedChildHistoryShowsSwahiliReasonAndDateWithoutEdit() {
        assertClosedChildHistory("Amepimwa — amerudi kwenye ratiba ya HEI\nImefungwa tarehe 08-11-2026");
    }

    private void assertClosedChildHistory(String summary) {
        try (MockedStatic<MotherMentorChildEidRepository> repository =
                     Mockito.mockStatic(MotherMentorChildEidRepository.class)) {
            MotherMentorChildEidRepository.State closed = closedChildEid();
            repository.when(() -> MotherMentorChildEidRepository.getState(
                    Mockito.any(), Mockito.eq("mother-mentor-client"), Mockito.isNull()))
                    .thenReturn(closed);
            Visit visit = visit(MotherMentorFollowUpType.CHILD_EID.getEventType());
            add(visit, "comments", COMMENTS, COMMENTS);
            Activity activity = activity();
            LinearLayout cards = renderChildEidHistory(activity, visit);

            assertEquals(2, cards.getChildCount());
            assertEquals(summary, ((TextView) cards.getChildAt(0)).getText().toString());
            assertEquals(View.GONE, edit(cards.getChildAt(1)).getVisibility());
            assertNotNull(cards.getChildAt(1).findViewWithTag("comments"));

            LinearLayout historyWithoutVisits = renderChildEidHistory(activity);
            assertEquals(1, historyWithoutVisits.getChildCount());
            assertEquals(summary, ((TextView) historyWithoutVisits.getChildAt(0)).getText().toString());
        }
    }

    @Test
    public void childHistoryEditRemainsAvailableUntilClosure() {
        try (MockedStatic<MotherMentorChildEidRepository> repository =
                     Mockito.mockStatic(MotherMentorChildEidRepository.class)) {
            MotherMentorChildEidRepository.State active = childEidWithoutWeaningVisit();
            MotherMentorChildEidRepository.State closed = closedChildEid();
            repository.when(() -> MotherMentorChildEidRepository.getState(
                    Mockito.any(), Mockito.eq("mother-mentor-client"), Mockito.isNull()))
                    .thenReturn(active, active, active, closed);
            Visit visit = visit(MotherMentorFollowUpType.CHILD_EID.getEventType());
            Activity current = activity();
            View editCurrent = edit(renderChildEidHistory(current, visit).getChildAt(0));
            assertEquals(View.VISIBLE, editCurrent.getVisibility());
            assertTrue(editCurrent.performClick());
            Intent intent = Shadows.shadowOf(current).getNextStartedActivity();
            assertVisitIntent(intent, MotherMentorVisitActivity.class);
            assertEquals(MotherMentorFollowUpType.CHILD_EID.getValue(),
                    intent.getStringExtra(MotherMentorFollowUpType.EXTRA_FOLLOW_UP_TYPE));

            Activity stale = activity();
            View staleEdit = edit(renderChildEidHistory(stale, visit).getChildAt(0));
            assertEquals(View.VISIBLE, staleEdit.getVisibility());
            assertTrue(staleEdit.performClick());
            assertFalse(stale.isFinishing());
            assertNull(Shadows.shadowOf(stale).getNextStartedActivity());
        }
    }

    private MotherMentorChildEidRepository.State closedChildEid() {
        MotherMentorChildEidRepository.State closed = childEidWithoutWeaningVisit();
        Mockito.when(closed.isClosed()).thenReturn(true);
        Mockito.when(closed.getClosedStatus()).thenReturn("tested_negative");
        Mockito.when(closed.getClosedDate()).thenReturn("2026-11-08");
        return closed;
    }

    private MotherMentorChildEidRepository.State childEidWithoutWeaningVisit() {
        MotherMentorChildEidRepository.State state = Mockito.mock(MotherMentorChildEidRepository.State.class);
        Mockito.when(state.getClinicalState()).thenReturn(new MotherMentorMotherChildRepository.State(null));
        return state;
    }

    private MockedStatic<MotherMentorPartnerFollowUpDao> partnerContext;

    @Before
    public void activePartnerLinkage() {
        partnerContext = Mockito.mockStatic(MotherMentorPartnerFollowUpDao.class);
        partnerContext.when(() -> MotherMentorPartnerFollowUpDao.getContext(
                Mockito.eq("mother-mentor-client"), Mockito.isNull(), Mockito.any(Date.class)))
                .thenReturn(context("legacy:mother-mentor-client"));
    }

    private MotherMentorPartnerFollowUpDao.Context context(String linkage) {
        return new MotherMentorPartnerFollowUpDao.Context(
                linkage, "mother", "episode", "yes", false, true);
    }

    @After
    public void destroyActivities() {
        for (ActivityController<Activity> controller : controllers) controller.destroy();
        partnerContext.close();
    }

    @Test
    @Config(qualifiers = "en")
    public void englishHistoryUsesCodedAnswersAndClinicalOrderWithCommentsLast() throws Exception {
        assertLocalizedServiceHistory("json.form", "json.form-sw");
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliHistoryUsesCodedAnswersAndClinicalOrderWithCommentsLast() throws Exception {
        assertLocalizedServiceHistory("json.form-sw", "json.form");
    }

    @Test
    @Config(qualifiers = "sw")
    public void firstVisitHistoryRendersTheChildBirthTestWithLocalizedLabels() throws Exception {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        add(visit, "attendance_type", "new", "New");
        add(visit, "mama_first_visit_assessment", "true", "");
        Map<String, String> expected = new LinkedHashMap<>();
        answer(visit, expected, "json.form-sw", "json.form", "mothermentor_visit_child",
                "mama_birth_test_done", "yes");
        answer(visit, expected, "json.form-sw", "json.form", "mothermentor_visit_child",
                "mama_birth_test_result", "pending");
        LinearLayout cards = render(activity(), null, visit);
        LinearLayout details = cards.getChildAt(0).findViewById(R.id.visit_details_layout);
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            TextView row = details.findViewWithTag(entry.getKey());
            assertEquals(entry.getValue(), row.getText().toString().trim());
        }
        assertNull(details.findViewWithTag("mama_first_visit_assessment"));
    }

    @Test
    @Config(qualifiers = "sw")
    public void awaitedResultAppearsInHistoryWithoutTheHistoricalReceipt() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        String basis = "mama_child_2_mama_awaited_six_weeks_";
        add(visit, basis + "received", "yes", "");
        add(visit, basis + "result", "negative", "");
        add(visit, basis + "receipt", "2026-11-18", "");
        add(visit, "mama_child_1_mama_awaited_at_birth_received", "no", "");
        LinearLayout cards = render(activity(), null, visit);

        assertEquals(1, cards.getChildCount());
        LinearLayout details = cards.getChildAt(0).findViewById(R.id.visit_details_layout);
        TextView result = details.findViewWithTag(basis + "result");
        TextView receipt = details.findViewWithTag(basis + "receipt");
        assertNotNull(result);
        assertNull(receipt);
        assertTrue(result.getText().toString().contains("Mtoto wa 2"));
        assertTrue(result.getText().toString().contains("Hasi"));
        assertNull(details.findViewWithTag("mama_child_1_mama_awaited_at_birth_result"));
    }

    @Test
    @Config(qualifiers = "en")
    public void savedStandaloneChildResultRendersInEnglishWithoutAnEarlierVisit() throws Exception {
        assertSavedStandaloneChildResult(false, "Positive", "No", "Yes", "Negative", "Pending");
    }

    @Test
    @Config(qualifiers = "sw")
    public void savedStandaloneChildResultRendersInKiswahiliWithoutAnEarlierVisit() throws Exception {
        assertSavedStandaloneChildResult(false, "Chanya", "Hapana", "Ndiyo", "Hasi", "Inasubiri majibu");
    }

    @Test
    @Config(qualifiers = "en")
    public void savedStandaloneNegativeChildResultRendersInEnglishAfterClosure() throws Exception {
        assertSavedStandaloneChildResult(true, "Positive", "No", "Yes", "Negative", "Pending");
    }

    @Test
    @Config(qualifiers = "sw")
    public void savedStandaloneNegativeChildResultRendersInKiswahiliAfterClosure() throws Exception {
        assertSavedStandaloneChildResult(true, "Chanya", "Hapana", "Ndiyo", "Hasi", "Inasubiri majibu");
    }

    private void assertSavedStandaloneChildResult(boolean negativeScreening, String positive, String no, String yes,
            String negative, String pendingLabel) throws Exception {
        LocalDate resultDay = LocalDate.now().minusDays(1);
        LocalDate sampleDay = resultDay.minusDays(negativeScreening ? 11 : 1);
        LocalDate otherSampleDay = resultDay.minusDays(2);
        String childId = "standalone-child";
        String otherChildId = "another-child";
        Activity activity = activity();
        Configuration historyConfiguration = new Configuration(activity.getResources().getConfiguration());

        try (SQLiteDatabase data = SQLiteDatabase.create(null);
                MockedStatic<MotherMentorLibrary> libraryInstance = Mockito.mockStatic(MotherMentorLibrary.class);
                MockedStatic<CoreChwApplication> appInstance = Mockito.mockStatic(CoreChwApplication.class)) {
            net.zetetic.database.sqlcipher.SQLiteDatabase db = historyDatabase(data);
            data.execSQL("CREATE TABLE event (baseEntityId TEXT, eventType TEXT, eventDate TEXT,"
                    + " formSubmissionId TEXT, json TEXT)");
            data.execSQL("CREATE TABLE ec_mothermentor_enroll_child_eid (base_entity_id TEXT,"
                    + " mother_base_entity_id TEXT, child_dob TEXT, is_closed INTEGER, hei_number TEXT)");
            VisitRepository.createTable(db);
            db.execSQL(VisitRepository.ADD_VISIT_GROUP_COLUMN);
            VisitDetailsRepository.createTable(db);
            MotherMentorChildEidRepository.upgrade(db);
            MotherMentorChildEidRepository.upgradeExitSchema(db);
            MotherMentorChildEidRepository.upgradeDirectEnrollmentSchema(db);

            Repository repository = Mockito.mock(Repository.class);
            Mockito.when(repository.getReadableDatabase()).thenReturn(db);
            Mockito.when(repository.getWritableDatabase()).thenReturn(db);
            CoreChwApplication application = Mockito.mock(CoreChwApplication.class);
            Mockito.when(application.getRepository()).thenReturn(repository);
            appInstance.when(CoreChwApplication::getInstance).thenReturn(application);
            MotherMentorLibrary library = Mockito.mock(MotherMentorLibrary.class);
            libraryInstance.when(MotherMentorLibrary::getInstance).thenReturn(library);
            Mockito.when(library.getRepository()).thenReturn(repository);
            Mockito.when(library.getSourceDateFormat()).thenReturn("dd-MM-yyyy");
            Mockito.when(library.getSaveDateFormat()).thenReturn("yyyy-MM-dd");
            Mockito.when(library.visitRepository()).thenReturn(new VisitRepository() {
                @Override public net.zetetic.database.sqlcipher.SQLiteDatabase getReadableDatabase() { return db; }
            });
            Mockito.when(library.visitDetailsRepository()).thenReturn(new VisitDetailsRepository() {
                @Override public net.zetetic.database.sqlcipher.SQLiteDatabase getReadableDatabase() { return db; }
            });
            org.smartregister.Context session = Mockito.mock(org.smartregister.Context.class);
            Mockito.when(library.context()).thenReturn(session);
            Mockito.when(session.allSharedPreferences()).thenReturn(Mockito.mock(AllSharedPreferences.class));
            ECSyncHelper offlineQueue = Mockito.mock(ECSyncHelper.class);
            Mockito.when(library.getEcSyncHelper()).thenReturn(offlineQueue);
            Mockito.doAnswer(call -> {
                JSONObject event = call.getArgument(1);
                LocalDate recorded = LocalDate.parse(MotherMentorVisitCompletion.observationValues(
                        event.getJSONArray("obs")).get(DBConstants.KEY.MOTHERMENTOR_VISIT_DATE));
                event.put(DBConstants.KEY.EVENT_DATE_TIMESTAMP, recorded.toDateTimeAtStartOfDay().plusHours(9).toString());
                persistHistoryEvent(data, call.getArgument(0), MotherMentorChildEidResultEvent.EVENT_TYPE, recorded, event);
                return null;
            }).when(offlineQueue).addEvent(anyString(), any(JSONObject.class));

            enrollChildWithPendingSample(data, childId, sampleDay);
            enrollChildWithPendingSample(data, otherChildId, otherSampleDay);
            if (negativeScreening) {
                assertEquals(0, childProfileHistoryCount(childId));
                MotherMentorChildEidResultEvent.PendingSample pending = MotherMentorChildEidResultEvent.pending(db, childId);
                assertNotNull(pending);
                assertEquals(sampleDay, pending.getSampleDate());
                assertTrue(MotherMentorChildEidResultEvent.save(db, pending,
                        Map.of(DBConstants.KEY.MTOTO_RECEIVED_RESULT, "negative"), resultDay));
                assertFalse(MotherMentorChildEidResultEvent.save(db, pending,
                        Map.of(DBConstants.KEY.MTOTO_RECEIVED_RESULT, "negative"), resultDay));
                assertEquals("Standalone Negative should enable History on the closed profile",
                        1, childProfileHistoryCount(childId));
            } else {
                saveStandaloneResult(db, childId, resultDay, "no", "pending");
            }
            saveStandaloneResult(db, otherChildId, resultDay, "yes", "negative");
            Mockito.verify(offlineQueue).addEvent(Mockito.eq(childId), any(JSONObject.class));
            Mockito.verify(offlineQueue).addEvent(Mockito.eq(otherChildId), any(JSONObject.class));
            MotherMentorChildEidRepository.rebuild(db, childId);
            MotherMentorChildEidRepository.rebuild(db, childId);
            MotherMentorChildEidRepository.State state = MotherMentorChildEidRepository.getState(db, childId, null);
            assertEquals(0, state.getVisitCount());
            if (negativeScreening) {
                assertTrue(state.isClosed());
                assertEquals("tested_negative", state.getClosedStatus());
                assertEquals(resultDay.toString(), state.getClosedDate());
                assertNull(state.getPendingSample());
                try (Cursor visits = data.rawQuery("SELECT visit_id FROM visits WHERE base_entity_id = ?",
                        new String[] {childId})) {
                    assertEquals(0, visits.getCount());
                }
            } else {
                assertEquals("awaiting_confirm", state.getPendingSample().getState());
                assertEquals(sampleDay, state.getPendingSample().getSampleDate());
            }

            MotherMentorMedicalHistoryInteractor interactor =
                    new MotherMentorMedicalHistoryInteractor(MotherMentorFollowUpType.CHILD_EID);
            ReflectionHelpers.setField(interactor, "appExecutors",
                    new AppExecutors(Runnable::run, Runnable::run, Runnable::run));
            AtomicReference<List<Visit>> reopened = new AtomicReference<>();
            interactor.getMemberHistory(childId, activity, reopened::set);
            List<Visit> history = reopened.get();
            assertEquals(1, history.size());
            assertEquals(childId, history.get(0).getBaseEntityId());
            assertEquals(MotherMentorChildEidResultEvent.EVENT_TYPE, history.get(0).getVisitType());
            if (!negativeScreening) {
                try (Cursor details = data.rawQuery(
                        "SELECT created_at, updated_at FROM visit_details WHERE visit_id = ? AND visit_key = ?",
                        new String[] {history.get(0).getVisitId(), DBConstants.KEY.MTOTO_PENDING_TEST_DATE})) {
                    assertTrue(details.moveToFirst());
                    assertTrue(details.isNull(0));
                    assertTrue(details.isNull(1));
                    assertEquals(1, details.getCount());
                }
            }

            Context historyContext = activity.createConfigurationContext(historyConfiguration);
            LinearLayout cards = renderHistory(activity, historyContext,
                    new MotherMentorMedicalHistoryActivityFlv(MotherMentorFollowUpType.CHILD_EID, childId),
                    history.toArray(new Visit[0]));
            int resultCardIndex = 0;
            if (negativeScreening) {
                assertTrue(((TextView) cards.getChildAt(0)).getText().toString()
                        .contains(resultDay.toString("dd-MM-yyyy")));
                resultCardIndex = 1;
            }
            assertEquals(resultCardIndex + 1, cards.getChildCount());
            View card = cards.getChildAt(resultCardIndex);
            assertVisibleHistoryValue(card, DBConstants.KEY.MTOTO_PENDING_TEST_DATE, sampleDay.toString("dd-MM-yyyy"));
            assertVisibleHistoryValue(card, DBConstants.KEY.MOTHERMENTOR_VISIT_DATE, resultDay.toString("dd-MM-yyyy"));
            assertVisibleHistoryValue(card, DBConstants.KEY.MTOTO_RECEIVED_RESULT, negativeScreening ? negative : positive);
            if (negativeScreening) {
                assertNull(card.findViewWithTag(DBConstants.KEY.CHILD_ART_STARTED));
                assertNull(card.findViewWithTag(DBConstants.KEY.MTOTO_CONFIRMATORY_TEST_DONE));
                assertNull(card.findViewWithTag(DBConstants.KEY.MTOTO_CONFIRMATORY_RESULT));
            } else {
                assertVisibleHistoryValue(card, DBConstants.KEY.CHILD_ART_STARTED, no);
                assertVisibleHistoryValue(card, DBConstants.KEY.MTOTO_CONFIRMATORY_TEST_DONE, yes);
                assertVisibleHistoryValue(card, DBConstants.KEY.MTOTO_CONFIRMATORY_RESULT, pendingLabel);
            }
            assertNull(card.findViewWithTag(DBConstants.KEY.MTOTO_RESULT_RECEIVED_DATE));
            assertNull(card.findViewWithTag(DBConstants.KEY.VISIT_NUMBER));
            assertEquals(View.GONE, edit(card).getVisibility());

            interactor.getMemberHistory(otherChildId, activity, reopened::set);
            List<Visit> otherHistory = reopened.get();
            assertEquals(1, otherHistory.size());
            assertEquals(otherChildId, otherHistory.get(0).getBaseEntityId());
            LinearLayout otherCards = renderHistory(activity, historyContext,
                    new MotherMentorMedicalHistoryActivityFlv(MotherMentorFollowUpType.CHILD_EID, otherChildId),
                    otherHistory.toArray(new Visit[0]));
            View otherCard = otherCards.getChildAt(otherCards.getChildCount() - 1);
            assertVisibleHistoryValue(otherCard, DBConstants.KEY.MTOTO_PENDING_TEST_DATE, otherSampleDay.toString("dd-MM-yyyy"));
            assertVisibleHistoryValue(otherCard, DBConstants.KEY.CHILD_ART_STARTED, yes);
            assertVisibleHistoryValue(otherCard, DBConstants.KEY.MTOTO_CONFIRMATORY_TEST_DONE, yes);
            assertVisibleHistoryValue(otherCard, DBConstants.KEY.MTOTO_CONFIRMATORY_RESULT, negative);

            if (!negativeScreening) {
                LocalDate confirmationDay = resultDay.plusDays(1);
                MotherMentorChildEidResultEvent.PendingSample confirmation = MotherMentorChildEidResultEvent.pending(db, childId);
                assertTrue(MotherMentorChildEidResultEvent.save(db, confirmation, Map.of(
                        DBConstants.KEY.MTOTO_CONFIRMATORY_TEST_DONE, "yes",
                        DBConstants.KEY.MTOTO_CONFIRMATORY_RESULT, "positive"), confirmationDay));
                interactor.getMemberHistory(childId, activity, reopened::set);
                assertEquals(2, reopened.get().size());
                LinearLayout closedCards = renderHistory(activity, historyContext,
                        new MotherMentorMedicalHistoryActivityFlv(MotherMentorFollowUpType.CHILD_EID, childId),
                        reopened.get().toArray(new Visit[0]));
                assertEquals(3, closedCards.getChildCount());
                View definitive = closedCards.getChildAt(1);
                assertVisibleHistoryValue(definitive, DBConstants.KEY.MOTHERMENTOR_VISIT_DATE,
                        confirmationDay.toString("dd-MM-yyyy"));
                assertVisibleHistoryValue(definitive, DBConstants.KEY.MTOTO_CONFIRMATORY_RESULT, positive);
                View earlier = closedCards.getChildAt(2);
                assertVisibleHistoryValue(earlier, DBConstants.KEY.MOTHERMENTOR_VISIT_DATE, resultDay.toString("dd-MM-yyyy"));
                assertVisibleHistoryValue(earlier, DBConstants.KEY.MTOTO_CONFIRMATORY_RESULT, pendingLabel);
            }
        }
    }

    private int childProfileHistoryCount(String childId) {
        Intent intent = new Intent().putExtra(MotherMentorProfileActivity.EXTRA_FOLLOW_UP_PROFILE, true)
                .putExtra(MotherMentorFollowUpType.EXTRA_FOLLOW_UP_TYPE, MotherMentorFollowUpType.CHILD_EID.getValue());
        MotherMentorProfileActivity profile = Robolectric.buildActivity(MotherMentorProfileActivity.class, intent).get();
        MemberObject member = Mockito.mock(MemberObject.class);
        Mockito.when(member.getBaseEntityId()).thenReturn(childId);
        ReflectionHelpers.setField(profile, "memberObject", member);
        return ReflectionHelpers.<Integer>callInstanceMethod(profile, "getMotherMentorVisitHistoryCount");
    }

    private static net.zetetic.database.sqlcipher.SQLiteDatabase historyDatabase(SQLiteDatabase data) {
        net.zetetic.database.sqlcipher.SQLiteDatabase db =
                Mockito.mock(net.zetetic.database.sqlcipher.SQLiteDatabase.class);
        Mockito.when(db.rawQuery(anyString(), nullable(String[].class))).thenAnswer(
                call -> data.rawQuery(call.getArgument(0), call.getArgument(1)));
        Mockito.when(db.query(anyString(), nullable(String[].class), nullable(String.class),
                nullable(String[].class), nullable(String.class), nullable(String.class),
                nullable(String.class), nullable(String.class))).thenAnswer(call -> data.query(
                        call.getArgument(0), call.getArgument(1), call.getArgument(2), call.getArgument(3),
                        call.getArgument(4), call.getArgument(5), call.getArgument(6), call.getArgument(7)));
        Mockito.doAnswer(call -> { data.execSQL(call.getArgument(0)); return null; }).when(db).execSQL(anyString());
        Mockito.when(db.update(anyString(), any(ContentValues.class), anyString(), any(String[].class))).thenAnswer(
                call -> data.update(call.getArgument(0), call.getArgument(1), call.getArgument(2), call.getArgument(3)));
        Mockito.when(db.delete(anyString(), anyString(), any(String[].class))).thenAnswer(
                call -> data.delete(call.getArgument(0), call.getArgument(1), call.getArgument(2)));
        Mockito.when(db.insertOrThrow(anyString(), isNull(), any(ContentValues.class))).thenAnswer(
                call -> data.insertOrThrow(call.getArgument(0), null, call.getArgument(2)));
        return db;
    }

    private static void enrollChildWithPendingSample(SQLiteDatabase data, String childId, LocalDate day) throws Exception {
        data.execSQL("INSERT INTO ec_mothermentor_enroll_child_eid"
                        + " (base_entity_id, mother_base_entity_id, child_dob, is_closed, hei_number)"
                        + " VALUES (?, '', ?, 0, '')",
                new Object[] {childId, day.toString()});
        JSONArray observations = new JSONArray();
        for (Map.Entry<String, String> answer : Map.of(
                DBConstants.KEY.MTOTO_ENTRY_SOURCE, "direct",
                DBConstants.KEY.MTOTO_ENTRY_TEST, "at_birth",
                DBConstants.KEY.MTOTO_ENTRY_RESULT, "pending",
                DBConstants.KEY.MTOTO_ENTRY_TEST_DATE, day.toString(),
                DBConstants.KEY.CHILD_DOB, day.toString(),
                DBConstants.KEY.MTOTO_RUFAA_STATE, "awaiting_result",
                DBConstants.KEY.MTOTO_RUFAA_TEST, "at_birth").entrySet()) {
            observations.put(new JSONObject().put("fieldCode", answer.getKey())
                    .put("formSubmissionField", answer.getKey())
                    .put("values", new JSONArray().put(answer.getValue())));
        }
        JSONObject enrollment = new JSONObject().put("obs", observations).put("version", 1)
                .put(DBConstants.KEY.EVENT_FORM_SUBMISSION_ID, "enrollment-" + childId)
                .put(DBConstants.KEY.EVENT_DATE_TIMESTAMP, day + "T08:00:00.000+03:00");
        persistHistoryEvent(data, childId, Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLL_CHILD_EID, day, enrollment);
    }

    private static void saveStandaloneResult(net.zetetic.database.sqlcipher.SQLiteDatabase db,
            String childId, LocalDate day, String art, String confirmatoryResult) {
        MotherMentorChildEidResultEvent.PendingSample pending = MotherMentorChildEidResultEvent.pending(db, childId);
        assertNotNull(pending);
        assertTrue(MotherMentorChildEidResultEvent.save(db, pending, Map.of(
                DBConstants.KEY.MTOTO_RECEIVED_RESULT, "positive", DBConstants.KEY.CHILD_ART_STARTED, art,
                DBConstants.KEY.MTOTO_CONFIRMATORY_TEST_DONE, confirmatoryResult.isEmpty() ? "no" : "yes",
                DBConstants.KEY.MTOTO_CONFIRMATORY_RESULT, confirmatoryResult), day));
    }

    private static void persistHistoryEvent(SQLiteDatabase data, String childId, String type, LocalDate day,
            JSONObject event) throws Exception {
        ContentValues row = new ContentValues();
        row.put("baseEntityId", childId);
        row.put("eventType", type);
        row.put("eventDate", day.toString());
        row.put("formSubmissionId", event.getString(DBConstants.KEY.EVENT_FORM_SUBMISSION_ID));
        row.put("json", event.toString());
        data.insertOrThrow("event", null, row);
    }

    private static void assertVisibleHistoryValue(View card, String key, String expected) {
        LinearLayout details = card.findViewById(R.id.visit_details_layout);
        int matches = 0;
        for (int i = 0; i < details.getChildCount(); i++) {
            TextView row = (TextView) details.getChildAt(i);
            if (!key.equals(row.getTag())) continue;
            assertEquals(View.VISIBLE, row.getVisibility());
            assertTrue(key + " expected " + expected + " in " + row.getText(),
                    row.getText().toString().endsWith("\n" + expected + "\n"));
            matches++;
        }
        assertEquals(key, 1, matches);
    }

    @Test
    @Config(qualifiers = "sw")
    public void standaloneResultsAreOrderedWithVisitsAndHaveTheirOwnDatesAndEditLinks() {
        Activity activity = activity();
        LocalDate today = LocalDate.now();
        LocalDate testDate = today.minusDays(4);
        LocalDate screeningReceipt = today.minusDays(3);
        LocalDate confirmationReceipt = today.minusDays(2);
        Visit first = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        first.setDate(testDate.toDate());
        Visit latest = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        latest.setDate(today.toDate());

        Entry screening = result("screening", false, false, testDate, screeningReceipt, today.minusDays(2));
        Entry confirmation = result("confirmation", true, true, testDate, confirmationReceipt, today);
        Mockito.when(screening.getSample().getStage()).thenReturn(Stage.AFTER_WEANING);
        Mockito.when(confirmation.getSample().getStage()).thenReturn(Stage.AFTER_WEANING);
        Mockito.when(confirmation.getRecordedAt()).thenReturn(today.toDateTimeAtStartOfDay().plusHours(1).getMillis());
        MotherMentorMedicalHistoryActivityFlv flavor = new MotherMentorMedicalHistoryActivityFlv(null, "mother") {
            @Override
            List<Entry> motherResultHistory() {
                return Arrays.asList(confirmation, screening);
            }
        };
        LinearLayout cards = renderHistory(activity, flavor, first, latest);
        assertEquals(4, cards.getChildCount());

        View corrected = cards.getChildAt(0);
        TextView title = corrected.findViewById(R.id.type_of_service);
        assertTrue(title.getText().toString().contains("Kipimo cha uthibitisho"));
        assertTrue(title.getText().toString().contains("Miezi 3 baada ya kuacha kunyonya"));
        assertTrue(title.getText().toString().contains("Hasi"));
        assertResultDates(corrected, testDate, today);
        LinearLayout correctedDetails = corrected.findViewById(R.id.visit_details_layout);
        TextView correctedSummary = (TextView) correctedDetails.getChildAt(0);
        assertTrue(correctedSummary.getText().toString().contains("Yamehaririwa"));
        assertEquals(View.VISIBLE, edit(corrected).getVisibility());
        assertTrue(edit(corrected).performClick());
        Intent intent = Shadows.shadowOf(activity).getNextStartedActivity();
        assertEquals(MotherMentorTestResultsActivity.class.getName(), intent.getComponent().getClassName());

        TextView latestNumber = cards.getChildAt(1).findViewWithTag(DBConstants.KEY.VISIT_NUMBER);
        TextView firstNumber = cards.getChildAt(3).findViewWithTag(DBConstants.KEY.VISIT_NUMBER);
        assertTrue(latestNumber.getText().toString().trim().endsWith("2"));
        assertTrue(firstNumber.getText().toString().trim().endsWith("1"));
        View original = cards.getChildAt(2);
        TextView originalTitle = original.findViewById(R.id.type_of_service);
        assertTrue(originalTitle.getText().toString().contains("Chanya"));
        assertResultDates(original, testDate, today.minusDays(2));
        assertEquals(View.GONE, edit(original).getVisibility());
    }

    private Entry result(String id, boolean confirmation, boolean corrected, LocalDate testDate,
            LocalDate receipt, LocalDate recorded) {
        Entry entry = Mockito.mock(Entry.class);
        PendingTest sample = Mockito.mock(PendingTest.class);
        Mockito.when(sample.getStage()).thenReturn(Stage.SIX_WEEKS);
        Mockito.when(sample.isAwaitingConfirmation()).thenReturn(confirmation);
        Mockito.when(sample.getTestDate()).thenReturn(testDate);
        Mockito.when(entry.getId()).thenReturn(id);
        Mockito.when(entry.getSample()).thenReturn(sample);
        Mockito.when(entry.getAnswers()).thenReturn(new Answers(confirmation ? "negative" : "positive", receipt, "", ""));
        Mockito.when(entry.getRecordedDate()).thenReturn(recorded);
        Mockito.when(entry.getRecordedAt()).thenReturn(recorded.toDate().getTime());
        Mockito.when(entry.isCorrected()).thenReturn(corrected);
        return entry;
    }

    private void assertResultDates(View card, LocalDate test, LocalDate recorded) {
        LinearLayout details = card.findViewById(R.id.visit_details_layout);
        String summary = ((TextView) details.getChildAt(0)).getText().toString();
        assertTrue(summary.contains("Tarehe ya Kipimo: " + MotherMentorTestResultsActivity.dateLabel(test)));
        assertFalse(summary.contains("Tarehe majibu yalipopokelewa kituoni"));
        assertTrue(summary.contains("Tarehe ya kurekodi: " + MotherMentorTestResultsActivity.dateLabel(recorded)));
    }

    @Test
    public void onlyLatestVisitCanBeEditedAndRepeatServicesStayInServicesWorkflow() {
        Activity activity = activity();
        Visit first = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        first.setDate(new Date(1_700_000_000_000L));
        first.setProcessed(false);
        Visit latest = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        add(latest, "attendance_type", "repeat", "Repeat");
        add(latest, "follow_up_status", "found", "Found");
        LinearLayout cards = render(activity, null, first, latest);

        assertEquals(2, cards.getChildCount());
        assertEquals(View.VISIBLE, edit(cards.getChildAt(0)).getVisibility());
        assertEquals(View.GONE, edit(cards.getChildAt(1)).getVisibility());
        TextView saved = cards.getChildAt(1).findViewWithTag("visit_completion_state");
        assertTrue(saved.getText().toString()
                .contains(activity.getString(R.string.mothermentor_history_saved)));
        assertTrue(edit(cards.getChildAt(0)).performClick());
        Intent intent = Shadows.shadowOf(activity).getNextStartedActivity();
        assertVisitIntent(intent, MotherMentorVisitActivity.class);
        assertFalse(intent.getBooleanExtra(MotherMentorVisitActivity.EXTRA_FOLLOW_UP_VISIT, true));
        assertTrue(activity.isFinishing());
    }

    @Test
    public void historyHidesExpiredSiblingClosingEditEvenWhenTheMotherIsActive() {
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        visit.setVisitId("sibling-closing");
        org.smartregister.chw.mothermentor.domain.Visit closingEvidence =
                new org.smartregister.chw.mothermentor.domain.Visit();
        try (MockedStatic<MotherMentorChildEidDao> visits = Mockito.mockStatic(MotherMentorChildEidDao.class);
                MockedStatic<MotherMentorMotherChildRepository> children =
                        Mockito.mockStatic(MotherMentorMotherChildRepository.class)) {
            visits.when(() -> MotherMentorChildEidDao.findVisit(Mockito.any(), Mockito.eq("sibling-closing")))
                    .thenReturn(closingEvidence);
            children.when(() -> MotherMentorMotherChildRepository.isEarlierSiblingClosingVisit(
                    Mockito.any(), Mockito.same(closingEvidence), Mockito.any(LocalDate.class))).thenReturn(true);
            Activity activity = activity();
            View edit = edit(render(activity, null, visit).getChildAt(0));
            assertEquals(View.GONE, edit.getVisibility());
            edit.performClick();
            assertNull(Shadows.shadowOf(activity).getNextStartedActivity());
        }
    }

    @Test
    public void explicitFollowUpEventDeterminesEditedWorkflow() {
        try (MockedStatic<MotherMentorPartnerClosureRepository> closure =
                     Mockito.mockStatic(MotherMentorPartnerClosureRepository.class)) {
            closure.when(() -> MotherMentorPartnerClosureRepository.getState(
                    Mockito.any(), Mockito.eq("mother-mentor-client"), Mockito.isNull()))
                    .thenReturn(MotherMentorPartnerClosure.active());
            for (MotherMentorFollowUpType type : MotherMentorFollowUpType.values()) {
                Activity activity = activity();
                Visit visit = visit(type.getEventType());
                add(visit, "follow_up_status", "found", "Found");
                LinearLayout cards = render(activity, MotherMentorFollowUpType.MOTHER_IIT, visit);

                assertEquals(View.VISIBLE, edit(cards.getChildAt(0)).getVisibility());
                assertTrue(edit(cards.getChildAt(0)).performClick());
                Intent intent = Shadows.shadowOf(activity).getNextStartedActivity();
                assertVisitIntent(intent, MotherMentorVisitActivity.class);
                assertTrue(intent.getBooleanExtra(MotherMentorVisitActivity.EXTRA_FOLLOW_UP_VISIT, false));
                assertEquals(type.getValue(),
                        intent.getStringExtra(MotherMentorFollowUpType.EXTRA_FOLLOW_UP_TYPE));
            }
        }
    }

    @Test
    public void closedPartnerHistoryKeepsDetailsAndHidesEditForNativeAndLegacyVisits() {
        try (MockedStatic<MotherMentorPartnerClosureRepository> closure =
                     Mockito.mockStatic(MotherMentorPartnerClosureRepository.class)) {
            closure.when(() -> MotherMentorPartnerClosureRepository.getState(
                    Mockito.any(), Mockito.eq("mother-mentor-client"), Mockito.isNull()))
                    .thenReturn(closedPartner());
            for (String event : Arrays.asList(MotherMentorFollowUpType.PARTNER.getEventType(),
                    Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES)) {
                Activity activity = activity();
                Visit visit = visit(event);
                add(visit, "comments", COMMENTS, COMMENTS);

                LinearLayout cards = render(activity, MotherMentorFollowUpType.PARTNER, visit);

                assertEquals(1, cards.getChildCount());
                assertEquals(View.GONE, edit(cards.getChildAt(0)).getVisibility());
                assertNotNull(cards.getChildAt(0).findViewWithTag("comments"));
                assertFalse(activity.isFinishing());
            }
        }
    }

    @Test
    public void partnerClosureDoesNotBlockNativeIitOrChildHistoryEditing() {
        try (MockedStatic<MotherMentorPartnerClosureRepository> closure =
                     Mockito.mockStatic(MotherMentorPartnerClosureRepository.class)) {
            closure.when(() -> MotherMentorPartnerClosureRepository.getState(
                    Mockito.any(), Mockito.eq("mother-mentor-client"), Mockito.isNull()))
                    .thenReturn(closedPartner());
            for (MotherMentorFollowUpType type : Arrays.asList(
                    MotherMentorFollowUpType.MOTHER_IIT, MotherMentorFollowUpType.CHILD_EID)) {
                Activity activity = activity();
                Visit visit = visit(type.getEventType());
                LinearLayout cards = render(activity, MotherMentorFollowUpType.PARTNER, visit);

                assertEquals(View.VISIBLE, edit(cards.getChildAt(0)).getVisibility());
                assertTrue(edit(cards.getChildAt(0)).performClick());
                Intent intent = Shadows.shadowOf(activity).getNextStartedActivity();
                assertVisitIntent(intent, MotherMentorVisitActivity.class);
                assertEquals(type.getValue(), intent.getStringExtra(
                        MotherMentorFollowUpType.EXTRA_FOLLOW_UP_TYPE));
            }
        }
    }

    @Test
    public void stalePartnerEditAfterClosureKeepsHistoryOpenWithoutLaunchingAVisit() {
        try (MockedStatic<MotherMentorPartnerClosureRepository> closure =
                     Mockito.mockStatic(MotherMentorPartnerClosureRepository.class)) {
            closure.when(() -> MotherMentorPartnerClosureRepository.getState(
                    Mockito.any(), Mockito.eq("mother-mentor-client"), Mockito.isNull()))
                    .thenReturn(MotherMentorPartnerClosure.active(), closedPartner());
            Activity activity = activity();
            Visit visit = visit(MotherMentorFollowUpType.PARTNER.getEventType());
            LinearLayout cards = render(activity, MotherMentorFollowUpType.PARTNER, visit);
            View edit = edit(cards.getChildAt(0));
            assertEquals(View.VISIBLE, edit.getVisibility());

            assertTrue(edit.performClick());

            assertFalse(activity.isFinishing());
            assertNull(Shadows.shadowOf(activity).getNextStartedActivity());
        }
    }

    @Test
    public void relinkKeepsPreviousAndLegacyPartnerVisitsReadOnlyButAllowsTheCurrentLinkage() throws Exception {
        try (MockedStatic<MotherMentorPartnerClosureRepository> closure =
                     Mockito.mockStatic(MotherMentorPartnerClosureRepository.class)) {
            closure.when(() -> MotherMentorPartnerClosureRepository.getState(
                    Mockito.any(), Mockito.eq("mother-mentor-client"), Mockito.isNull()))
                    .thenReturn(MotherMentorPartnerClosure.active());
            partnerContext.when(() -> MotherMentorPartnerFollowUpDao.getContext(
                    Mockito.eq("mother-mentor-client"), Mockito.isNull(), Mockito.any(Date.class)))
                    .thenReturn(context("new-link"));
            for (String linkage : Arrays.asList("old-link", "")) {
                Activity activity = activity();
                Visit visit = partnerVisit(linkage);
                LinearLayout cards = render(activity, MotherMentorFollowUpType.PARTNER, visit);
                assertEquals(View.GONE, edit(cards.getChildAt(0)).getVisibility());
                assertFalse(activity.isFinishing());
            }
            Activity current = activity();
            LinearLayout cards = render(current, MotherMentorFollowUpType.PARTNER, partnerVisit("new-link"));
            assertEquals(View.VISIBLE, edit(cards.getChildAt(0)).getVisibility());
            assertTrue(edit(cards.getChildAt(0)).performClick());
            assertVisitIntent(Shadows.shadowOf(current).getNextStartedActivity(), MotherMentorVisitActivity.class);
        }
    }

    @Test
    public void stalePartnerEditAfterRelinkKeepsThePreviousVisitReadOnly() throws Exception {
        try (MockedStatic<MotherMentorPartnerClosureRepository> closure =
                     Mockito.mockStatic(MotherMentorPartnerClosureRepository.class)) {
            closure.when(() -> MotherMentorPartnerClosureRepository.getState(
                    Mockito.any(), Mockito.eq("mother-mentor-client"), Mockito.isNull()))
                    .thenReturn(MotherMentorPartnerClosure.active());
            partnerContext.when(() -> MotherMentorPartnerFollowUpDao.getContext(
                    Mockito.eq("mother-mentor-client"), Mockito.isNull(), Mockito.any(Date.class)))
                    .thenReturn(context("old-link"), context("new-link"));
            Activity activity = activity();
            LinearLayout cards = render(activity, MotherMentorFollowUpType.PARTNER, partnerVisit("old-link"));
            View edit = edit(cards.getChildAt(0));
            assertEquals(View.VISIBLE, edit.getVisibility());

            assertTrue(edit.performClick());

            assertFalse(activity.isFinishing());
            assertNull(Shadows.shadowOf(activity).getNextStartedActivity());
        }
    }

    private Visit partnerVisit(String linkage) throws Exception {
        Visit visit = visit(MotherMentorFollowUpType.PARTNER.getEventType());
        visit.setJson(new JSONObject().put("obs", new JSONArray().put(new JSONObject()
                .put("fieldCode", DBConstants.KEY.PARTNER_LINKAGE_ID)
                .put("values", new JSONArray().put(linkage)))).toString());
        return visit;
    }

    private MotherMentorPartnerClosure closedPartner() {
        Map<String, String> answers = new HashMap<>();
        answers.put(DBConstants.KEY.PARTNER_FOLLOW_UP_PHASE, "tracing");
        answers.put(DBConstants.KEY.FOLLOW_UP_STATUS, "not_found");
        answers.put(DBConstants.KEY.PARTNER_NOT_FOUND_REASON, "moved");
        return MotherMentorPartnerClosure.active().advance(answers, "2026-11-04");
    }

    @Test
    public void householdAnswersAndContactEventsEditHouseholdServices() {
        for (String event : Arrays.asList(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES,
                Constants.EVENT_TYPE.MOTHERMENTOR_CONTACT_VISIT)) {
            Activity activity = activity();
            Visit visit = visit(event);
            if (Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES.equals(event)) {
                add(visit, "step1:purpose_of_visit", "routine_follow_up", "Routine follow-up");
            }
            LinearLayout cards = render(activity, null, visit);

            assertTrue(edit(cards.getChildAt(0)).performClick());
            assertVisitIntent(Shadows.shadowOf(activity).getNextStartedActivity(),
                    MotherMentorHouseholdVisitActivity.class);
        }
    }

    @Test
    public void partialHouseholdDraftWithZeroMembersStillEditsHouseholdServices() {
        Activity activity = activity();
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        visit.setProcessed(false);
        add(visit, "step2:household_members_found", "0", "0");
        LinearLayout cards = render(activity, null, visit);

        TextView members = cards.getChildAt(0).findViewWithTag("household_members_found");
        assertNotNull(members);
        assertTrue(members.getText().toString().trim().endsWith("\n0"));
        assertEquals(View.VISIBLE, edit(cards.getChildAt(0)).getVisibility());
        assertTrue(edit(cards.getChildAt(0)).performClick());
        assertVisitIntent(Shadows.shadowOf(activity).getNextStartedActivity(),
                MotherMentorHouseholdVisitActivity.class);
    }

    @Test
    public void legacyServicesInFollowUpHistoryRemainReadOnly() {
        Activity activity = activity();
        Visit legacy = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        add(legacy, "follow_up_status", "found", "Found");
        LinearLayout cards = render(activity, MotherMentorFollowUpType.MOTHER_IIT, legacy);

        assertEquals(View.GONE, edit(cards.getChildAt(0)).getVisibility());
    }

    @Test
    public void finalizedLegacyHouseholdCountsRemainReadOnlyAndStaleEditKeepsHistoryOpen() {
        Activity activity = activity();
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        add(visit, "household_members_found", "9", "");
        add(visit, "counselled_male", "3", "");
        add(visit, "counselled_female", "4", "");
        add(visit, "counselled_total", "7", "");
        add(visit, "participants", "[mother, partner]", "");
        LinearLayout cards = render(activity, null, visit);
        assertEquals(View.GONE, edit(cards.getChildAt(0)).getVisibility());
        edit(cards.getChildAt(0)).performClick();
        assertFalse(activity.isFinishing());
        assertNull(Shadows.shadowOf(activity).getNextStartedActivity());
        TextView total = cards.getChildAt(0).findViewWithTag("counselled_total");
        assertNotNull(total);
        assertTrue(total.getText().toString().contains("legacy format"));
        assertTrue(total.getText().toString().contains("7"));
    }

    @Test
    public void roleBasedHouseholdVisitKeepsItsNormalEditPath() {
        Activity activity = activity();
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        add(visit, "household_counselling_schema", "2", "");
        add(visit, "participants", "[mother, partner]", "");
        add(visit, "counselled_total", "2", "");
        LinearLayout cards = render(activity, null, visit);
        assertEquals(View.VISIBLE, edit(cards.getChildAt(0)).getVisibility());
        edit(cards.getChildAt(0)).performClick();
        assertVisitIntent(Shadows.shadowOf(activity).getNextStartedActivity(),
                MotherMentorHouseholdVisitActivity.class);
    }

    private void assertLocalizedServiceHistory(String locale, String oppositeLocale) throws Exception {
        Activity activity = activity();
        Visit visit = visit(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        Map<String, String> expected = new LinkedHashMap<>();
        answer(visit, expected, locale, oppositeLocale, "mothermentor_visit_type",
                "attendance_type", "repeat");
        answer(visit, expected, locale, oppositeLocale, "mothermentor_visit_type",
                "follow_up_status", "found");
        answer(visit, expected, locale, oppositeLocale, "mothermentor_visit_group_linkage",
                "has_been_linked_to_psychosocial_support_group", "yes");
        answer(visit, expected, locale, oppositeLocale, "mothermentor_visit_group_linkage",
                "has_been_linked_to_iga_group", "already_in_group");
        answer(visit, expected, locale, oppositeLocale, "mothermentor_visit_education_provided",
                "education_provided", "yes");
        answer(visit, expected, locale, oppositeLocale, "mothermentor_visit_education_provided",
                "way_education_provided", "personal");
        answer(visit, expected, locale, oppositeLocale, "mothermentor_visit_education_provided",
                "topics_being_provided", "hiv_and_aids", "medication_adherence");
        answer(visit, expected, locale, oppositeLocale, "mothermentor_visit_referal",
                "referral_given", "yes");
        answer(visit, expected, locale, oppositeLocale, "mothermentor_visit_referal",
                "type_of_referral_given", "mental_health", "nutrition");
        add(visit, "next_appointment_date", "2026-11-20", "2026-11-20");
        expected.put("next_appointment_date",
                label(field(locale, "mothermentor_next_visit_date", "next_appointment_date"))
                        + "\n20-11-2026");
        add(visit, "comments", COMMENTS, COMMENTS);
        expected.put("comments", label(field(locale, "mothermentor_visit_comment", "comments"))
                + "\n" + COMMENTS);
        // Internal workflow flags must not leak into the rendered history.
        add(visit, "mothermentor_reporting_version", "2", "Internal version");
        expected.put("visit_number", activity.getString(R.string.mothermentor_history_visit_number)
                + "\n1");
        expected.put("visit_completion_state",
                activity.getString(R.string.mothermentor_history_visit_completion_state) + "\n"
                        + activity.getString(R.string.mothermentor_history_completed));

        LinearLayout cards = render(activity, null, visit);
        LinearLayout details = cards.getChildAt(0).findViewById(R.id.visit_details_layout);
        Map<String, String> actual = new LinkedHashMap<>();
        for (int i = 0; i < details.getChildCount(); i++) {
            TextView row = (TextView) details.getChildAt(i);
            if (row.getVisibility() == View.VISIBLE) {
                actual.put((String) row.getTag(), row.getText().toString().trim());
            }
        }
        assertEquals(new ArrayList<>(expected.keySet()), new ArrayList<>(actual.keySet()));
        assertEquals(expected, actual);
        TextView comment = details.findViewWithTag("comments");
        assertEquals(0, ((Spanned) comment.getText())
                .getSpans(0, comment.length(), BulletSpan.class).length);
        TextView topics = details.findViewWithTag("topics_being_provided");
        assertEquals(2, ((Spanned) topics.getText())
                .getSpans(0, topics.length(), BulletSpan.class).length);
    }

    private void answer(Visit visit, Map<String, String> expected, String locale,
            String oppositeLocale, String form, String key, String... codes) throws Exception {
        JSONObject localField = field(locale, form, key);
        JSONObject oppositeField = field(oppositeLocale, form, key);
        List<String> values = new ArrayList<>();
        for (String code : codes) {
            add(visit, key, code, option(oppositeField, code));
            values.add(option(localField, code));
        }
        expected.put(key, label(localField) + "\n" + String.join("\n", values));
    }

    private JSONObject field(String locale, String form, String key) throws Exception {
        JSONArray fields = MotherMentorTestAssets.form(locale, form + ".json")
                .getJSONObject("step1").getJSONArray("fields");
        for (int i = 0; i < fields.length(); i++) {
            if (key.equals(fields.getJSONObject(i).optString("key"))) return fields.getJSONObject(i);
        }
        throw new AssertionError("Missing packaged form field: " + form + ":" + key);
    }

    private String option(JSONObject field, String code) throws Exception {
        JSONArray options = field.getJSONArray("options");
        for (int i = 0; i < options.length(); i++) {
            JSONObject option = options.getJSONObject(i);
            if (code.equals(option.getString("key"))) return option.getString("text");
        }
        throw new AssertionError("Missing packaged form option: " + code);
    }

    private String label(JSONObject field) {
        return field.optString("label", field.optString("hint"));
    }

    private Visit visit(String event) {
        Visit visit = new Visit();
        visit.setVisitType(event);
        visit.setBaseEntityId("mother-mentor-client");
        visit.setDate(new Date(1_800_000_000_000L));
        visit.setProcessed(true);
        visit.setVisitDetails(new LinkedHashMap<>());
        return visit;
    }

    private void add(Visit visit, String key, String coded, String humanReadable) {
        VisitDetail detail = new VisitDetail();
        detail.setVisitKey(key);
        detail.setDetails(coded);
        detail.setHumanReadable(humanReadable);
        visit.getVisitDetails().computeIfAbsent(key, ignored -> new ArrayList<>()).add(detail);
    }

    private Activity activity() {
        ActivityController<Activity> controller = Robolectric.buildActivity(Activity.class);
        controller.get().setTheme(org.smartregister.family.R.style.FamilyTheme_NoActionBar);
        controllers.add(controller);
        return controller.create().get();
    }

    private LinearLayout render(Activity activity, MotherMentorFollowUpType type, Visit... visits) {
        return renderHistory(activity, new MotherMentorMedicalHistoryActivityFlv(type), visits);
    }

    private LinearLayout renderChildEidHistory(Activity activity, Visit... visits) {
        return renderHistory(activity, new MotherMentorMedicalHistoryActivityFlv(
                MotherMentorFollowUpType.CHILD_EID, "mother-mentor-client"), visits);
    }

    private LinearLayout renderHistory(Activity activity, MotherMentorMedicalHistoryActivityFlv flavor,
            Visit... visits) {
        return renderHistory(activity, activity, flavor, visits);
    }

    private LinearLayout renderHistory(Activity activity, Context context,
            MotherMentorMedicalHistoryActivityFlv flavor, Visit... visits) {
        View view = flavor.bindViews(activity);
        flavor.processViewData(Arrays.asList(visits), context);
        return view.findViewById(org.smartregister.chw.core.R.id.linearLayoutHealthFacilityVisitDetails);
    }

    private View edit(View card) {
        return card.findViewById(R.id.textview_edit);
    }

    private void assertVisitIntent(Intent intent, Class<? extends Activity> destination) {
        assertNotNull(intent);
        assertEquals(destination.getName(), intent.getComponent().getClassName());
        assertEquals("mother-mentor-client",
                intent.getStringExtra(Constants.ACTIVITY_PAYLOAD.BASE_ENTITY_ID));
        assertTrue(intent.getBooleanExtra(Constants.ACTIVITY_PAYLOAD.EDIT_MODE, false));
    }
}
