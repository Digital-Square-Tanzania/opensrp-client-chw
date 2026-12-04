package org.smartregister.chw.activity;

import android.app.Application;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;

import androidx.appcompat.view.ContextThemeWrapper;

import com.vijay.jsonwizard.widgets.MaskEditTextFactory;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import io.github.softmedtanzania.MaskedEditText;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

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
        input.setSelection(0);
        for (int i = 0; i < raw.length(); i++) {
            input.getText().insert(input.getSelectionStart(), raw.substring(i, i + 1));
        }
        assertEquals(formatted, input.getText().toString());
        input.getText().insert(input.length(), "9");
        assertEquals(formatted, input.getText().toString());
        input.setText(raw.substring(0, 5));
        assertEquals(raw.substring(0, 5), input.getRawText());
        input.setText("");
        assertEquals("", input.getRawText());
        assertHint(input, hint);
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
