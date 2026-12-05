package org.smartregister.chw.activity;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;
import static org.robolectric.Shadows.shadowOf;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import com.vijay.jsonwizard.R;
import com.vijay.jsonwizard.fragments.JsonFormFragment;

import org.joda.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;
import org.smartregister.chw.mothermentor.MotherMentorLibrary;
import org.smartregister.chw.mothermentor.actionhelper.MotherMentorChildEidHeiActionHelper;
import org.smartregister.chw.mothermentor.domain.VisitDetail;
import org.smartregister.chw.mothermentor.model.BaseMotherMentorVisitAction;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherChildRepository;
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils;
import org.smartregister.chw.util.MotherMentorTestAssets;
import org.smartregister.util.FormUtils;
import org.smartregister.util.LangUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorChildEidHeiEditRoundTripTest {
    private static final String HEI_FORM = "mothermentor_child_eid_hei";
    private static final String ART_PREFIX = CHILD_ART_STARTED + "_after_";
    private static final String ART = ART_PREFIX + MAMA_HEI_TEST_RESULT;

    @Test
    public void englishHistoryEditCanResaveAfterNativeHeiReopen() throws Exception {
        assertHistoryEditRoundTrip("en", "Advise the caregiver to take the child to the facility to start treatment (ART).");
    }

    @Test
    public void swahiliHistoryEditCanResaveAfterNativeHeiReopen() throws Exception {
        assertHistoryEditRoundTrip("sw", "Mshauri mlezi ampeleke mtoto kituoni kwa ajili ya kuanzishiwa matibabu (ART).");
    }

    private void assertHistoryEditRoundTrip(String language, String advice) throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        LangUtils.saveLanguage(app, language);
        Context locale = LangUtils.setAppLocale(app, language);
        BaseMotherMentorVisitAction hei = historyHeiAction(language, locale);
        Intent editIntent = new Intent()
                .putExtra(MotherMentorVisitActivity.EXTRA_FOLLOW_UP_VISIT, true)
                .putExtra(MotherMentorFollowUpType.EXTRA_FOLLOW_UP_TYPE, MotherMentorFollowUpType.CHILD_EID.getValue());
        EditVisit visit = Robolectric.buildActivity(EditVisit.class, editIntent).get();
        visit.restoreHistoryAction(hei);

        for (int opening = 1; opening <= 3; opening++) {
            visit.startForm(hei);
            assertEquals(MotherMentorVisitWizardActivity.class.getName(), visit.wizardIntent.getComponent().getClassName());
            JSONObject launch = new JSONObject(visit.wizardIntent.getStringExtra(Constants.JSON_FORM_EXTRA.JSON));
            JSONObject art = MotherMentorMotherChildUtils.field(launch, ART);
            assertTrue(art.getJSONObject("v_required").getBoolean("value"));
            JSONObject prompt = MotherMentorMotherChildUtils.field(launch, ART + "_advice");
            assertEquals("toaster_notes", prompt.getString("type"));
            assertEquals("info", prompt.getString("toaster_type"));
            assertEquals("ui_only", prompt.getString("openmrs_entity"));
            assertFalse(prompt.has("v_required"));
            JSONArray fields = launch.getJSONObject("step1").getJSONArray("fields");
            for (int index = 0; index < fields.length(); index++) {
                if (fields.getJSONObject(index) == art) {
                    assertSame(prompt, fields.getJSONObject(index + 1));
                    break;
                }
            }

            try (ActivityController<MotherMentorVisitWizardActivity> controller =
                         Robolectric.buildActivity(MotherMentorVisitWizardActivity.class, visit.wizardIntent)) {
                MotherMentorVisitWizardActivity wizard = controller.get();
                wizard.setTheme(org.smartregister.family.R.style.FamilyTheme_NoActionBar);
                controller.setup();
                idle(wizard);
                JsonFormFragment page = (JsonFormFragment) wizard.getSupportFragmentManager()
                        .findFragmentById(R.id.container);
                assertNotNull(page);
                View root = page.getView();
                assertEquals("Visible ART questions on opening " + opening, 1,
                        countVisible(root, RadioGroup.class, "native_radio"));
                assertEquals("Visible ART advice on opening " + opening, 1,
                        countVisible(root, View.class, "toaster_notes"));
                View note = findWidget(root, ART + "_advice", null, View.class);
                assertEquals(advice, ((TextView) note.findViewById(R.id.toaster_notes_text)).getText().toString());
                assertChecked(root, ART, "no");
                assertChecked(root, MTOTO_CONFIRMATORY_TEST_DONE, "yes");
                assertChecked(root, MTOTO_CONFIRMATORY_RESULT, "pending");
                if (opening == 3) {
                    assertArtVisibilityFollowsAnswers(wizard, root);
                }

                assertTrue(page.save(false));
                assertTrue("Native Save must finish on opening " + opening, wizard.isFinishing());
                Intent result = shadowOf(wizard).getResultIntent();
                assertNotNull(result);
                assertFalse(result.getBooleanExtra(com.vijay.jsonwizard.constants.JsonFormConstants.SKIP_VALIDATION, true));
                JSONObject serialized = new JSONObject(result.getStringExtra(Constants.JSON_FORM_EXTRA.JSON));
                assertFalse(MotherMentorMotherChildUtils.field(serialized, ART).has("relevance"));
                assertFalse(MotherMentorMotherChildUtils.field(serialized, ART + "_advice").has("relevance"));

                visit.onActivityResult(Constants.REQUEST_CODE_GET_JSON, shadowOf(wizard).getResultCode(), result);
                assertEquals(BaseMotherMentorVisitAction.Status.COMPLETED, hei.getActionStatus());
                Map<String, String> saved = MotherMentorMotherChildUtils.values(new JSONObject(hei.getJsonPayload()));
                assertEquals("no", saved.get(CHILD_ART_STARTED));
                assertEquals("yes", saved.get(MTOTO_CONFIRMATORY_TEST_DONE));
                assertEquals("pending", saved.get(MTOTO_CONFIRMATORY_RESULT));
            }
        }
    }

    private static void assertArtVisibilityFollowsAnswers(MotherMentorVisitWizardActivity wizard, View root) {
        select(wizard, root, ART, "yes");
        assertEquals(1, countVisible(root, RadioGroup.class, "native_radio"));
        assertEquals(0, countVisible(root, View.class, "toaster_notes"));
        select(wizard, root, ART, "no");
        assertEquals(1, countVisible(root, View.class, "toaster_notes"));

        for (String result : new String[] {"negative", "pending"}) {
            select(wizard, root, MAMA_HEI_TEST_RESULT, result);
            assertEquals(0, countVisible(root, RadioGroup.class, "native_radio"));
            assertEquals(0, countVisible(root, View.class, "toaster_notes"));
        }
        select(wizard, root, MAMA_HEI_TEST_RESULT, "positive");
        select(wizard, root, ART, "no");
        select(wizard, root, MTOTO_CONFIRMATORY_TEST_DONE, "yes");
        select(wizard, root, MTOTO_CONFIRMATORY_RESULT, "pending");
    }

    private BaseMotherMentorVisitAction historyHeiAction(String language, Context locale) throws Exception {
        LocalDate day = LocalDate.now();
        MotherMentorMotherChildRepository.State clinical = mock(MotherMentorMotherChildRepository.State.class);
        when(clinical.getChildDob()).thenReturn(day.minusWeeks(6));
        when(clinical.getBreastfeedingStatus()).thenReturn("breastfeeding");
        when(clinical.getSamplingHistory()).thenReturn(Collections.emptyMap());
        MotherMentorChildEidHeiActionHelper helper = new MotherMentorChildEidHeiActionHelper(null, day, "history-visit", null) {
            @Override protected MotherMentorMotherChildRepository.State loadClinicalState() {
                return clinical;
            }
        };

        Map<String, List<VisitDetail>> details = new HashMap<>();
        answer(details, MTOTO_RETURN_FLOW, "1");
        answer(details, MTOTO_RUFAA_STATE_BEFORE, "referred");
        answer(details, MAMA_BREASTFEEDING_STATUS, "breastfeeding");
        answer(details, CHILD_EID_ARRIVED_AT_FACILITY, "yes");
        answer(details, CHILD_EID_FACILITY_ARRIVAL_DATE, day.toString());
        answer(details, CHILD_EID_TEST_TYPE, "six_weeks");
        answer(details, MAMA_HEI_TEST_DONE, "yes");
        answer(details, MAMA_HEI_TEST_DATE, day.toString());
        answer(details, MAMA_HEI_TEST_RESULT, "positive");
        answer(details, CHILD_ART_STARTED, "no");
        answer(details, MTOTO_CONFIRMATORY_TEST_DONE, "yes");
        answer(details, MTOTO_CONFIRMATORY_RESULT, "pending");

        JSONObject asset = MotherMentorTestAssets.form("sw".equals(language) ? "json.form-sw" : "json.form",
                HEI_FORM + ".json");
        FormUtils formUtils = mock(FormUtils.class);
        when(formUtils.getFormJson(HEI_FORM)).thenReturn(asset);
        MotherMentorLibrary library = mock(MotherMentorLibrary.class);
        when(library.getSaveDateFormat()).thenReturn("yyyy-MM-dd");
        when(library.getSourceDateFormat()).thenReturn("dd-MM-yyyy");
        try (MockedStatic<FormUtils> forms = mockStatic(FormUtils.class);
                MockedStatic<MotherMentorLibrary> libraries = mockStatic(MotherMentorLibrary.class)) {
            forms.when(() -> FormUtils.getInstance(locale)).thenReturn(formUtils);
            libraries.when(MotherMentorLibrary::getInstance).thenReturn(library);
            return new BaseMotherMentorVisitAction.Builder(locale, "HEI")
                    .withFormName(HEI_FORM).withDetails(details).withHelper(helper).build();
        }
    }

    private static void answer(Map<String, List<VisitDetail>> details, String key, String answer) {
        VisitDetail detail = new VisitDetail();
        detail.setVisitKey(key);
        detail.setVisitId("history-visit");
        detail.setDetails(answer);
        details.put(key, Collections.singletonList(detail));
    }

    private static void idle(MotherMentorVisitWizardActivity wizard) {
        ShadowLooper.runUiThreadTasks();
        wizard.getSupportFragmentManager().executePendingTransactions();
        ShadowLooper.runUiThreadTasks();
    }

    private static void assertChecked(View root, String key, String option) {
        RadioButton button = findWidget(root, key, option, RadioButton.class);
        assertNotNull(key + "/" + option, button);
        assertTrue(key + "/" + option, button.isChecked());
    }

    private static void select(MotherMentorVisitWizardActivity wizard, View root, String key, String option) {
        RadioButton button = findWidget(root, key, option, RadioButton.class);
        assertNotNull(key + "/" + option, button);
        assertTrue(key + "/" + option, button.isShown());
        if (!button.isChecked()) {
            assertTrue(button.performClick());
            idle(wizard);
        }
        assertTrue(key + "/" + option, button.isChecked());
    }

    private static <T extends View> T findWidget(View view, String key, String option, Class<T> type) {
        if (type.isInstance(view) && key.equals(view.getTag(R.id.key))
                && (option == null || option.equals(view.getTag(R.id.childKey)))) return type.cast(view);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                T found = findWidget(group.getChildAt(i), key, option, type);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static int countVisible(View view, Class<? extends View> type, String widgetType) {
        if (!view.isShown()) return 0;
        Object key = view.getTag(R.id.key);
        int count = type.isInstance(view) && key instanceof String && ((String) key).startsWith(ART_PREFIX)
                && widgetType.equals(view.getTag(R.id.type)) ? 1 : 0;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                count += countVisible(group.getChildAt(i), type, widgetType);
            }
        }
        return count;
    }

    public static class EditVisit extends MotherMentorVisitActivity {
        private Intent wizardIntent;

        void restoreHistoryAction(BaseMotherMentorVisitAction hei) {
            isEditMode = true;
            BaseMotherMentorVisitAction tracing = mock(BaseMotherMentorVisitAction.class);
            when(tracing.getFormName()).thenReturn("mothermentor_child_eid_follow_up_status");
            getMotherMentorVisitActions().put("Tracing", tracing);
            getMotherMentorVisitActions().put(hei.getTitle(), hei);
        }

        @Override public void startActivityForResult(Intent intent, int requestCode) {
            wizardIntent = intent;
        }

        @Override public void redrawVisitUI() {
            // This test opens sections and receives results without laying out the visit list.
        }
    }
}
