package org.smartregister.chw.activity;

import android.graphics.Color;
import android.text.InputFilter;
import android.view.View;

import com.vijay.jsonwizard.R;
import com.vijay.jsonwizard.constants.JsonFormConstants;

import org.joda.time.LocalDate;
import org.json.JSONException;
import org.json.JSONObject;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidDirectEnrollment;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidHeiUi;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUi;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils;
import org.smartregister.family.activity.FamilyWizardFormActivity;

import java.util.regex.Pattern;

import io.github.softmedtanzania.MaskedEditText;
import timber.log.Timber;

/** Keeps mother HEI controls in the existing family wizard and delegates domain UI to the library. */
public class MotherMentorVisitWizardActivity extends FamilyWizardFormActivity {
    private static final String DIRECT_CTC_KNOWN = "direct_enrollment_mother_ctc_known";
    private static final String DIRECT_STANDARD_HEI = "direct_enrollment_hei_standard";
    private static final String DIRECT_NM_HEI = "direct_enrollment_hei_nm";

    private final MotherMentorMotherChildUi childUi = new MotherMentorMotherChildUi();
    private final MotherMentorChildEidHeiUi childEidHeiUi = new MotherMentorChildEidHeiUi();
    private boolean refreshingChild;

    @Override
    public void addFormDataView(View view) {
        super.addFormDataView(view);
        Object key = view.getTag(R.id.key);
        if (view instanceof MaskedEditText
                && (DIRECT_STANDARD_HEI.equals(key) || DIRECT_NM_HEI.equals(key))) {
            guardDirectHeiInput((MaskedEditText) view);
        }
    }

    @Override
    protected void widgetsWriteValue(String stepName, String key, String value, String entityParent,
            String entity, String entityId, boolean popup) throws JSONException {
        if (!popup && "step1".equals(stepName) && DIRECT_CTC_KNOWN.equals(key) && isYesOrNo(value)) {
            JSONObject choice = MotherMentorMotherChildUtils.field(getmJSONObject(), key);
            String previous = choice == null ? "" : choice.optString(JsonFormConstants.VALUE);
            if (isYesOrNo(previous) && !previous.equals(value)) {
                clearDirectHeiDraft(DIRECT_STANDARD_HEI);
                clearDirectHeiDraft(DIRECT_NM_HEI);
            }
        }
        super.widgetsWriteValue(stepName, key, value, entityParent, entity, entityId, popup);
    }

    private void clearDirectHeiDraft(String key) throws JSONException {
        JSONObject draft = MotherMentorMotherChildUtils.field(getmJSONObject(), key);
        if (draft == null) return;

        View view = getFormDataView("step1:" + key);
        if (view instanceof MaskedEditText) {
            MaskedEditText input = (MaskedEditText) view;
            input.clearComposingText();
            input.setTag(R.id.raw_value, null);
            input.setTag(R.id.previous, null);
            input.setText("");
            input.setError(null);
        }
        // Clear the model and the native write cache so re-entering the same HEI still saves.
        draft.put(JsonFormConstants.VALUE, "");
        super.writeValue("step1", key, "", draft.optString(JsonFormConstants.OPENMRS_ENTITY_PARENT),
                draft.optString(JsonFormConstants.OPENMRS_ENTITY),
                draft.optString(JsonFormConstants.OPENMRS_ENTITY_ID), false);
    }

    private static boolean isYesOrNo(String value) {
        return "yes".equals(value) || "no".equals(value);
    }

    private static void guardDirectHeiInput(MaskedEditText input) {
        input.setHintTextColor(Color.LTGRAY);
        // The widget renders its empty pattern as tinted spans in the editable.
        if (input.getRawText().isEmpty()) input.setText("");

        String mask = input.getMask();
        Pattern fullHei = Pattern.compile(mask.replace("#", "[0-9]"));
        InputFilter[] filters = input.getFilters();
        InputFilter[] guarded = new InputFilter[filters.length + 1];
        System.arraycopy(filters, 0, guarded, 1, filters.length);
        guarded[0] = (source, start, end, dest, dstart, dend) -> {
            // The mask and the wizard redraw using setText; guard edits to the live buffer only.
            if (start == end || dest != input.getText()) return null;

            String raw = input.getRawText();
            boolean empty = raw.isEmpty();
            int replacedDigits = 0;
            if (!empty) {
                for (int index = dstart; index < dend; index++) {
                    if (isAsciiDigit(dest.charAt(index))) replacedDigits++;
                }
            }
            if (end - start == 1 && isAsciiDigit(source.charAt(start))
                    && raw.length() - replacedDigits < input.getHint().length()) {
                return null;
            }
            if (dstart == 0 && (empty || dend == dest.length())
                    && fullHei.matcher(source.subSequence(start, end)).matches()) {
                return null;
            }
            // The empty pattern is display text. Returning its digits would enter them into the mask.
            return empty ? "" : dest.subSequence(dstart, dend);
        };
        input.setFilters(guarded);
    }

    private static boolean isAsciiDigit(char value) {
        return value >= '0' && value <= '9';
    }

    @Override
    public void refreshCalculationLogic(String parentKey, String childKey, boolean popup,
            String stepName, boolean isForNextStep) {
        super.refreshCalculationLogic(parentKey, childKey, popup, stepName, isForNextStep);
        if (refreshingChild) return;
        refreshingChild = true;
        try {
            MotherMentorChildEidDirectEnrollment.refreshLastTestOptions(
                    this, getmJSONObject(), LocalDate.now());
            childUi.refresh(this);
            childEidHeiUi.refresh(this);
        } catch (JSONException e) {
            Timber.e(e, "Unable to refresh direct HEI enrollment test options");
        } finally {
            refreshingChild = false;
        }
    }
}
