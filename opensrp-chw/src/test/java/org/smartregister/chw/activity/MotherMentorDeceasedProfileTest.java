package org.smartregister.chw.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.Context;
import android.view.View;
import android.view.MenuItem;
import android.widget.FrameLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.BaseUnitTest;
import org.smartregister.chw.R;
import org.smartregister.chw.util.MarkClientAsDeceasedHelper;
import org.smartregister.util.AppExecutors;
import org.smartregister.util.LangUtils;
import org.robolectric.annotation.Config;
import org.robolectric.android.controller.ActivityController;

import java.text.SimpleDateFormat;
import java.util.Locale;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.chw.mothermentor.domain.MemberObject;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.mothermentor.util.MotherMentorDeceasedVisitUtils;
import org.smartregister.chw.util.MotherMentorDeathPropagation;
import org.joda.time.LocalDate;
import org.robolectric.shadows.ShadowDialog;
import org.smartregister.chw.mothermentor.util.MotherMentorPartnerClosure;

/** A stale profile or saved draft must never restart services after a finalized death. */
public class MotherMentorDeceasedProfileTest extends BaseUnitTest {

    @Test
    public void deceasedMotherCannotStartOrContinueServices() {
        assertDeceasedProfile(new Intent());
    }

    @Test
    public void deceasedFollowUpClientsCannotStartOrContinueServices() {
        for (MotherMentorFollowUpType type : MotherMentorFollowUpType.values()) {
            assertDeceasedProfile(new Intent()
                    .putExtra(MotherMentorProfileActivity.EXTRA_FOLLOW_UP_PROFILE, true)
                    .putExtra(MotherMentorFollowUpType.EXTRA_FOLLOW_UP_TYPE, type.getValue()));
        }
    }

