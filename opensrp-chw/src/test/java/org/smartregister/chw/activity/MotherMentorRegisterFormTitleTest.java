package org.smartregister.chw.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mockStatic;

import android.app.Application;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.Resources;

import com.vijay.jsonwizard.activities.JsonWizardFormActivity;
import com.vijay.jsonwizard.constants.JsonFormConstants;
import com.vijay.jsonwizard.domain.Form;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.smartregister.chw.util.MotherMentorFormWizardUtils;
import org.smartregister.chw.util.MotherMentorTestAssets;
import org.smartregister.family.activity.FamilyWizardFormActivity;
import org.smartregister.family.domain.FamilyMetadata;
import org.smartregister.family.util.JsonFormUtils;
import org.smartregister.family.util.Utils;
import org.smartregister.view.activity.BaseProfileActivity;

import java.util.Locale;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorRegisterFormTitleTest {

    @Test
    public void communityActivityLaunchUsesTheLocalizedFormTitle() throws Exception {
        for (String locale : new String[] {"json.form", "json.form-sw"}) {
            JSONObject form =
                    MotherMentorTestAssets.form(locale, "mothermentor_mobilization_session.json");
            String title = form.getJSONObject("step1").getString("title");

            CapturingRegisterActivity activity = launchForm(form, Locale.ENGLISH);

            assertTrue(launchedFormConfig(activity).isWizard());
            assertEquals(
                    activity.getString(org.smartregister.chw.core.R.string.back),
                    launchedFormConfig(activity).getPreviousLabel());
            assertNull(launchedFormConfig(activity).getName());
            JSONObject launchedJson = launchedJson(activity);
            assertEquals(title, launchedJson.getJSONObject("step1").getString("title"));
            assertEquals(form.toString(), launchedJson.toString());
        }
    }

    @Test
    public void englishPmtctEnrollmentUsesTheServiceTitleAndKeepsTheEncounter() throws Exception {
        assertPmtctWizard("json.form", Locale.ENGLISH, "PMTCT Services Enrolment");
    }

    @Test
    public void kiswahiliPmtctEnrollmentUsesTheServiceTitleAndKeepsTheEncounter() throws Exception {
        assertPmtctWizard("json.form-sw", new Locale("sw"), "Usajili wa huduma za PMTCT");
    }

    private void assertPmtctWizard(String assetDirectory, Locale locale, String expected) throws Exception {
        JSONObject form = MotherMentorTestAssets.form(assetDirectory, "mothermentor_enrollment.json");
        CapturingRegisterActivity activity = launchForm(form, locale);

        assertTrue(launchedFormConfig(activity).isWizard());
        assertEquals(activity.getString(org.smartregister.chw.core.R.string.next),
                launchedFormConfig(activity).getNextLabel());
        assertEquals(expected, launchedFormConfig(activity).getName());
        assertEquals("Mother Mentor Enrollment", launchedJson(activity).getString("encounter_type"));
        assertEquals(activity.preparedFormJson, launchedJson(activity).toString());
    }

    private CapturingRegisterActivity launchForm(JSONObject form, Locale locale) {
        FamilyMetadata metadata =
                new FamilyMetadata(
                        JsonWizardFormActivity.class,
                        FamilyWizardFormActivity.class,
                        BaseProfileActivity.class,
                        "unique_id",
                        false);
        CapturingRegisterActivity activity =
                Robolectric.buildActivity(CapturingRegisterActivity.class, new Intent()).get();
        Application application = RuntimeEnvironment.getApplication();
        Configuration configuration = new Configuration(application.getResources().getConfiguration());
        configuration.setLocale(locale);
        activity.localizedResources = application.createConfigurationContext(configuration).getResources();
        try (MockedStatic<Utils> utils = mockStatic(Utils.class)) {
            utils.when(Utils::metadata).thenReturn(metadata);
            activity.preparedFormJson = MotherMentorFormWizardUtils.getFormIntent(activity, form)
                    .getStringExtra(org.smartregister.family.util.Constants.JSON_FORM_EXTRA.JSON);
            activity.startFormActivity(form);
        }
        assertNotNull(activity.launchedIntent);
        assertEquals(JsonFormUtils.REQUEST_CODE_GET_JSON, activity.launchedRequestCode);
        assertEquals(
                FamilyWizardFormActivity.class.getName(),
                activity.launchedIntent.getComponent().getClassName());
        return activity;
    }

    private Form launchedFormConfig(CapturingRegisterActivity activity) {
        return (Form)
                activity.launchedIntent.getSerializableExtra(JsonFormConstants.JSON_FORM_KEY.FORM);
    }

    private JSONObject launchedJson(CapturingRegisterActivity activity) throws Exception {
        return new JSONObject(
                activity.launchedIntent.getStringExtra(
                        org.smartregister.family.util.Constants.JSON_FORM_EXTRA.JSON));
    }

    public static class CapturingRegisterActivity extends MotherMentorRegisterActivity {
        private Intent launchedIntent;
        private int launchedRequestCode;
        private String preparedFormJson;
        private Resources localizedResources;

        @Override
        public Resources getResources() {
            return localizedResources == null ? super.getResources() : localizedResources;
        }

        @Override
        public void startActivityForResult(Intent intent, int requestCode) {
            launchedIntent = intent;
            launchedRequestCode = requestCode;
        }
    }
}
