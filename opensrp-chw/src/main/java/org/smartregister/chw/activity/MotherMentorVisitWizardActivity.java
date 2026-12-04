package org.smartregister.chw.activity;

import android.graphics.Color;
import android.text.InputFilter;
import android.view.View;

import com.vijay.jsonwizard.R;

import org.joda.time.LocalDate;
import org.json.JSONException;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidDirectEnrollment;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidHeiUi;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUi;
import org.smartregister.family.activity.FamilyWizardFormActivity;

import java.util.regex.Pattern;

import io.github.softmedtanzania.MaskedEditText;
import timber.log.Timber;

/** Keeps mother HEI controls in the existing family wizard and delegates domain UI to the library. */
public class MotherMentorVisitWizardActivity extends FamilyWizardFormActivity {
    private final MotherMentorMotherChildUi childUi = new MotherMentorMotherChildUi();
    private final MotherMentorChildEidHeiUi childEidHeiUi = new MotherMentorChildEidHeiUi();
    private boolean refreshingChild;

    @Override
    public void addFormDataView(View view) {
        super.addFormDataView(view);
        Object key = view.getTag(R.id.key);
        if (view instanceof MaskedEditText && ("direct_enrollment_hei_standard".equals(key)
                || "direct_enrollment_hei_nm".equals(key))) {
            guardDirectHeiInput((MaskedEditText) view);
        }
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
