package org.smartregister.chw.util;

import android.content.Context;

import net.zetetic.database.sqlcipher.SQLiteDatabase;

import org.apache.commons.lang3.StringUtils;
import org.joda.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONObject;
import org.smartregister.chw.application.ChwApplication;
import org.smartregister.chw.mothermentor.dao.MotherMentorChildEidDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherDeliveryRepository;
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.mothermentor.util.DBConstants.KEY;
import org.smartregister.chw.mothermentor.util.MotherMentorDeceasedVisitUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.mothermentor.util.MotherMentorHeiSchedule;
import org.smartregister.chw.mothermentor.util.MotherMentorVisitCompletion;
import org.smartregister.domain.Event;
import org.smartregister.domain.db.EventClient;

import org.smartregister.util.JsonFormUtils;

import timber.log.Timber;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

public final class MotherMentorDeathPropagation {
    private MotherMentorDeathPropagation() {}

    public static void process(Context context, Event event) throws Exception {
        String type = event.getEventType();
        if (!isSupportedVisit(type)) return;
        if (StringUtils.isAnyBlank(event.getBaseEntityId(), event.getFormSubmissionId())) return;

        String json = JsonFormUtils.gson.toJson(event);
        JSONObject visit = new JSONObject(json);
        if (visit.optBoolean(KEY.EVENT_VOIDED)) return;
        boolean clientDeath = MotherMentorDeceasedVisitUtils.isDeceased(json);
        Map<String, String> answers = MotherMentorVisitCompletion.observationValues(visit.optJSONArray("obs"));
        boolean maternalChildDeath = Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES.equals(type)
                && MotherMentorDeceasedVisitUtils.hasMaternalChildDeath(answers)
                && MotherMentorMotherDeliveryRepository.isMotherEvent(event);
        if (!maternalChildDeath && !clientDeath) return;

        SQLiteDatabase db = ChwApplication.getInstance().getRepository().getWritableDatabase();
        String timestamp = event.getEventDate() == null ? null
                : Long.toString(event.getEventDate().getMillis());
        Date serviceDate = MotherMentorDeceasedVisitUtils.getServiceDate(json, timestamp);
        LocalDate serviceDay = serviceDate == null ? null : LocalDate.fromDateFields(serviceDate);
        LocalDate deathDay = recordedDay(event, json);
        boolean childEid = MotherMentorFollowUpType.CHILD_EID.getEventType().equals(type);
        db.beginTransaction();
        try {
            if (clientDeath && deathDay != null && serviceDay != null && !deathDay.isAfter(serviceDay)) {
                record(context, db, event, event.getBaseEntityId(), deathDay, childEid, serviceDate);
            }
            if (maternalChildDeath && serviceDay != null) {
                recordLinkedChildDeaths(context, db, event, answers, serviceDay, serviceDate);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private static boolean isSupportedVisit(String type) {
        return Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES.equals(type)
                || MotherMentorFollowUpType.CHILD_EID.getEventType().equals(type)
                || Constants.EVENT_TYPE.MOTHER_MENTOR_RECORD_VISIT.equals(type)
                || MotherMentorFollowUpType.MOTHER_IIT.getEventType().equals(type)
                || MotherMentorFollowUpType.PARTNER.getEventType().equals(type);
    }

    private static LocalDate recordedDay(Event event, String visitJson) {
        Date recordedDate = MotherMentorDeceasedVisitUtils.getRecordedDate(visitJson,
                event.getEventDate() == null ? null : Long.toString(event.getEventDate().getMillis()));
        return recordedDate == null ? null : LocalDate.fromDateFields(recordedDate);
    }

    private static void recordLinkedChildDeaths(Context context, SQLiteDatabase db, Event event,
                                                 Map<String, String> answers, LocalDate day,
                                                 Date serviceDate) throws Exception {
        for (Map.Entry<String, LocalDate> death : MotherMentorDeceasedVisitUtils
                .linkedChildDeaths(db, event.getBaseEntityId(), answers, day).entrySet()) {
            record(context, db, event, death.getKey(), death.getValue(), true, serviceDate);
        }
    }

    private static void record(Context context, SQLiteDatabase db, Event visit, String personId,
                               LocalDate date, boolean child, Date recordedOn) throws Exception {
        String source = visit.getFormSubmissionId() + ":death:" + personId;
        String removalId = UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8)).toString();
        record(context, db, personId, date, child, removalId, recordedOn, visit.getVersion());
    }

    public static Event menuDeath(String personId) {
        return existingRemoval(menuRemovalId(personId));
    }

    public static Event legacyFollowUpDeath(String personId) {
        try {
            JSONObject event = MotherMentorDao.findLegacyFollowUpDeath(personId);
            return event == null ? null : JsonFormUtils.gson.fromJson(event.toString(), Event.class);
        } catch (Exception invalid) {
            Timber.w(invalid, "Unable to read the legacy Mother Mentor death visit");
            return null;
        }
    }

    public static void recordMenuDeath(Context context, String personId, LocalDate date, boolean child)
            throws Exception {
        SQLiteDatabase db = ChwApplication.getInstance().getRepository().getWritableDatabase();
        Date now = new Date();
        db.beginTransaction();
        try {
            Event existing = menuDeath(personId);
            if (existing != null && !isMenuDeathEditable(existing, LocalDate.fromDateFields(now))) {
                throw new IllegalStateException("The menu death date is no longer editable");
            }
            Event legacy = existing == null ? legacyFollowUpDeath(personId) : null;
            if (legacy == null) {
                long version = existing == null ? now.getTime() : Math.max(now.getTime(), existing.getVersion() + 1);
                record(context, db, personId, date, child, menuRemovalId(personId), now, version);
            } else {
                correctLegacyFollowUpDeath(context, legacy, date, now);
            }
            if (!date.equals(projectedDeathDate(personId))) {
                throw new IllegalStateException("Unable to save the menu death date");
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private static void correctLegacyFollowUpDeath(Context context, Event legacy, LocalDate date, Date now)
            throws Exception {
        if (!isMenuDeathEditable(legacy, LocalDate.fromDateFields(now))) {
            throw new IllegalStateException("The legacy death date is no longer editable");
        }
        JSONObject corrected = new JSONObject(JsonFormUtils.gson.toJson(legacy));
        JSONArray observations = corrected.getJSONArray("obs");
        for (int index = 0; index < observations.length(); index++) {
            JSONObject observation = observations.getJSONObject(index);
            if (KEY.MOTHERMENTOR_DEATH_DATE.equals(observation.optString("fieldCode"))) {
                observation.put("values", new JSONArray().put(date.toString()));
            }
        }
        corrected.put("version", Math.max(now.getTime(), legacy.getVersion() + 1));
        ChwApplication.getInstance().getEcSyncHelper().addEvent(legacy.getBaseEntityId(), corrected);
        Event stored = legacyFollowUpDeath(legacy.getBaseEntityId());
        if (stored == null || stored.getVersion() != corrected.getLong("version")) {
            throw new IllegalStateException("Unable to persist the legacy death visit revision");
        }
        process(context, stored);
    }

    public static boolean isMenuDeathEditable(Event event, LocalDate today) {
        return event != null && event.getEventDate() != null && today.equals(event.getEventDate().toLocalDate());
    }

    private static String menuRemovalId(String personId) {
        return UUID.nameUUIDFromBytes(("mother-mentor-menu-death:" + personId)
                .getBytes(StandardCharsets.UTF_8)).toString();
    }

    private static Event existingRemoval(String removalId) {
        for (EventClient item : ChwApplication.getInstance().getEcSyncHelper()
                .getEvents(Collections.singletonList(removalId))) {
            if (item.getEvent() != null && removalId.equals(item.getEvent().getFormSubmissionId())) {
                return item.getEvent();
            }
        }
        return null;
    }

    private static void record(Context context, SQLiteDatabase db, String personId, LocalDate date,
                               boolean child, String removalId, Date recordedOn, long version) throws Exception {
        Map<String, String> person = MotherMentorChildEidDao.person(db, personId);
        if (person.isEmpty()) return;
        LocalDate dob = MotherMentorHeiSchedule.parseBirthDate(person.get(KEY.DOB));
        if (!MotherMentorHeiSchedule.validDate(date, dob, LocalDate.now())) return;

        Event existing = existingRemoval(removalId);
        if (existing == null && MotherMentorDao.hasRecordedDeath(personId)) return;
        if (existing != null && existing.getVersion() >= version) return;
        MarkClientAsDeceasedHelper.markAsDeceased(context, personId, person.get("first_name"),
                person.get("middle_name"), person.get("last_name"), person.get("gender"),
                date.toString(), child, removalId, existing, recordedOn, version);
        if (!MotherMentorDao.hasRecordedDeath(personId) || !date.equals(projectedDeathDate(personId))) {
            throw new IllegalStateException("Unable to project the shared death event");
        }
    }

    private static LocalDate projectedDeathDate(String personId) {
        Date projected = MotherMentorDao.getClientDeathDate(personId);
        return projected == null ? null : LocalDate.fromDateFields(projected);
    }
}
