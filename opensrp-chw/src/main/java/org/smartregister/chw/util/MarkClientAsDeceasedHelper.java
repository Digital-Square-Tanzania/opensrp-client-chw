package org.smartregister.chw.util;

import android.content.Context;

import com.vijay.jsonwizard.utils.FormUtils;

import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import org.joda.time.format.ISODateTimeFormat;
import org.smartregister.AllConstants;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.dao.PersonDao;
import org.smartregister.chw.ncd.domain.MemberObject;

import java.text.ParseException;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class MarkClientAsDeceasedHelper {

    private static final String REMOVE_REASON_DEATH = "Death";
    private static final String DATE_FORMAT_DISPLAY = "dd-MM-yyyy";
    private static final String DATE_FORMAT_ISO = "yyyy-MM-dd";

    private MarkClientAsDeceasedHelper() {
    }

    public static void markAsDeceased(Context context, MemberObject memberObject,
                                      String dateOfDeath) throws Exception {
        if (memberObject == null) {
            throw new IllegalArgumentException("Client is required");
        }
        markAsDeceased(context, memberObject.getBaseEntityId(), memberObject.getFirstName(),
                memberObject.getMiddleName(), memberObject.getLastName(), memberObject.getGender(),
                dateOfDeath);
    }

    public static void markAsDeceased(Context context, String baseEntityId,
                                      String firstName, String middleName, String lastName,
                                      String gender, String dateOfDeath) throws Exception {
        markAsDeceased(context, baseEntityId, firstName, middleName, lastName, gender,
                dateOfDeath, false, null);
    }

    public static void markChildAsDeceased(Context context, String baseEntityId,
                                           String firstName, String middleName, String lastName,
                                           String gender, String dateOfDeath) throws Exception {
        markAsDeceased(context, baseEntityId, firstName, middleName, lastName, gender,
                dateOfDeath, true, null);
    }

    static void markAsDeceased(Context context, String baseEntityId,
                               String firstName, String middleName, String lastName,
                               String gender, String dateOfDeath,
                               boolean child, String sourceRemovalId) throws Exception {
        markAsDeceased(context, baseEntityId, firstName, middleName, lastName, gender, dateOfDeath,
                child, sourceRemovalId, null, null, 0L);
    }

    static void markAsDeceased(Context context, String baseEntityId,
                               String firstName, String middleName, String lastName,
                               String gender, String dateOfDeath, boolean child,
                               String sourceRemovalId, org.smartregister.domain.Event previousRemoval,
                               Date recordedOn, long sourceVersion) throws Exception {
        if (StringUtils.isBlank(baseEntityId)) {
            throw new IllegalArgumentException("Client is required");
        }

        String normalizedDateOfDeath = normalizeDateOfDeath(dateOfDeath);
        String normalizedDateOfBirth = normalizeDateOfBirth(
                PersonDao.getDob(baseEntityId));
        String expectedEventType = child
                ? CoreConstants.EventType.REMOVE_CHILD : CoreConstants.EventType.REMOVE_MEMBER;
        JSONObject form = (new FormUtils()).getFormJsonFromRepositoryOrAssets(
                context, child ? CoreConstants.JSON_FORM.FAMILY_DETAILS_REMOVE_CHILD
                        : CoreConstants.JSON_FORM.FAMILY_DETAILS_REMOVE_MEMBER);
        if (form == null) {
            throw new IllegalStateException("Unable to load Mark as Deceased form");
        }

        org.smartregister.chw.anc.util.JsonFormUtils.getRegistrationForm(
                form,
                baseEntityId,
                org.smartregister.Context.getInstance().allSharedPreferences()
                        .getPreference(AllConstants.CURRENT_LOCATION_ID));
        if (child) prepareChildDateFields(form, normalizedDateOfBirth, normalizedDateOfDeath);
        populateForm(form, firstName, middleName, lastName, gender,
                normalizedDateOfBirth, normalizedDateOfDeath);

        String providerId = Utils.context().allSharedPreferences().fetchRegisteredANM();
        String eventType = sourceRemovalId == null
                ? Utils.removeUser(null, form, providerId)
                : Utils.removeUser(null, form, providerId, sourceRemovalId,
                        previousRemoval, recordedOn, sourceVersion);
        if (!expectedEventType.equalsIgnoreCase(eventType)) {
            throw new IllegalStateException("Mark as Deceased did not create " + expectedEventType);
        }
    }

    private static void prepareChildDateFields(JSONObject form, String dateOfBirth,
                                               String dateOfDeath) throws Exception {
        JSONArray fields = form.getJSONObject(org.smartregister.family.util.JsonFormUtils.STEP1)
                .getJSONArray(org.smartregister.family.util.JsonFormUtils.FIELDS);
        boolean hasDeathDate = false;
        for (int i = 0; i < fields.length(); i++) {
            JSONObject field = fields.optJSONObject(i);
            if (field == null) continue;
            if (CoreConstants.JsonAssets.DOB.equals(field.optString("key"))) {
                // The child form contains both display and coded DOB fields.
                field.put("value", dateOfBirth);
            }
            if (CoreConstants.JsonAssets.DOD.equals(field.optString("key"))) {
                hasDeathDate = true;
            }
        }
        if (!hasDeathDate) {
            // The shared child form lacks the coded DOD consumed by the iCCHW death register.
            fields.put(new JSONObject().put("key", CoreConstants.JsonAssets.DOD)
                    .put("type", "hidden").put("openmrs_entity_parent", "")
                    .put("openmrs_entity", "concept")
                    .put("openmrs_entity_id", CoreConstants.JsonAssets.DOD)
                    .put("value", dateOfDeath));
        }
    }

    static void populateForm(JSONObject form, MemberObject memberObject,
                             String normalizedDateOfBirth,
                             String normalizedDateOfDeath) throws Exception {
        populateForm(form, memberObject.getFirstName(), memberObject.getMiddleName(),
                memberObject.getLastName(), memberObject.getGender(),
                normalizedDateOfBirth, normalizedDateOfDeath);
    }

    static void populateForm(JSONObject form, String firstName, String middleName,
                             String lastName, String gender, String normalizedDateOfBirth,
                             String normalizedDateOfDeath) throws Exception {
        JSONArray fields = form.getJSONObject(org.smartregister.family.util.JsonFormUtils.STEP1)
                .getJSONArray(org.smartregister.family.util.JsonFormUtils.FIELDS);

        updateField(fields, "first_name", firstName);
        updateField(fields, "middle_name", middleName);
        updateField(fields, "last_name", lastName);
        updateField(fields, "sex", gender);
        updateField(fields, "dob", normalizedDateOfBirth);
        updateField(fields, "remove_reason", REMOVE_REASON_DEATH);
        updateField(fields, "date_died", normalizedDateOfDeath);
        updateField(fields, "dod", normalizedDateOfDeath);
    }

    public static String normalizeDateOfDeath(String dateOfDeath) throws ParseException {
        return normalizeDate(dateOfDeath, "Date of death is required",
                "Unsupported date of death: ");
    }

    public static String normalizeDateOfBirth(String dateOfBirth) throws ParseException {
        return normalizeDate(dateOfBirth, "Client date of birth is missing",
                "Unsupported client date of birth: ");
    }

    private static String normalizeDate(String value, String missingMessage,
                                        String unsupportedMessage) throws ParseException {
        if (StringUtils.isBlank(value)) {
            throw new IllegalArgumentException(missingMessage);
        }

        Date parsedDate = parseStrictly(value, DATE_FORMAT_DISPLAY);
        if (parsedDate == null) {
            parsedDate = parseStrictly(value, DATE_FORMAT_ISO);
        }
        if (parsedDate != null) {
            return new SimpleDateFormat(DATE_FORMAT_DISPLAY, Locale.ENGLISH).format(parsedDate);
        }

        if (!value.matches("^\\d{4}-\\d{2}-\\d{2}T.+$")) {
            throw new ParseException(unsupportedMessage + value, 0);
        }

        try {
            return ISODateTimeFormat.dateOptionalTimeParser()
                    .withOffsetParsed()
                    .parseDateTime(value)
                    .toString(DATE_FORMAT_DISPLAY, Locale.ENGLISH);
        } catch (IllegalArgumentException e) {
            throw new ParseException(unsupportedMessage + value, 0);
        }
    }

    private static Date parseStrictly(String value, String pattern) {
        SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.ENGLISH);
        format.setLenient(false);
        ParsePosition position = new ParsePosition(0);
        Date parsedDate = format.parse(value, position);
        return parsedDate != null && position.getIndex() == value.length() ? parsedDate : null;
    }

    private static void updateField(JSONArray fields, String key, String value) {
        org.smartregister.chw.core.utils.FormUtils.updateFormField(fields, key,
                StringUtils.defaultString(value));
    }
}
