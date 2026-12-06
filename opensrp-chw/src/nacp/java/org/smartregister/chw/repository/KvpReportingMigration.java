package org.smartregister.chw.repository;

import android.database.Cursor;
import android.database.sqlite.SQLiteException;

import net.zetetic.database.sqlcipher.SQLiteDatabase;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.smartregister.chw.BuildConfig;
import org.smartregister.reporting.ReportingLibrary;
import org.smartregister.reporting.dao.ReportIndicatorDaoImpl;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import timber.log.Timber;

/** Repairs KVP visit-date projections and the monthly counts derived from them. */
final class KvpReportingMigration {
    static final String FOLLOW_UP_TABLE = "ec_kvp_prep_followup";
    static final String VISIT_DATE = "kvp_visit_date";
    static final String FOLLOW_UP_EVENT = "Kvp PrEP Follow-up Visit";
    static final String REPORT_CONFIG = "config/kvp-monthly-report.yml";
    private static final String KVP_INDICATORS = "indicator_code LIKE 'kvp-%'";
    private static final String REPLAYABLE_DAYS = "SELECT DISTINCT date(eventDate) FROM event "
            + "WHERE eventType NOT LIKE '%tallies Report%' "
            + "AND date(eventDate) = date(eventDate, '+0 days') "
            + "AND length(updatedAt) >= 19 AND substr(updatedAt, 11, 1) = ' ' "
            + "AND datetime(updatedAt) IS NOT NULL";

    private KvpReportingMigration() {}

    static void upgrade(SQLiteDatabase db, ReportingLibrary reportingLibrary) {
        upgrade(db, reportingLibrary, true);
    }

    static void upgrade(SQLiteDatabase db, ReportingLibrary reportingLibrary, boolean repairVisitDates) {
        ensureVisitDateColumn(db);
        if (repairVisitDates) {
            backfillVisitDates(db, false);
        }

        // Config loading inserts definitions, so remove this report's old definitions first.
        db.execSQL("DELETE FROM indicator_queries WHERE " + KVP_INDICATORS);
        db.execSQL("DELETE FROM indicators WHERE " + KVP_INDICATORS);
        reportingLibrary.readConfigFile(REPORT_CONFIG, db);
        try (Cursor cursor = db.rawQuery(
                "SELECT 1 FROM indicator_queries WHERE " + KVP_INDICATORS + " LIMIT 1", null)) {
            if (!cursor.moveToFirst()) {
                throw new IllegalStateException("KVP reporting definitions were not reloaded");
            }
        }

        // A failed query was treated as zero by the reporting worker, which still advanced its
        // shared checkpoint. Remove stale KVP results (including previous nonzero values) and
        // let that worker replay retained event dates using its usual idempotent tally writes.
        if (hasEventTable(db)) {
            // Retained tallies can outlive their events. Preserve days the worker cannot replay.
            db.execSQL("DELETE FROM indicator_daily_tally WHERE " + KVP_INDICATORS
                    + " AND date(day) IN (" + REPLAYABLE_DAYS + ")");
        }
        reportingLibrary.getContext().allSharedPreferences().savePreference(
                "APP_VERSION_CODE", String.valueOf(BuildConfig.VERSION_CODE));
        reportingLibrary.getContext().allSharedPreferences().savePreference(
                ReportIndicatorDaoImpl.REPORT_LAST_PROCESSED_DATE, "");
    }

    static void repairOverwrittenVisitDates(SQLiteDatabase db) {
        ensureVisitDateColumn(db);
        Map<String, String> repairedMonths = backfillVisitDates(db, true);
        if (repairedMonths.isEmpty()) return;

        // The worker only visits event months. A backdated observation can belong to a
        // different month, so run the installed visit queries for the actual clinical months.
        try (Cursor definitions = db.rawQuery("SELECT indicator_code, indicator_query "
                + "FROM indicator_queries WHERE " + KVP_INDICATORS
                + " AND instr(indicator_query, 'kvp_visit_date') > 0", null)) {
            while (definitions.moveToNext()) {
                String code = definitions.getString(0);
                String query = definitions.getString(1);
                for (String day : repairedMonths.values()) {
                    double count;
                    try (Cursor result = db.rawQuery(query.replace("%s", day), null)) {
                        count = result.moveToFirst() ? result.getDouble(0) : 0;
                    } catch (SQLiteException e) {
                        // Older schemas can lack columns from the version-28 multi-statement ALTER.
                        // The same query will fail for every month. Keep its existing snapshots.
                        String message = e.getMessage();
                        if (message == null || (!message.contains("no such column:")
                                && !message.contains("no such table:"))) throw e;
                        Timber.w("Skipping KVP indicator %s because its source table or column is missing", code);
                        break;
                    }
                    // These visits previously matched no month. They can add to a count,
                    // but cannot invalidate a snapshot just because a query returns zero.
                    if (count > 0) saveRepairedTally(db, code, day, count);
                }
            }
        }
    }

