package org.smartregister.chw.activity;

import android.app.Application;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;

import androidx.appcompat.view.ContextThemeWrapper;

import com.vijay.jsonwizard.constants.JsonFormConstants;
import com.vijay.jsonwizard.widgets.MaskEditTextFactory;

import org.joda.time.LocalDate;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidDirectEnrollment;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils;
import org.smartregister.chw.util.MotherMentorFormWizardUtils;

import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

import io.github.softmedtanzania.MaskedEditText;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = {28, 31}, manifest = Config.NONE)
public class MotherMentorDirectHeiInputTest {
    private static final String STANDARD_KEY = "direct_enrollment_hei_standard";
    private static final String NM_KEY = "direct_enrollment_hei_nm";
    private static final String STANDARD_MASK = "##-##-####-######-C##";
    private static final String NM_MASK = "##-##-####-NM####-C##";
    private static final String STANDARD = "01-02-0300-000201-C01";
    private static final String NM = "01-02-0300-NM0001-C01";
    private static final String STANDARD_HINT = "00-00-0000-000000-C00";
    private static final String NM_HINT = "00-00-0000-NM0000-C00";
    private static final String CTC_KNOWN = "direct_enrollment_mother_ctc_known";

    private final MotherMentorVisitWizardActivity wizard =
            Robolectric.buildActivity(MotherMentorVisitWizardActivity.class).get();

    @Test
    public void standardInputRejectsWrongAndOverlongPastesAndAcceptsCanonicalPaste() {
        MaskedEditText input = register(STANDARD_KEY, STANDARD_MASK, 16);
        assertPastes(input, STANDARD, NM, "01-02-0300-000201-C012", STANDARD_HINT);
    }

    @Test
    public void nmInputRejectsWrongAndOverlongPastesAndAcceptsCanonicalPaste() {
        MaskedEditText input = register(NM_KEY, NM_MASK, 14);
        assertPastes(input, NM, STANDARD, "01-02-0300-NM0001-C012", NM_HINT);
    }

    @Test
    public void nativeDigitEntryAndClearingRestoreBothTintedHints() {
        MaskedEditText standard = register(STANDARD_KEY, STANDARD_MASK, 16);
        MaskedEditText nm = register(NM_KEY, NM_MASK, 14);
        assertDigitEntry(standard, "0102030000020101", STANDARD, STANDARD_HINT);
        assertDigitEntry(nm, "01020300000101", NM, NM_HINT);
    }

    @Test
    public void otherMaskedFieldsRetainTheirNativeHintAndFilters() {
        MaskedEditText input = newInput("hei_number", STANDARD_MASK, 16);
        int originalHint = input.getCurrentHintTextColor();
        int filterCount = input.getFilters().length;
        wizard.addFormDataView(input);
        assertEquals(originalHint, input.getCurrentHintTextColor());
        assertEquals(filterCount, input.getFilters().length);
    }

