package org.smartregister.chw.repository;

import android.content.Context;
import android.database.Cursor;

import net.zetetic.database.sqlcipher.SQLiteDatabase;

import org.joda.time.LocalDate;
import org.json.JSONException;
import org.json.JSONObject;
import org.smartregister.chw.R;
import org.smartregister.chw.mothermentor.dao.MotherMentorChildEidDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorMotherVisitDao;
import org.smartregister.chw.mothermentor.domain.Visit;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherDeliveryRepository;
import org.smartregister.chw.mothermentor.util.DBConstants;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidDirectEnrollment;
import org.smartregister.chw.mothermentor.util.MotherMentorJsonFormUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherPregnancyUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorUtil;
import org.smartregister.chw.mothermentor.util.MotherMentorVisitCompletion;
import org.smartregister.chw.util.MotherMentorChildEidFormUtils;
import org.smartregister.clientandeventmodel.Event;
import org.smartregister.clientandeventmodel.Obs;
import org.smartregister.repository.AllSharedPreferences;
import org.smartregister.repository.BaseRepository;
import org.smartregister.sync.ClientProcessorForJava;
import org.smartregister.sync.helper.ECSyncHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The child keeps their own client/family identity; the mother is a separate relationship. */
public class MotherMentorChildEidRepository {
    public static final String TABLE =
            org.smartregister.chw.mothermentor.util.Constants.TABLES.MOTHERMENTOR_ENROLL_CHILD_EID;
    public static final String[] LINK_COLUMNS = {
        DBConstants.KEY.MOTHER_BASE_ENTITY_ID,
        DBConstants.KEY.CHILD_NAME,
        DBConstants.KEY.CHILD_SEX,
        DBConstants.KEY.CHILD_DOB
    };
    private final SQLiteDatabase database;

    public MotherMentorChildEidRepository(SQLiteDatabase database) {
        this.database = database;
    }

    public static void ensureColumns(SQLiteDatabase database) {
        Set<String> columns = new HashSet<>();
        try (Cursor cursor = database.rawQuery("PRAGMA table_info(" + TABLE + ")", null)) {
            while (cursor.moveToNext())
                columns.add(cursor.getString(cursor.getColumnIndexOrThrow("name")));
        }
        if (columns.isEmpty()) return;
        for (String column : LINK_COLUMNS) {
            if (!columns.contains(column))
                database.execSQL("ALTER TABLE " + TABLE + " ADD COLUMN " + column + " VARCHAR");
        }
    }

    public Person findMother(String id) {
        return first(
                "SELECT m.*, e."
                        + DBConstants.KEY.CTC_NUMBER
                        + " FROM ec_family_member m JOIN ec_family f ON f."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " = m."
                        + DBConstants.KEY.RELATIONAL_ID
                        + " JOIN ec_mothermentor_enrollment e ON e."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " = m."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " WHERE m."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " = ? AND "
                        + MotherMentorDao.getActiveClientCondition("m")
                        + " AND e."
                        + DBConstants.KEY.IS_CLOSED
                        + " = 0 AND f."
                        + DBConstants.KEY.IS_CLOSED
                        + " = 0",
                new String[] {id});
    }

    public LocalDate findDeliveryDateForNewChild(String motherId) {
        MotherMentorMotherDeliveryRepository.State state =
                MotherMentorMotherDeliveryRepository.getState(database, motherId, null);
        LocalDate delivery = state.getDeliveryDate();
        if (delivery == null
                || !delivery.equals(MotherMentorMotherPregnancyUtils.parseDate(state.getChildDob()))) {
            return null;
        }
        if (MotherMentorMotherPregnancyUtils.isLiveBirth(state.getAnswers())) return delivery;

        // A postnatal enrollment can supply a date before any visit confirms it.
        for (Visit visit : MotherMentorMotherVisitDao.getFinalizedVisits(database, motherId, null)) {
            try {
                Map<String, String> answers = MotherMentorVisitCompletion.observationValues(
                        new JSONObject(visit.getJson()).optJSONArray("obs"));
                if (MotherMentorMotherPregnancyUtils.isFound(answers)
                        && delivery.equals(MotherMentorMotherPregnancyUtils.deliveryDate(answers))) {
                    return delivery;
                }
            } catch (JSONException ignored) {
                // A malformed visit cannot confirm the child's date of birth.
            }
        }
        return null;
    }