    private static void saveRepairedTally(SQLiteDatabase db, String code, String day, double count) {
        try (Cursor latest = db.rawQuery("SELECT day, indicator_value FROM indicator_daily_tally "
                + "WHERE indicator_code = ? AND substr(day, 1, 7) = ? ORDER BY day DESC LIMIT 1",
                new String[] {code, day.substring(0, 7)})) {
            if (latest.moveToFirst()) {
                // Recovering previously excluded visits can only increase the monthly total.
                // A higher archived count can include records no longer on this device.
                if (count > latest.getDouble(1)) {
                    db.execSQL("UPDATE indicator_daily_tally SET indicator_value = ? "
                            + "WHERE indicator_code = ? AND day = ?", new Object[] {count, code, latest.getString(0)});
                }
                return;
            }
        }
        db.execSQL("INSERT INTO indicator_daily_tally "
                        + "(indicator_code, day, indicator_value, indicator_grouping) VALUES (?, ?, ?, 'KVP')",
                new Object[] {code, day, count});
    }

    private static void ensureVisitDateColumn(SQLiteDatabase db) {
        try (Cursor cursor = db.rawQuery("PRAGMA table_info(" + FOLLOW_UP_TABLE + ")", null)) {
            while (cursor.moveToNext()) {
                if (VISIT_DATE.equals(cursor.getString(cursor.getColumnIndexOrThrow("name")))) {
                    return;
                }
            }
        }
        db.execSQL("ALTER TABLE " + FOLLOW_UP_TABLE + " ADD COLUMN " + VISIT_DATE + " VARCHAR");
    }

    private static boolean hasEventTable(SQLiteDatabase db) {
        try (Cursor cursor = db.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'event'", null)) {
            return cursor.moveToFirst();
        }
    }

    private static Map<String, String> backfillVisitDates(SQLiteDatabase db, boolean includeTimestamps) {
        Map<String, String> repairedMonths = new HashMap<>();
        if (!hasEventTable(db)) return repairedMonths;
        String value = "f." + VISIT_DATE;
        String eligible = value + " IS NULL OR TRIM(" + value + ") = ''";
        if (includeTimestamps) {
            eligible += " OR (" + value + " GLOB '????-??-??T??:??:??*' AND datetime(" + value
                    + ") IS NOT NULL AND date(substr(" + value + ", 1, 10), '+0 days') = substr("
                    + value + ", 1, 10))";
        }
        String query = "SELECT e.json, e.formSubmissionId, e.baseEntityId, f.rowid FROM event e "
                + "INNER JOIN " + FOLLOW_UP_TABLE + " f ON f.base_entity_id = e.formSubmissionId "
                + "AND f.entity_id = e.baseEntityId WHERE e.eventType = ? "
                + "AND (" + eligible + ") ORDER BY e.updatedAt DESC, e.rowid DESC";
        Map<Long, String> repairs = new HashMap<>();
        try (Cursor cursor = db.rawQuery(query, new String[] {FOLLOW_UP_EVENT})) {
            while (cursor.moveToNext()) {
                long row = cursor.getLong(3);
                if (repairs.containsKey(row)) continue;
                String date = retainedVisitDate(cursor.getString(0), cursor.getString(1), cursor.getString(2));
                if (date != null) repairs.put(row, date);
            }
        }
        // Finish reading before changing the projection so cursor window refills see the same rows.
        for (Map.Entry<Long, String> repair : repairs.entrySet()) {
            String date = repair.getValue();
            db.execSQL("UPDATE " + FOLLOW_UP_TABLE + " SET " + VISIT_DATE + " = ? WHERE rowid = ?",
                    new Object[] {date, repair.getKey()});
            String day = date.substring(6) + "-" + date.substring(3, 5) + "-" + date.substring(0, 2);
            String month = day.substring(0, 7);
            if (!repairedMonths.containsKey(month) || repairedMonths.get(month).compareTo(day) < 0) {
                repairedMonths.put(month, day);
            }
        }
        return repairedMonths;
    }

    private static String retainedVisitDate(String json, String submissionId, String entityId) {
        if (json == null || submissionId == null || entityId == null) return null;
        try {
            JSONObject event = new JSONObject(json);
            if (!matchesEvent(event, submissionId, entityId)) return null;
            return findVisitDate(event.optJSONArray("obs"));
        } catch (JSONException ignored) {
            // A malformed retained event must not prevent the schema repair. Do not log its data.
        }
        return null;
    }

    private static boolean matchesEvent(JSONObject event, String submissionId, String entityId) {
        return FOLLOW_UP_EVENT.equals(event.optString("eventType"))
                && submissionId.equals(event.optString("formSubmissionId"))
                && entityId.equals(event.optString("baseEntityId"));
    }

    private static String findVisitDate(JSONArray observations) {
        if (observations == null) return null;
        for (int i = 0; i < observations.length(); i++) {
            String date = observationVisitDate(observations.optJSONObject(i));
            if (date != null) return date;
        }
        return null;
    }

    private static String observationVisitDate(JSONObject observation) {
        if (observation == null || !VISIT_DATE.equals(observation.optString("fieldCode"))) {
            return null;
        }
        JSONArray values = observation.optJSONArray("values");
        if (values == null || values.length() == 0 || !(values.opt(0) instanceof String)) {
            return null;
        }
        String date = (String) values.opt(0);
        return isValidVisitDate(date) ? date : null;
    }

    private static boolean isValidVisitDate(String value) {
        if (!value.matches("[0-9]{2}-[0-9]{2}-[0-9]{4}")) return false;
        SimpleDateFormat format = new SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH);
        format.setLenient(false);
        ParsePosition position = new ParsePosition(0);
        return format.parse(value, position) != null && position.getIndex() == value.length();
    }
}