    @Test
    public void finalizedDeathCreatesStandardRemovalWithRecordedDateOnce() throws Exception {
        MotherMentorProfileActivity activity = profile(new Intent());
        ReflectionHelpers.setField(activity, "deathRecordExecutors",
                new AppExecutors(Runnable::run, Runnable::run, Runnable::run));
        java.util.Date recorded = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).parse("2026-10-20");
        try (MockedStatic<MotherMentorDao> dao = Mockito.mockStatic(MotherMentorDao.class);
                MockedStatic<MarkClientAsDeceasedHelper> mortality =
                        Mockito.mockStatic(MarkClientAsDeceasedHelper.class)) {
            dao.when(() -> MotherMentorDao.isClientDeceased("deceased-test-client")).thenReturn(true);
            dao.when(() -> MotherMentorDao.hasRecordedDeath("deceased-test-client"))
                    .thenReturn(false, true);
            dao.when(() -> MotherMentorDao.getClientDeathDate("deceased-test-client"))
                    .thenReturn(recorded);
            activity.applyMotherMentorDeceasedHandling();
            activity.applyMotherMentorDeceasedHandling();

            mortality.verify(() -> MarkClientAsDeceasedHelper.markAsDeceased(activity,
                    "deceased-test-client", null, null, null, null, "20-10-2026"));
            mortality.verifyNoMoreInteractions();
            dao.verify(() -> MotherMentorDao.closeDeceasedClientEnrollments("deceased-test-client"),
                    Mockito.times(2));
        }
    }

    @Test
    public void finalizedChildEidDeathUsesTheStandardChildRemovalPath() throws Exception {
        MotherMentorProfileActivity activity = profile(new Intent()
                .putExtra(MotherMentorProfileActivity.EXTRA_FOLLOW_UP_PROFILE, true)
                .putExtra(MotherMentorFollowUpType.EXTRA_FOLLOW_UP_TYPE,
                        MotherMentorFollowUpType.CHILD_EID.getValue()));
        ReflectionHelpers.setField(activity, "deathRecordExecutors",
                new AppExecutors(Runnable::run, Runnable::run, Runnable::run));
        java.util.Date recorded =
                new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).parse("2026-10-20");
        try (MockedStatic<MotherMentorDao> dao = Mockito.mockStatic(MotherMentorDao.class);
                MockedStatic<MarkClientAsDeceasedHelper> mortality =
                        Mockito.mockStatic(MarkClientAsDeceasedHelper.class)) {
            dao.when(() -> MotherMentorDao.isClientDeceased("deceased-test-client"))
                    .thenReturn(true);
            dao.when(() -> MotherMentorDao.getClientDeathDate("deceased-test-client"))
                    .thenReturn(recorded);
            activity.applyMotherMentorDeceasedHandling();

            mortality.verify(() -> MarkClientAsDeceasedHelper.markChildAsDeceased(activity,
                    "deceased-test-client", null, null, null, null, "20-10-2026"));
            mortality.verifyNoMoreInteractions();
            dao.verify(() -> MotherMentorDao.closeDeceasedClientEnrollments("deceased-test-client"));
        }
    }

    @Test
    public void alreadyRecordedDeathRepairsEnrollmentWithoutAnotherRemoval() {
        MotherMentorProfileActivity activity = profile(new Intent());
        ReflectionHelpers.setField(activity, "deathRecordExecutors",
                new AppExecutors(Runnable::run, Runnable::run, Runnable::run));
        try (MockedStatic<MotherMentorDao> dao = Mockito.mockStatic(MotherMentorDao.class);
                MockedStatic<MarkClientAsDeceasedHelper> mortality =
                        Mockito.mockStatic(MarkClientAsDeceasedHelper.class)) {
            dao.when(() -> MotherMentorDao.isClientDeceased("deceased-test-client")).thenReturn(true);
            dao.when(() -> MotherMentorDao.hasRecordedDeath("deceased-test-client")).thenReturn(true);
            activity.applyMotherMentorDeceasedHandling();
            mortality.verifyNoInteractions();
            dao.verify(() -> MotherMentorDao.closeDeceasedClientEnrollments("deceased-test-client"));
        }
    }

    @Test
    public void unknownLegacyDateDoesNotFabricateDateOfDeath() {
        MotherMentorProfileActivity activity = profile(new Intent());
        ReflectionHelpers.setField(activity, "deathRecordExecutors",
                new AppExecutors(Runnable::run, Runnable::run, Runnable::run));
        try (MockedStatic<MotherMentorDao> dao = Mockito.mockStatic(MotherMentorDao.class);
                MockedStatic<MarkClientAsDeceasedHelper> mortality =
                        Mockito.mockStatic(MarkClientAsDeceasedHelper.class)) {
            dao.when(() -> MotherMentorDao.isClientDeceased("deceased-test-client")).thenReturn(true);
            activity.applyMotherMentorDeceasedHandling();
            mortality.verifyNoInteractions();
            dao.verify(() -> MotherMentorDao.closeDeceasedClientEnrollments("deceased-test-client"),
                    Mockito.never());
        }
    }

    @Test
    @Config(qualifiers = "en")
    public void englishDeathStatusIsShownWithoutHidingHistory() {
        assertStatus("Deceased");
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliDeathStatusIsShownWithoutHidingHistory() {
        assertStatus("Amefariki");
    }

    @Test
    public void menuRequiresDateBeforeOpeningConfirmation() {
        MotherMentorProfileActivity activity = profile(new Intent());
        MenuItem item = Mockito.mock(MenuItem.class);
        Mockito.when(item.getItemId()).thenReturn(R.id.action_remove_member);
        try (MockedStatic<MotherMentorDao> dao = Mockito.mockStatic(MotherMentorDao.class);
                MockedStatic<MotherMentorDeathPropagation> propagation =
                        Mockito.mockStatic(MotherMentorDeathPropagation.class);
                MockedStatic<MotherMentorDeceasedVisitUtils> dates =
                        Mockito.mockStatic(MotherMentorDeceasedVisitUtils.class)) {
            dates.when(() -> MotherMentorDeceasedVisitUtils.earliestDeathDate(
                    Mockito.eq("deceased-test-client"), Mockito.isNull(), Mockito.isNull(), Mockito.any()))
                    .thenReturn(LocalDate.now().minusDays(2));
            dates.when(() -> MotherMentorDeceasedVisitUtils.validDeathDate(
                    Mockito.anyString(), Mockito.any(), Mockito.any())).thenReturn(true);
            assertTrue(activity.onOptionsItemSelected(item));
            DatePickerDialog picker = (DatePickerDialog) ShadowDialog.getLatestDialog();
            assertTrue(picker.isShowing());
            assertEquals(LocalDate.now().toDate().getTime(), picker.getDatePicker().getMaxDate());
            picker.getButton(DatePickerDialog.BUTTON_POSITIVE).performClick();
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            assertTrue(ShadowDialog.getLatestDialog() instanceof androidx.appcompat.app.AlertDialog);
            propagation.verify(() -> MotherMentorDeathPropagation.recordMenuDeath(
                    Mockito.any(), Mockito.anyString(), Mockito.any(), Mockito.anyBoolean()), Mockito.never());
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    @Test
    public void queuedDeathWriteDoesNotRunAfterLogoutOrUnderAnotherUser() {
        for (boolean logout : new boolean[] {true, false}) {
            DeceasedProfileActivity activity = (DeceasedProfileActivity) profile(new Intent());
            java.util.List<Runnable> queued = new java.util.ArrayList<>();
            ReflectionHelpers.setField(activity, "deathRecordExecutors",
                    new AppExecutors(queued::add, Runnable::run, Runnable::run));
            try (MockedStatic<MotherMentorDao> dao = Mockito.mockStatic(MotherMentorDao.class);
                    MockedStatic<MarkClientAsDeceasedHelper> mortality =
                            Mockito.mockStatic(MarkClientAsDeceasedHelper.class)) {
                dao.when(() -> MotherMentorDao.isClientDeceased("deceased-test-client"))
                        .thenReturn(true);
                activity.applyMotherMentorDeceasedHandling();
                assertEquals(1, queued.size());
                if (logout) activity.activeSession = false;
                else activity.providerId = "another-provider";
                queued.get(0).run();
                mortality.verifyNoInteractions();
                dao.verify(() -> MotherMentorDao.hasRecordedDeath("deceased-test-client"), Mockito.never());
                dao.verify(() -> MotherMentorDao.closeDeceasedClientEnrollments("deceased-test-client"), Mockito.never());
            }
        }
    }

    @Test
    public void queuedDeathWriteSurvivesFinishingTheProfile() throws Exception {
        assertQueuedDeathSurvivesProfileClosure(false);
    }

    @Test
    public void queuedDeathWriteSurvivesDestroyingTheProfile() throws Exception {
        assertQueuedDeathSurvivesProfileClosure(true);
    }

    private void assertQueuedDeathSurvivesProfileClosure(boolean destroy) throws Exception {
        ActivityController<QueuedDeathProfileActivity> controller =
                Robolectric.buildActivity(QueuedDeathProfileActivity.class);
        QueuedDeathProfileActivity activity = controller.get();
        activity.setTheme(R.style.ChwTheme);
        controller.create();
        MemberObject member = new MemberObject();
        member.setBaseEntityId("deceased-test-client");
        ReflectionHelpers.setField(activity, "memberObject", member);
        java.util.List<Runnable> queued = new java.util.ArrayList<>();
        ReflectionHelpers.setField(activity, "deathRecordExecutors",
                new AppExecutors(queued::add, Runnable::run, Runnable::run));
        java.util.Date recorded =
                new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).parse("2026-10-20");
        try (MockedStatic<MotherMentorDao> dao = Mockito.mockStatic(MotherMentorDao.class);
                MockedStatic<MarkClientAsDeceasedHelper> mortality =
                        Mockito.mockStatic(MarkClientAsDeceasedHelper.class)) {
            dao.when(() -> MotherMentorDao.isClientDeceased("deceased-test-client"))
                    .thenReturn(true);
            dao.when(() -> MotherMentorDao.getClientDeathDate("deceased-test-client"))
                    .thenReturn(recorded);
            activity.applyMotherMentorDeceasedHandling();
            assertEquals(1, queued.size());
            if (destroy) {
                controller.destroy();
                assertTrue(activity.isDestroyed());
            } else {
                activity.finish();
                assertTrue(activity.isFinishing());
            }
            assertFalse(activity.session.IsUserLoggedOut());
            queued.get(0).run();

            mortality.verify(() -> MarkClientAsDeceasedHelper.markAsDeceased(activity,
                    "deceased-test-client", null, null, null, null, "20-10-2026"));
            dao.verify(() -> MotherMentorDao.closeDeceasedClientEnrollments("deceased-test-client"));
        }
    }

    private void assertStatus(String expected) {
        Context context = RuntimeEnvironment.getApplication();
        String originalLanguage = LangUtils.getLanguage(context);
        try (MockedStatic<MotherMentorDao> dao = Mockito.mockStatic(MotherMentorDao.class)) {
            dao.when(() -> MotherMentorDao.getClientDeathDate("deceased-test-client")).thenReturn(null);
            LangUtils.saveLanguage(context, "Amefariki".equals(expected) ? "sw" : "en");
            MotherMentorProfileActivity activity = profile(new Intent());
            FrameLayout layout = new FrameLayout(activity);
            TextView status = new TextView(activity);
            status.setId(org.smartregister.chw.mothermentor.R.id.family_mothermentor_head);
            layout.addView(status);
            activity.setContentView(layout);
            activity.updateDeceasedClientStatusTag(true);
            assertEquals(expected, status.getText().toString());
            assertEquals(View.VISIBLE, status.getVisibility());
            activity.updateDeceasedClientStatusTag(false);
            assertEquals(View.GONE, status.getVisibility());
        } finally {
            LangUtils.saveLanguage(context, originalLanguage);
        }
    }

    private MotherMentorProfileActivity profile(Intent intent) {
        MotherMentorProfileActivity activity =
                Robolectric.buildActivity(DeceasedProfileActivity.class, intent).get();
        activity.setTheme(R.style.ChwTheme);
        MemberObject member = new MemberObject();
        member.setBaseEntityId("deceased-test-client");
        member.setFamilyBaseEntityId("test-household");
        ReflectionHelpers.setField(activity, "memberObject", member);
        return activity;
    }

    private void assertDeceasedProfile(Intent intent) {
        MotherMentorProfileActivity activity = profile(intent);
        TextView record = new TextView(activity);
        TextView process = new TextView(activity);
        RelativeLayout draft = new RelativeLayout(activity);
        RelativeLayout inheritedDraft = new RelativeLayout(activity);
        TextView edit = new TextView(activity);
        ReflectionHelpers.setField(activity, "visitInProgress", inheritedDraft);
        ReflectionHelpers.setField(activity, "textViewVisitDoneEdit", edit);
        ReflectionHelpers.setField(activity, "textViewRecordMotherMentor", record);
        ReflectionHelpers.setField(activity, "manualProcessVisit", process);
        ReflectionHelpers.setField(activity, "mothermentorServiceInProgress", draft);
        ReflectionHelpers.setField(activity, "rlLastVisit", new RelativeLayout(activity));

        try (MockedStatic<MotherMentorDao> dao = Mockito.mockStatic(MotherMentorDao.class)) {
            dao.when(() -> MotherMentorDao.isClientDeceased("deceased-test-client"))
                    .thenReturn(true);
            activity.setupButtons();

            assertEquals(View.GONE, record.getVisibility());
            assertEquals(View.GONE, process.getVisibility());
            assertEquals(View.GONE, draft.getVisibility());
            assertEquals(View.GONE, inheritedDraft.getVisibility());
            assertEquals(View.GONE, edit.getVisibility());
            activity.openRecordClientVisit();
            activity.continueService();
            activity.continueContactVisit();
            assertNull(Shadows.shadowOf(activity).getNextStartedActivityForResult());
        }
    }

    public static class QueuedDeathProfileActivity extends MotherMentorProfileActivity {
        final org.smartregister.Context session = Mockito.mock(org.smartregister.Context.class);

        @Override
        protected void onCreation() {
            // Initialize the real Activity lifecycle without unrelated profile/database views.
        }

        @Override
        public org.smartregister.Context context() {
            return session;
        }

        @Override
        protected String getDeathRecordProviderId() {
            return "initiating-provider";
        }
    }

    public static class DeceasedProfileActivity extends MotherMentorProfileActivity {
        @Override
        protected boolean isLinkedFollowUpCardClosed() {
            // These availability/death fixtures use an open enrollment. Real closure mapping
            // and stale linked-card guards are covered by the repository and closure UI tests.
            return false;
        }

        @Override
        protected boolean isMotherCardClosed() {
            // Isolate the established shared-death controls from the managed closure projection.
            return false;
        }

        @Override
        protected MotherMentorPartnerClosure loadPartnerClosure() {
            // Closure replay is covered separately; these tests isolate shared death handling.
            return MotherMentorPartnerClosure.active();
        }

        boolean activeSession = true;
        String providerId = "initiating-provider";

        @Override
        protected boolean isDeathRecordSessionActive() {
            return activeSession;
        }

        @Override
        protected String getDeathRecordProviderId() {
            return providerId;
        }

        @Override
        public void refreshMedicalHistory(boolean hasHistory) {
            // This test checks the service controls; history is covered independently.
        }
    }
}