    public Person findClient(String id) {
        return first(
                "SELECT m.* FROM ec_family_member m JOIN ec_family f ON f."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " = m."
                        + DBConstants.KEY.RELATIONAL_ID
                        + " WHERE m."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " = ? AND "
                        + MotherMentorDao.getActiveClientCondition("m")
                        + " AND f."
                        + DBConstants.KEY.IS_CLOSED
                        + " = 0",
                new String[] {id});
    }

    public boolean canEnrollChild(String id) {
        if (id == null || id.trim().isEmpty()) return false;
        Person client = findClient(id);
        return client != null
                && MotherMentorChildEidFormUtils.isEligibleChild(
                        client.values.get(DBConstants.KEY.DOB),
                        client.values.get(DBConstants.KEY.DOB_UNKNOWN))
                && existingEnrollment(id).isEmpty();
    }

    public List<Person> candidates(String motherId, String familyId, boolean familyOnly) {
        List<Person> people = new ArrayList<>();
        String sql = candidateSql(familyOnly);
        try (Cursor cursor =
                database.rawQuery(
                        sql,
                        familyOnly ? new String[] {motherId, familyId} : new String[] {motherId})) {
            while (cursor.moveToNext()) {
                Person candidate = person(cursor);
                if (MotherMentorChildEidFormUtils.isEligibleChild(
                        candidate.values.get(DBConstants.KEY.DOB),
                        candidate.values.get(DBConstants.KEY.DOB_UNKNOWN))) {
                    people.add(candidate);
                }
            }
        }
        return people;
    }

    public static String candidateSql(boolean familyOnly) {
        // Historical enrollments without a mother ID can be linked without creating another client.
        return "SELECT m.* FROM ec_family_member m JOIN ec_family f ON f."
                + DBConstants.KEY.BASE_ENTITY_ID
                + " = m."
                + DBConstants.KEY.RELATIONAL_ID
                + " WHERE "
                + MotherMentorDao.getActiveClientCondition("m")
                + " AND f."
                + DBConstants.KEY.IS_CLOSED
                + " = 0 AND m."
                + DBConstants.KEY.BASE_ENTITY_ID
                + " <> ? "
                + (familyOnly ? "AND m." + DBConstants.KEY.RELATIONAL_ID + " = ? " : "")
                + "AND NOT EXISTS (SELECT 1 FROM "
                + TABLE
                + " p WHERE p."
                + DBConstants.KEY.BASE_ENTITY_ID
                + " = m."
                + DBConstants.KEY.BASE_ENTITY_ID
                + " AND p."
                + DBConstants.KEY.IS_CLOSED
                + " = 0 AND trim(coalesce(p."
                + DBConstants.KEY.MOTHER_BASE_ENTITY_ID
                + ", '')) <> '') ORDER BY m."
                + DBConstants.KEY.FIRST_NAME
                + " COLLATE NOCASE, m."
                + DBConstants.KEY.LAST_NAME
                + " COLLATE NOCASE, m."
                + DBConstants.KEY.BASE_ENTITY_ID;
    }

    public Map<String, String> existingEnrollment(String childId) {
        try (Cursor cursor =
                database.rawQuery(
                        "SELECT * FROM "
                                + TABLE
                                + " WHERE "
                                + DBConstants.KEY.BASE_ENTITY_ID
                                + " = ? AND "
                                + DBConstants.KEY.IS_CLOSED
                                + " = 0",
                        new String[] {childId})) {
            return cursor.moveToFirst() ? values(cursor) : new HashMap<>();
        }
    }

    public boolean canEnrollDirectChild(String childId) {
        return canEnrollDirectChild(childId, false);
    }

