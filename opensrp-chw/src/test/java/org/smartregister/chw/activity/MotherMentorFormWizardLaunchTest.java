package org.smartregister.chw.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;

import com.vijay.jsonwizard.activities.JsonWizardFormActivity;
import com.vijay.jsonwizard.constants.JsonFormConstants;
import com.vijay.jsonwizard.domain.Form;

import org.joda.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.AllConstants;
import org.smartregister.chw.core.utils.FormUtils;
import org.smartregister.chw.mothermentor.util.DBConstants;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidDirectEnrollment;
import org.smartregister.chw.mothermentor.util.MotherMentorDeliveryChildren;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils;
import org.smartregister.chw.repository.MotherMentorChildEidRepository;
import org.smartregister.chw.repository.MotherMentorPartnerRepository;
import org.smartregister.chw.util.MotherMentorChildEidFormUtils;
import org.smartregister.chw.util.MotherMentorFormWizardUtils;
import org.smartregister.chw.util.MotherMentorPartnerFormUtils;
import org.smartregister.chw.util.MotherMentorTestAssets;
import org.smartregister.family.activity.FamilyWizardFormActivity;
import org.smartregister.family.domain.FamilyMetadata;
import org.smartregister.family.util.AppExecutors;
import org.smartregister.family.util.Constants;
import org.smartregister.family.util.JsonFormUtils;
import org.smartregister.family.util.Utils;
import org.smartregister.repository.AllSharedPreferences;
import org.smartregister.util.LangUtils;
import org.smartregister.view.activity.BaseProfileActivity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Exercises actual form launch methods without adding a manifest-only test activity. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorFormWizardLaunchTest {
    private MockedStatic<Utils> metadata;

    @Before
    public void setUp() {
        FamilyMetadata family =
                new FamilyMetadata(
                        JsonWizardFormActivity.class,
                        FamilyWizardFormActivity.class,
                        BaseProfileActivity.class,
                        "unique_id",
                        false);
        metadata = mockStatic(Utils.class);
        metadata.when(Utils::metadata).thenReturn(family);
    }

    @After
    public void tearDown() {
        if (metadata != null) metadata.close();
        LangUtils.saveLanguage(RuntimeEnvironment.getApplication(), "en");
    }

    @Test
    public void serviceAndAllFollowUpFormsLaunchWithLocalizedWizardNavigation() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            language(language);
            CapturingVisitActivity activity =
                    Robolectric.buildActivity(CapturingVisitActivity.class, new Intent()).get();
            for (String name :
                    new String[] {
                        "mothermentor_visit_type",
                        "mothermentor_follow_up_status",
                        "mothermentor_partner_follow_up_status",
                        "mothermentor_child_eid_test_type",
                        "mothermentor_child_eid_hei"
                    }) {
                JSONObject form = asset(language, name);

                activity.startFormActivity(form);

                assertTrue(config(activity.launch.intent).isWizard());
                assertFalse(
                        activity.launch.intent.getBooleanExtra(
                                Constants.WizardFormActivity.EnableOnCloseDialog, true));
                assertLaunch(activity, activity.launch, form);
            }
        }
    }

    @Test
    public void householdActionsLaunchWithLocalizedWizardNavigation() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            language(language);
            CapturingHouseholdActivity activity =
                    Robolectric.buildActivity(CapturingHouseholdActivity.class, new Intent()).get();
            JSONObject form = asset(language, "mothermentor_household_visit_purpose");

            activity.startFormActivity(form);

            assertTrue(config(activity.launch.intent).isWizard());
            assertFalse(
                    activity.launch.intent.getBooleanExtra(
                            Constants.WizardFormActivity.EnableOnCloseDialog, true));
            assertLaunch(activity, activity.launch, form);
        }
    }

    @Test
    public void newPartnerRegistrationKeepsExtrasAndUsesWizard() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            language(language);
            CapturingPartnerActivity activity =
                    Robolectric.buildActivity(CapturingPartnerActivity.class, new Intent()).get();
            JSONObject form = asset(language, "all_clients_registration_form");
            HashMap<String, String> extras = new HashMap<>();
            extras.put("registration_context", "mother-mentor-partner");

            activity.startFormActivity(form, extras);

            assertTrue(config(activity.launch.intent).isWizard());
            assertEquals(
                    "mother-mentor-partner",
                    activity.launch.intent.getStringExtra("registration_context"));
            assertLaunch(activity, activity.launch, form);
        }
    }

    @Test
    public void newChildRegistrationKeepsExtrasAndUsesWizard() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            language(language);
            CapturingChildActivity activity =
                    Robolectric.buildActivity(CapturingChildActivity.class, new Intent()).get();
            injectSelection(activity, mock(MotherMentorChildEidRepository.class));
            JSONObject form = asset(language, "all_clients_registration_form");
            HashMap<String, String> extras = new HashMap<>();
            extras.put("registration_context", "mother-mentor-child");

            activity.startFormActivity(form, extras);

            assertTrue(config(activity.launch.intent).isWizard());
            assertEquals(
                    "mother-mentor-child",
                    activity.launch.intent.getStringExtra("registration_context"));
            assertLaunch(activity, activity.launch, form);
        }
    }

    @Test
    public void existingPartnerLinkKeepsPreparedIdentityAndStepsInBothLanguages() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            language(language);
            CapturingPartnerActivity activity =
                    Robolectric.buildActivity(CapturingPartnerActivity.class, new Intent()).get();
            JSONObject form = asset(language, MotherMentorPartnerFormUtils.FORM);
            MotherMentorPartnerRepository repository = mock(MotherMentorPartnerRepository.class);
            when(repository.prepareForm(any(JSONObject.class), eq("mother"), eq("partner")))
                    .thenAnswer(
                            call -> {
                                MotherMentorPartnerFormUtils.bindIdentity(
                                        form, person("mother"), person("partner"));
                                return form;
                            });
            injectSelection(activity, repository);

            try (SelectionFormFixture fixture = new SelectionFormFixture(form)) {
                ReflectionHelpers.callInstanceMethod(
                        activity,
                        "openPartnerForm",
                        ReflectionHelpers.ClassParameter.from(String.class, "partner"));
            }

            assertNotNull(activity.launch.intent);
            assertTrue(config(activity.launch.intent).isWizard());
            assertEquals("partner", launchedJson(activity.launch).getString("entity_id"));
            assertEquals(
                    "mother",
                    com.vijay.jsonwizard.utils.FormUtils.getFieldFromForm(
                                    launchedJson(activity.launch), "mother_base_entity_id")
                            .getString("value"));
            assertLaunch(activity, activity.launch, form);
        }
    }

    @Test
    public void existingChildLinkKeepsPreparedIdentityAndStepsInBothLanguages() throws Exception {
        assertChildLinkLaunch("en", "Female", "Female");
        assertChildLinkLaunch("en", "Male", "Male");
        assertChildLinkLaunch("sw", "Female", "Wa kike");
        assertChildLinkLaunch("sw", "Male", "Wa kiume");
    }

    @Test
    public void independentChildEnrollmentUsesTheMotherMentorWizardInBothLanguages() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            language(language);
            CapturingChildActivity activity =
                    Robolectric.buildActivity(CapturingChildActivity.class, new Intent()).get();
            Map<String, String> child = person("child");
            child.put("dob", LocalDate.now().minusMonths(14).toString());
            JSONObject form = MotherMentorChildEidDirectEnrollment.prepareForm(activity,
                    asset(language, MotherMentorChildEidFormUtils.FORM), child, "Test household");
            ReflectionHelpers.setField(activity, "directChildId", "child");

            ReflectionHelpers.callInstanceMethod(activity, "launchEnrollmentForm",
                    ReflectionHelpers.ClassParameter.from(JSONObject.class, form));

            assertEquals(MotherMentorVisitWizardActivity.class.getName(),
                    activity.launch.intent.getComponent().getClassName());
            assertEquals("child", launchedJson(activity.launch).getString("entity_id"));
            assertEquals(form.toString(), launchedJson(activity.launch).toString());
            assertEquals(JsonFormUtils.REQUEST_CODE_GET_JSON, activity.launch.requestCode);
            assertTrue(config(activity.launch.intent).isWizard());
            assertNavigation(activity, config(activity.launch.intent));
        }
    }

    private void assertChildLinkLaunch(String language, String gender, String expectedSex)
            throws Exception {
        language(language);
        CapturingChildActivity activity =
                Robolectric.buildActivity(CapturingChildActivity.class, new Intent()).get();
        JSONObject form = asset(language, MotherMentorChildEidFormUtils.FORM);
        MotherMentorChildEidRepository repository = mock(MotherMentorChildEidRepository.class);
        Map<String, String> child = person("child");
        child.put("gender", gender);
        child.put("dob", "2026-08-14T23:30:00-05:00");
        when(repository.prepareForm(any(JSONObject.class), eq("mother"), eq("child")))
                .thenAnswer(
                        call -> {
                            MotherMentorChildEidFormUtils.bindIdentity(form, person("mother"), child);
                            return form;
                        });
        injectSelection(activity, repository);

        try (SelectionFormFixture fixture = new SelectionFormFixture(form)) {
            ReflectionHelpers.callInstanceMethod(
                    activity,
                    "openChildForm",
                    ReflectionHelpers.ClassParameter.from(String.class, "child"));
        }

        assertNotNull(activity.launch.intent);
        assertTrue(config(activity.launch.intent).isWizard());
        JSONObject launched = launchedJson(activity.launch);
        assertEquals("child", launched.getString("entity_id"));
        assertEquals(
                "mother",
                com.vijay.jsonwizard.utils.FormUtils.getFieldFromForm(launched, "mother_base_entity_id")
                        .getString("value"));
        JSONObject sex = com.vijay.jsonwizard.utils.FormUtils.getFieldFromForm(launched, "child_sex");
        assertEquals(expectedSex, sex.getString("value"));
        assertTrue(sex.getBoolean("read_only"));
        assertFalse(sex.has("editable"));
        JSONObject dob = com.vijay.jsonwizard.utils.FormUtils.getFieldFromForm(launched, "child_dob");
        assertEquals("14-08-2026", dob.getString("value"));
        assertTrue(dob.getBoolean("read_only"));
        assertLaunch(activity, activity.launch, form);
    }

    @Test
    public void profileFormsUseWizardInsteadOfTheInheritedNonWizardIntent() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            language(language);
            CapturingProfileActivity activity =
                    Robolectric.buildActivity(CapturingProfileActivity.class, new Intent()).get();
            JSONObject form = asset(language, "mothermentor_enroll_iit");

            activity.startFormActivity(form);

            assertTrue(config(activity.launch.intent).isWizard());
            assertLaunch(activity, activity.launch, form);
        }
    }

    @Test
    public void configuringExistingIntentRetainsNameExtrasAndAllFormSteps() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            Context context = language(language);
            JSONObject form = asset(language, "mothermentor_enrollment");
            Form previous = new Form();
            previous.setName("Preserved registration title");
            previous.setWizard(false);
            Intent intent = new Intent(context, FamilyWizardFormActivity.class);
            intent.putExtra(Constants.JSON_FORM_EXTRA.JSON, form.toString());
            intent.putExtra(JsonFormConstants.JSON_FORM_KEY.FORM, previous);
            intent.putExtra("selected_client", "mother");

            Intent configured = MotherMentorFormWizardUtils.configureIntent(context, intent);

            assertSame(intent, configured);
            assertTrue(config(configured).isWizard());
            assertEquals("Preserved registration title", config(configured).getName());
            assertEquals("mother", configured.getStringExtra("selected_client"));
            assertEquals(
                    form.toString(), configured.getStringExtra(Constants.JSON_FORM_EXTRA.JSON));
            assertNavigation(context, config(configured));
        }
    }

    private Context language(String language) {
        LangUtils.saveLanguage(RuntimeEnvironment.getApplication(), language);
        return LangUtils.setAppLocale(RuntimeEnvironment.getApplication(), language);
    }

    private JSONObject asset(String language, String name) throws Exception {
        return MotherMentorTestAssets.form(
                "sw".equals(language) ? "json.form-sw" : "json.form", name + ".json");
    }

    private void assertLaunch(Context context, Launch launch, JSONObject form) throws Exception {
        assertNotNull(launch.intent);
        assertEquals(JsonFormUtils.REQUEST_CODE_GET_JSON, launch.requestCode);
        String encounterType = form.optString("encounter_type");
        Map<String, String> values = MotherMentorMotherChildUtils.values(form);
        boolean childAssessment = "Mother Mentor Visit Type".equals(encounterType)
                && (MotherMentorDeliveryChildren.hasSections(values)
                        || MotherMentorMotherChildUtils.field(form, DBConstants.KEY.MAMA_CHILD_STATUS) != null);
        childAssessment = childAssessment || "Mother Mentor Child EID HEI".equals(encounterType)
                && "3".equals(values.get(DBConstants.KEY.CHILD_EID_FOLLOW_UP_SCHEMA));
        assertEquals(encounterType, (childAssessment ? MotherMentorVisitWizardActivity.class
                : FamilyWizardFormActivity.class).getName(), launch.intent.getComponent().getClassName());
        JSONObject launched = launchedJson(launch);
        for (Iterator<String> steps = form.keys(); steps.hasNext(); ) {
            String stepName = steps.next();
            if (!stepName.startsWith("step")) continue;
            JSONArray sourceFields = form.getJSONObject(stepName).getJSONArray("fields");
            JSONArray launchedFields = launched.getJSONObject(stepName).getJSONArray("fields");
            for (int i = 0; i < sourceFields.length(); i++) {
                JSONObject sourceField = sourceFields.getJSONObject(i);
                JSONObject launchedField = launchedFields.getJSONObject(i);
                if (!sourceField.has("v_max_length")) launchedField.remove("v_max_length");
            }
        }
        assertEquals(form.toString(), launched.toString());
        assertNavigation(context, config(launch.intent));
    }

    private void assertNavigation(Context context, Form form) {
        assertFalse(form.isHidePreviousButton());
        assertFalse(form.isHidePreviousIcon());
        assertEquals(
                context.getString(org.smartregister.chw.core.R.string.next), form.getNextLabel());
        assertEquals(
                context.getString(org.smartregister.chw.core.R.string.back),
                form.getPreviousLabel());
        assertEquals(
                context.getString(org.smartregister.chw.core.R.string.save), form.getSaveLabel());
        assertEquals(
                org.smartregister.chw.core.R.color.family_navigation,
                form.getNavigationBackground());
        assertEquals(
                org.smartregister.chw.core.R.mipmap.ic_cross_white, form.getHomeAsUpIndicator());
    }

    private Form config(Intent intent) {
        return (Form) intent.getSerializableExtra(JsonFormConstants.JSON_FORM_KEY.FORM);
    }

    private JSONObject launchedJson(Launch launch) throws Exception {
        return new JSONObject(launch.intent.getStringExtra(Constants.JSON_FORM_EXTRA.JSON));
    }

    private void injectSelection(Activity activity, Object repository) {
        ReflectionHelpers.setField(activity, "repository", repository);
        ReflectionHelpers.setField(activity, "motherId", "mother");
        ReflectionHelpers.setField(
                activity,
                "executors",
                new AppExecutors(Runnable::run, Runnable::run, Runnable::run));
    }

    private Map<String, String> person(String id) {
        Map<String, String> values = new HashMap<>();
        values.put("base_entity_id", id);
        values.put("relational_id", "family");
        values.put("first_name", id);
        return values;
    }

    private static class SelectionFormFixture implements AutoCloseable {
        private final MockedStatic<FormUtils> forms = mockStatic(FormUtils.class);
        private final MockedStatic<org.smartregister.util.Utils> preferences =
                mockStatic(org.smartregister.util.Utils.class);

        SelectionFormFixture(JSONObject form) throws Exception {
            org.smartregister.util.FormUtils formUtils =
                    mock(org.smartregister.util.FormUtils.class);
            forms.when(FormUtils::getFormUtils).thenReturn(formUtils);
            when(formUtils.getFormJson(anyString())).thenReturn(form);
            AllSharedPreferences sharedPreferences = mock(AllSharedPreferences.class);
            when(sharedPreferences.getPreference(AllConstants.CURRENT_LOCATION_ID))
                    .thenReturn("test-location");
            preferences.when(org.smartregister.util.Utils::getAllSharedPreferences)
                    .thenReturn(sharedPreferences);
        }

        @Override
        public void close() {
            preferences.close();
            forms.close();
        }
    }

    private static class Launch {
        private Intent intent;
        private int requestCode;

        void capture(Intent intent, int requestCode) {
            this.intent = intent;
            this.requestCode = requestCode;
        }
    }

    public static class CapturingVisitActivity extends MotherMentorVisitActivity {
        final Launch launch = new Launch();

        @Override
        public void startActivityForResult(Intent intent, int requestCode) {
            launch.capture(intent, requestCode);
        }
    }

    public static class CapturingHouseholdActivity extends MotherMentorHouseholdVisitActivity {
        final Launch launch = new Launch();

        @Override
        public void startActivityForResult(Intent intent, int requestCode) {
            launch.capture(intent, requestCode);
        }
    }

    public static class CapturingPartnerActivity extends MotherMentorPartnerRegisterActivity {
        final Launch launch = new Launch();

        @Override
        public void startActivityForResult(Intent intent, int requestCode) {
            launch.capture(intent, requestCode);
        }

        @Override
        public void showProgressDialog(int title) {
            // Selection executors run synchronously; no progress window is needed.
        }

        @Override
        public void hideProgressDialog() {
            // No progress window is created by this capturing activity.
        }
    }

    public static class CapturingChildActivity extends MotherMentorChildEidRegisterActivity {
        final Launch launch = new Launch();

        @Override
        public void startActivityForResult(Intent intent, int requestCode) {
            launch.capture(intent, requestCode);
        }

        @Override
        public void showProgressDialog(int title) {
            // Selection executors run synchronously; no progress window is needed.
        }

        @Override
        public void hideProgressDialog() {
            // No progress window is created by this capturing activity.
        }
    }

    public static class CapturingProfileActivity extends MotherMentorProfileActivity {
        final Launch launch = new Launch();

        @Override
        public void startActivityForResult(Intent intent, int requestCode) {
            launch.capture(intent, requestCode);
        }
    }
}
