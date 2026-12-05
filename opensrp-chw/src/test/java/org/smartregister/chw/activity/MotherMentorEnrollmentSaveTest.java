package org.smartregister.chw.activity;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verifyNoInteractions;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.content.res.Configuration;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.smartregister.chw.mothermentor.contract.MotherMentorRegisterContract;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.mothermentor.util.DBConstants;

import java.util.Locale;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorEnrollmentSaveTest {
    private static final String CLIENT = "synthetic-mother";

    @Test
    public void pmtctSubmissionReachedOutsideTheMenuShowsEnglishRefusal() throws Exception {
        assertPmtctDuplicate(Locale.ENGLISH, "This mother is already enrolled in Mama Kinara services.");
    }

    @Test
    public void pmtctSubmissionReachedOutsideTheMenuShowsSwahiliRefusal() throws Exception {
        assertPmtctDuplicate(new Locale("sw"), "Mama huyu tayari amesajiliwa kwenye huduma za Mama Kinara.");
    }

    @Test
    public void iitSubmissionReachedOutsideTheMenuShowsItsOwnRefusal() throws Exception {
        CapturingRegisterActivity activity = activity();
        try (MockedStatic<MotherMentorDao> enrollment = mockStatic(MotherMentorDao.class)) {
            enrollment.when(() -> MotherMentorDao.isRegisteredForMotherMentorIit(CLIENT)).thenReturn(true);
            submit(activity, Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLL_IIT);
        }

        assertEquals("This mother is already enrolled in Mama IIT services.",
                localizedMessage(activity.message, Locale.ENGLISH));
        verifyNoInteractions(activity.registration);
    }

    private void assertPmtctDuplicate(Locale locale, String expected) throws Exception {
        CapturingRegisterActivity activity = activity();
        try (MockedStatic<MotherMentorDao> enrollment = mockStatic(MotherMentorDao.class)) {
            enrollment.when(() -> MotherMentorDao.isRegisteredForMotherMentor(CLIENT)).thenReturn(true);
            submit(activity, Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLLMENT_FORM);
        }

        assertEquals(expected, localizedMessage(activity.message, locale));
        verifyNoInteractions(activity.registration);
    }

    private String localizedMessage(int message, Locale locale) {
        Application application = RuntimeEnvironment.getApplication();
        Configuration configuration = new Configuration(application.getResources().getConfiguration());
        configuration.setLocale(locale);
        return application.createConfigurationContext(configuration).getString(message);
    }

    private CapturingRegisterActivity activity() {
        return Robolectric.buildActivity(CapturingRegisterActivity.class, new Intent()).get();
    }

    private void submit(CapturingRegisterActivity activity, String encounterType) throws Exception {
        JSONObject form = new JSONObject()
                .put(Constants.ENCOUNTER_TYPE, encounterType)
                .put(DBConstants.KEY.ENTITY_ID, CLIENT);
        Intent result = new Intent().putExtra(Constants.JSON_FORM_EXTRA.JSON, form.toString());
        activity.onActivityResult(Constants.REQUEST_CODE_GET_JSON, Activity.RESULT_OK, result);
    }

    public static class CapturingRegisterActivity extends MotherMentorRegisterActivity {
        private final MotherMentorRegisterContract.Presenter registration =
                mock(MotherMentorRegisterContract.Presenter.class);
        private int message;

        @Override
        public MotherMentorRegisterContract.Presenter presenter() {
            return registration;
        }

        @Override
        public void displayToast(int message) {
            this.message = message;
        }
    }
}