    @Test
    public void directWizardDiscardsPartialValuesOnEverySwitch() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        Map<String, String> child = new LinkedHashMap<>();
        child.put(BASE_ENTITY_ID, "synthetic-child");
        child.put(RELATIONAL_ID, "synthetic-household");
        child.put(FIRST_NAME, "Test Child");
        child.put(DOB, LocalDate.now().minusWeeks(10).toString());
        JSONObject form;
        try (InputStream stream = context.getAssets().open("json.form/mothermentor_enroll_child_eid.json");
                Scanner scanner = new Scanner(stream, "UTF-8").useDelimiter("\\A")) {
            form = new JSONObject(scanner.next());
        }
        MotherMentorChildEidDirectEnrollment.prepareForm(context, form, child, "Test household");
        String savedDraft;
        try (ActivityController<MotherMentorVisitWizardActivity> controller =
                     openDirectWizard(context, form.toString())) {
            MotherMentorVisitWizardActivity activity = controller.get();
            View root = activity.findViewById(com.vijay.jsonwizard.R.id.container);
            clickRadio(activity, root, HEI_REGISTERED, "yes");
            clickRadio(activity, root, CTC_KNOWN, "yes");
            MaskedEditText standard = (MaskedEditText) activity.getFormDataView("step1:" + STANDARD_KEY);
            MaskedEditText nm = (MaskedEditText) activity.getFormDataView("step1:" + NM_KEY);
            assertNotNull(standard);
            assertNotNull(nm);

            assertTrue(standard.isShown());
            assertTrue(standard.requestFocus());
            typeDigits(standard, "010203");
            assertEquals("01-02-03", standard.getText().toString());
            clickRadio(activity, root, CTC_KNOWN, "no");
            assertFalse(standard.isShown());
            assertTrue(nm.isShown());
            assertTrue(nm.requestFocus());
            typeDigits(nm, "112233");
            assertEquals("11-22-33", nm.getText().toString());
            // Model a stale draft in the form model while its widget is hidden.
            MotherMentorMotherChildUtils.put(activity.getmJSONObject(), STANDARD_KEY, "01-02-03");
            clickRadio(activity, root, CTC_KNOWN, "yes");
            assertTrue(standard.isShown());
            assertEquals("", standard.getRawText());
            assertHint(standard, STANDARD_HINT);
            assertBlankDrafts(activity);

            typeDigits(standard, "1203");
            MotherMentorMotherChildUtils.put(activity.getmJSONObject(), NM_KEY, "11-22-33");
            clickRadio(activity, root, CTC_KNOWN, "no");
            assertTrue(nm.isShown());
            assertEquals("", nm.getRawText());
            assertHint(nm, NM_HINT);
            assertBlankDrafts(activity);
            clickRadio(activity, root, CTC_KNOWN, "yes");
            assertEquals("", standard.getRawText());
            assertHint(standard, STANDARD_HINT);
            assertBlankDrafts(activity);
            assertEquals("", heiPreparedForSave(activity, child));

            typeDigits(standard, "0102030000020101");
            assertEquals(STANDARD, heiPreparedForSave(activity, child));
            clickRadio(activity, root, CTC_KNOWN, "no");
            clickRadio(activity, root, CTC_KNOWN, "yes");
            typeDigits(standard, "0102030000020101");
            clickRadio(activity, root, CTC_KNOWN, "yes");
            assertEquals(STANDARD, heiPreparedForSave(activity, child));

            clickRadio(activity, root, CTC_KNOWN, "no");
            typeDigits(nm, "01020300000101");
            assertEquals(NM, heiPreparedForSave(activity, child));
            savedDraft = activity.currentJsonState();
        }
        try (ActivityController<MotherMentorVisitWizardActivity> controller =
                     openDirectWizard(context, savedDraft)) {
            MotherMentorVisitWizardActivity activity = controller.get();
            MaskedEditText nm = (MaskedEditText) activity.getFormDataView("step1:" + NM_KEY);
            assertTrue(nm.isShown());
            assertEquals(NM, nm.getText().toString());
            assertEquals(NM, heiPreparedForSave(activity, child));
        }
    }

    private static ActivityController<MotherMentorVisitWizardActivity> openDirectWizard(
            Context context, String form) {
        Intent intent = new Intent(context, MotherMentorVisitWizardActivity.class)
                .putExtra(JsonFormConstants.JSON_FORM_KEY.JSON, form)
                .putExtra(JsonFormConstants.PERFORM_FORM_TRANSLATION, false);
        MotherMentorFormWizardUtils.configureIntent(context, intent);
        ActivityController<MotherMentorVisitWizardActivity> controller =
                Robolectric.buildActivity(MotherMentorVisitWizardActivity.class, intent);
        MotherMentorVisitWizardActivity activity = controller.get();
        activity.setTheme(org.smartregister.family.R.style.FamilyTheme_NoActionBar);
        controller.setup();
        idle(activity);
        return controller;
    }

    private static String heiPreparedForSave(
            MotherMentorVisitWizardActivity activity, Map<String, String> child) throws Exception {
        JSONObject submitted = new JSONObject(activity.currentJsonState());
        MotherMentorMotherChildUtils.put(submitted, MTOTO_CAREGIVER_NAME, "Test caregiver");
        MotherMentorMotherChildUtils.put(submitted, MTOTO_CAREGIVER_RELATIONSHIP, "father");
        MotherMentorMotherChildUtils.put(submitted, BREASTFEEDING_STATUS, "never_breastfed");
        MotherMentorMotherChildUtils.put(submitted, LAST_TEST, "no_test_has_been_done_yet");
        MotherMentorChildEidDirectEnrollment.prepareForEvent(
                activity, null, submitted, child, "Test household");
        return MotherMentorMotherChildUtils.values(submitted).get(HEI_NUMBER);
    }

    private static void assertBlankDrafts(MotherMentorVisitWizardActivity activity) {
        Map<String, String> draft = MotherMentorMotherChildUtils.values(activity.getmJSONObject());
        assertEquals(STANDARD_KEY, "", draft.get(STANDARD_KEY));
        assertEquals(NM_KEY, "", draft.get(NM_KEY));
    }

    private static void clickRadio(MotherMentorVisitWizardActivity activity, View root,
            String key, String choice) {
        RadioButton button = findRadio(root, key, choice);
        assertNotNull(key + "/" + choice, button);
        assertTrue(button.performClick());
        idle(activity);
        assertTrue(button.isChecked());
    }

    private static RadioButton findRadio(View view, String key, String choice) {
        if (view instanceof RadioButton && key.equals(view.getTag(com.vijay.jsonwizard.R.id.key))
                && choice.equals(view.getTag(com.vijay.jsonwizard.R.id.childKey))) {
            return (RadioButton) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                RadioButton match = findRadio(group.getChildAt(i), key, choice);
                if (match != null) return match;
            }
        }
        return null;
    }

    private static void idle(MotherMentorVisitWizardActivity activity) {
        ShadowLooper.runUiThreadTasks();
        activity.getSupportFragmentManager().executePendingTransactions();
        ShadowLooper.runUiThreadTasks();
    }

    private static void assertPastes(MaskedEditText input, String valid, String wrong,
            String overlong, String hint) {
        for (String rejected : new String[] {wrong, overlong, valid.replace("-C", "-D"), "01020300000000000"}) {
            paste(input, 0, input.length(), rejected);
            assertEquals("", input.getRawText());
            assertEquals(hint, input.getText().toString());
        }
        paste(input, 0, 0, valid);
        assertEquals(valid, input.getText().toString());
        paste(input, 0, input.length(), wrong);
        assertEquals(valid, input.getText().toString());

        input.setText("0102");
        paste(input, 0, input.length(), overlong);
        assertEquals("0102", input.getRawText());
        paste(input, 1, 4, valid);
        assertEquals("0102", input.getRawText());
        paste(input, 0, input.length(), valid);
        assertEquals(valid, input.getText().toString());
    }

    private static void assertDigitEntry(MaskedEditText input, String raw, String formatted, String hint) {
        assertHint(input, hint);
        typeDigits(input, raw);
        assertEquals(formatted, input.getText().toString());
        input.getText().insert(input.length(), "9");
        assertEquals(formatted, input.getText().toString());
        input.setText(raw.substring(0, 5));
        assertEquals(raw.substring(0, 5), input.getRawText());
        input.setText("");
        assertEquals("", input.getRawText());
        assertHint(input, hint);
    }

    private static void typeDigits(MaskedEditText input, String raw) {
        input.setSelection(0);
        for (int i = 0; i < raw.length(); i++) {
            input.getText().insert(input.getSelectionStart(), raw.substring(i, i + 1));
        }
    }

    private static void assertHint(MaskedEditText input, String hint) {
        assertEquals(hint, input.getText().toString());
        Spanned rendered = input.getText();
        ForegroundColorSpan[] spans = rendered.getSpans(0, rendered.length(), ForegroundColorSpan.class);
        assertEquals(rendered.length(), spans.length);
        for (ForegroundColorSpan span : spans) {
            assertEquals(Color.LTGRAY, span.getForegroundColor());
        }
    }

    private static void paste(MaskedEditText input, int start, int end, String value) {
        ClipboardManager clipboard = (ClipboardManager) input.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("HEI", value));
        assertTrue(input.requestFocus());
        input.setSelection(start, end);
        assertTrue(input.onTextContextMenuItem(android.R.id.paste));
    }

    private MaskedEditText register(String key, String mask, int digits) {
        MaskedEditText input = newInput(key, mask, digits);
        wizard.addFormDataView(input);
        return input;
    }

    private static MaskedEditText newInput(String key, String mask, int digits) {
        Context context = new ContextThemeWrapper(RuntimeEnvironment.getApplication(),
                androidx.appcompat.R.style.Theme_AppCompat);
        MaskedEditText input = new MaskEditTextFactory().getRelativeLayout(context)
                .findViewById(com.vijay.jsonwizard.R.id.edit_text);
        input.setTag(com.vijay.jsonwizard.R.id.key, key);
        input.setTag(com.vijay.jsonwizard.R.id.address, "step1:" + key);
        input.setMask(mask);
        input.setAllowedChars("0123456789");
        input.setRawInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        input.setHint(new String(new char[digits]).replace('\0', '0'));
        input.setText("");
        return input;
    }
}