    public boolean canEnrollDirectChild(String childId, boolean useChildEnrollmentAgeLimit) {
        Person child = findDirectChild(childId);
        return child != null && (!useChildEnrollmentAgeLimit || MotherMentorChildEidFormUtils.isEligibleChild(
                child.values.get(DBConstants.KEY.DOB), child.values.get(DBConstants.KEY.DOB_UNKNOWN)));
    }

    private Person findDirectChild(String childId) {
        if (database == null || childId == null || childId.trim().isEmpty()) return null;
        Person child = findClient(childId);
        if (child == null || !MotherMentorChildEidFormUtils.isEligibleForDirectEnrollment(
                child.values.get(DBConstants.KEY.DOB), child.values.get(DBConstants.KEY.DOB_UNKNOWN),
                LocalDate.now()) || !existingEnrollment(childId).isEmpty()) return null;

        String motherId = MotherMentorChildEidDao.motherId(database, childId);
        Person mother = motherId == null || motherId.isEmpty() ? null : findMother(motherId);
        return mother != null && mother.familyId().equals(child.familyId()) ? null : child;
    }

    private String householdName(Person child) {
        try (Cursor cursor = database.rawQuery("SELECT " + DBConstants.KEY.FIRST_NAME
                + " FROM ec_family WHERE " + DBConstants.KEY.BASE_ENTITY_ID + " = ?",
                new String[]{child.familyId()})) {
            return cursor.moveToFirst() ? cursor.getString(0) : "";
        }
    }

    public JSONObject prepareDirectForm(Context context, JSONObject form, String childId) throws JSONException {
        Person child = findDirectChild(childId);
        if (child == null) throw new IllegalArgumentException(context.getString(R.string.mothermentor_direct_child_eid_unavailable));
        return MotherMentorChildEidDirectEnrollment.prepareForm(context, form, child.values, householdName(child));
    }

    public void saveDirect(Context context, JSONObject form, String childId, AllSharedPreferences preferences)
            throws Exception {
        ClientProcessorForJava processor = MotherMentorUtil.getClientProcessorForJava();
        synchronized (processor) {
            database.beginTransaction();
            try {
                Person child = findDirectChild(childId);
                if (child == null)
                    throw new IllegalArgumentException(context.getString(R.string.mothermentor_direct_child_eid_unavailable));
                MotherMentorChildEidDirectEnrollment.prepareForEvent(context, database, form,
                        child.values, householdName(child));
                Event event = org.smartregister.chw.mothermentor.util.JsonFormUtils.processJsonForm(
                        preferences, form.toString(), TABLE);
                if (event == null || !childId.equals(event.getBaseEntityId())
                        || event.getFormSubmissionId() == null || event.getFormSubmissionId().isEmpty())
                    throw new IllegalStateException("Invalid direct Child EID event");

                MotherMentorJsonFormUtils.tagEvent(preferences, event);
                ECSyncHelper sync = MotherMentorUtil.getSyncHelper();
                sync.addEvent(childId, new JSONObject(MotherMentorJsonFormUtils.gson.toJson(event)),
                        BaseRepository.TYPE_Unprocessed);
                String submissionId = event.getFormSubmissionId();
                processor.processClient(sync.getEvents(Collections.singletonList(submissionId)));
                Map<String, String> persisted = existingEnrollment(childId);
                if (!submissionId.equals(persisted.get(DBConstants.KEY.MTOTO_ENROLLMENT_ID))
                        || !MotherMentorChildEidDirectEnrollment.SOURCE.equals(
                                persisted.get(DBConstants.KEY.MTOTO_ENTRY_SOURCE)))
                    throw new IllegalStateException("Direct Child EID enrollment was not projected");
                database.setTransactionSuccessful();
            } finally {
                database.endTransaction();
            }
        }
    }

    public JSONObject prepareForm(JSONObject form, String motherId, String childId)
            throws Exception {
        Person mother = findMother(motherId);
        Person child = findClient(childId);
        Map<String, String> previous = existingEnrollment(childId);
        validateLink(mother, child, previous.get(DBConstants.KEY.MOTHER_BASE_ENTITY_ID));
        return MotherMentorChildEidFormUtils.prepare(form, mother.values, child.values, previous);
    }

    public void save(
            JSONObject form, String motherId, String childId, AllSharedPreferences preferences)
            throws Exception {
        // Recheck eligibility and restore trusted IDs when the form returns, including after
        // recreation.
        Person mother = findMother(motherId);
        Person child = findClient(childId);
        validateLink(
                mother,
                child,
                existingEnrollment(childId).get(DBConstants.KEY.MOTHER_BASE_ENTITY_ID));
        MotherMentorChildEidFormUtils.bindIdentity(form, mother.values, child.values);
        MotherMentorChildEidFormUtils.bindHeiNumber(form, mother.values);
        MotherMentorChildEidFormUtils.prepareForEvent(form);
        Event event =
                org.smartregister.chw.mothermentor.util.JsonFormUtils.processJsonForm(
                        preferences, form.toString(), TABLE);
        if (event == null || !childId.equals(event.getBaseEntityId()))
            throw new IllegalStateException("Invalid child event");
        String episode = MotherMentorMotherVisitDao.getContext(database, motherId).getEnrollmentId();
        if (!episode.isEmpty()) {
            String key = DBConstants.KEY.MTOTO_MOTHER_ENROLLMENT_ID;
            event.addObs(new Obs("concept", "text", key, "", new ArrayList<>(Collections.singletonList(episode)),
                    new ArrayList<>(), null, key));
        }
        MotherMentorUtil.processEvent(preferences, event);
        if (!motherId.equals(
                existingEnrollment(childId).get(DBConstants.KEY.MOTHER_BASE_ENTITY_ID))) {
            throw new IllegalStateException("Child enrollment was not projected");
        }
    }

    private static void validateLink(Person mother, Person child, String linkedMother) {
        if (mother == null
                || child == null
                || mother.id().equals(child.id())
                || !MotherMentorChildEidFormUtils.isEligibleChild(
                        child.values.get(DBConstants.KEY.DOB),
                        child.values.get(DBConstants.KEY.DOB_UNKNOWN))
                || (linkedMother != null && !linkedMother.trim().isEmpty())) {
            throw new IllegalArgumentException("Mother or child is no longer eligible for linking");
        }
    }

    public Map<String, String> findMotherRegistrationLocation(String motherId) {
        Person mother = findMother(motherId);
        if (mother == null) return Collections.emptyMap();
        try (Cursor cursor = database.rawQuery(
                "SELECT * FROM ec_family WHERE " + DBConstants.KEY.BASE_ENTITY_ID + " = ?",
                new String[] {mother.familyId()})) {
            return cursor.moveToFirst() ? values(cursor) : Collections.emptyMap();
        }
    }

    private Person first(String sql, String[] arguments) {
        try (Cursor cursor = database.rawQuery(sql, arguments)) {
            return cursor.moveToFirst() ? person(cursor) : null;
        }
    }

    private static Person person(Cursor cursor) {
        return new Person(values(cursor));
    }

    private static Map<String, String> values(Cursor cursor) {
        Map<String, String> values = new HashMap<>();
        for (String column : cursor.getColumnNames())
            values.put(column, cursor.getString(cursor.getColumnIndexOrThrow(column)));
        return values;
    }

    public static class Person {
        public final Map<String, String> values;

        public Person(Map<String, String> values) {
            this.values = values;
        }

        public String id() {
            return values.get(DBConstants.KEY.BASE_ENTITY_ID);
        }

        public String familyId() {
            return values.get(DBConstants.KEY.RELATIONAL_ID);
        }

        public String name() {
            return MotherMentorChildEidFormUtils.name(values);
        }

        public String uniqueId() {
            return values.get(DBConstants.KEY.UNIQUE_ID);
        }
    }
}
