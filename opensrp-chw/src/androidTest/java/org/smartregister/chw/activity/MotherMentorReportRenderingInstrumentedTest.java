package org.smartregister.chw.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import net.zetetic.database.sqlcipher.SQLiteDatabase;

import org.json.JSONObject;
import org.json.JSONTokener;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.smartregister.chw.R;
import org.smartregister.chw.util.Constants;
import org.smartregister.chw.util.ReportUtils;
import org.smartregister.dao.AbstractDao;
import org.smartregister.repository.Repository;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Offline UI checks. Synthetic records live only in a temporary in-memory database. */
@RunWith(AndroidJUnit4.class)
public class MotherMentorReportRenderingInstrumentedTest {
    @Test
    public void displaysFirstServicesSamplesAndReturnsInTheirOwnMonths() throws Exception {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Context context = instrumentation.getTargetContext();
        String period = ReportUtils.getReportPeriod();
        try (SQLiteDatabase db = SQLiteDatabase.create(null)) {
            createHistory(db);
            Repository previous = ReportDatabase.use(new Repository(context, null) {
                @Override public SQLiteDatabase getReadableDatabase() { return db; }
                @Override public SQLiteDatabase getWritableDatabase() { return db; }
            });
            try {
                // Totals for 1, 3, 7, 8, 9, 10, 11, 11a, 12 and 19 in workbook order.
                assertReportMonth(instrumentation, "04-2026", "1,1,1,1,1,1,0,1,0,5");
                assertReportMonth(instrumentation, "05-2026", "0,0,0,0,0,0,1,0,1,0");
            } finally {
                ReportDatabase.use(previous);
                ReportUtils.setReportPeriod(period);
            }
        }
    }

    private static class ReportDatabase extends AbstractDao {
        static Repository use(Repository repository) {
            Repository previous = getRepository();
            setRepository(repository);
            return previous;
        }
    }

    private void assertReportMonth(Instrumentation instrumentation, String month, String expected) throws Exception {
        Intent intent = new Intent(instrumentation.getTargetContext(), MotherMentorReportsViewActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(ChwReportsViewActivity.ARG_REPORT_PATH, Constants.ReportConstants.ReportPaths.MOTHER_MENTOR_REPORT_PATH)
                .putExtra(ChwReportsViewActivity.ARG_REPORT_DATE, month)
                .putExtra(ChwReportsViewActivity.ARG_REPORT_TITLE, R.string.mother_mentor_reports)
                .putExtra(ChwReportsViewActivity.ARG_REPORT_TYPE, Constants.ReportConstants.ReportTypes.MOTHER_MENTOR_REPORT);
        MotherMentorReportsViewActivity activity = (MotherMentorReportsViewActivity) instrumentation.startActivitySync(intent);
        try {
            WebView view = activity.findViewById(R.id.webview);
            long deadline = SystemClock.uptimeMillis() + 15000;
            String visible;
            do {
                SystemClock.sleep(150);
                visible = evaluate(instrumentation, view,
                        "document.getElementById('report_error')?.hidden && "
                                + "document.getElementById('report_period')?.textContent + '|' + "
                                + "[1,3,7,8,9,10,11,'11-returned',12,19].map(k=>"
                                + "document.getElementById('mm-'+k)?.textContent).join(',')");
            } while (!visible.contains(month + "|") && SystemClock.uptimeMillis() < deadline);
            assertEquals(JSONObject.quote(month + "|" + expected), visible);
            assertEquals(String.valueOf("05-2026".equals(month)), evaluate(instrumentation, view,
                    "!!document.getElementById('mm-19').closest('tr').querySelector('small')"));
            String delay = InstrumentationRegistry.getArguments().getString("captureWindowMs", "0");
            SystemClock.sleep(Math.min(30000, Long.parseLong(delay)));
        } finally {
            instrumentation.runOnMainSync(activity::finish);
        }
    }

    private void createHistory(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE ec_family_member (base_entity_id TEXT, gender TEXT, dob TEXT)");
        db.execSQL("CREATE TABLE ec_mothermentor_enrollment (base_entity_id TEXT, is_closed INTEGER, art_status TEXT, art_start_date TEXT)");
        db.execSQL("CREATE TABLE ec_mothermentor_household_enrolment (base_entity_id TEXT, consent TEXT)");
        db.execSQL("CREATE TABLE visits (visit_id TEXT, base_entity_id TEXT, visit_type TEXT, processed INTEGER, visit_date INTEGER, visit_json TEXT, form_submission_id TEXT, updated_at INTEGER)");
        db.execSQL("CREATE TABLE visit_details (visit_id TEXT, visit_key TEXT, details TEXT, processed INTEGER)");
        db.execSQL("CREATE TABLE event (baseEntityId TEXT, eventType TEXT, eventDate TEXT)");
        db.execSQL("CREATE TABLE ec_mothermentor_mobilization (base_entity_id TEXT PRIMARY KEY, sh_tarehe TEXT, sh_mada TEXT, elim_m TEXT, elim_f TEXT, referred_male TEXT, referred_female TEXT, facility_referral_services TEXT)");
        db.execSQL("INSERT INTO event VALUES ('mother','Mother Mentor Enrollment','2026-03-01')");
        db.execSQL("INSERT INTO ec_mothermentor_enrollment (base_entity_id) VALUES ('mother')");
        String april = "2026-04-30";
        String may = "2026-05-03";
        for (String day : new String[]{april, may}) {
            visit(db, "mother", "MotherMentor Services", day,
                    "attendance_type", "new", "mama_enrollment_id", "one",
                    "has_been_linked_to_psychosocial_support_group", "yes",
                    "mama_tarehe_kujifungua", april, "mama_child_status", "alive",
                    "mama_carried_delivery", String.valueOf(day.equals(may)));
            for (String stage : new String[]{"six_weeks", "nine_months", "eighteen_months"}) {
                visit(db, stage, "MotherMentor Child EID Follow-up Visit", day,
                        "follow_up_status", "found", "child_eid_arrived_at_facility", "yes",
                        "child_eid_test_type", stage, "mama_hei_test_done", "yes", "mama_hei_test_date", day);
            }
        }
        visit(db, "traced", "MotherMentor Follow-up Visit", may, "follow_up_status", "found",
                "returned_to_facility", "yes", "facility_return_date", april);
        visit(db, "partner", "MotherMentor Partner Follow-up Visit", april, "follow_up_status", "found",
                "partner_linkage_id", "link", "partner_facility_agreement", "agreed");
        visit(db, "partner", "MotherMentor Partner Follow-up Visit", may, "partner_linkage_id", "link",
                "partner_follow_up_phase", "referral", "partner_testing_referral_given", "yes");
        db.execSQL("INSERT INTO ec_mothermentor_mobilization (base_entity_id,sh_tarehe,referred_female)"
                + " VALUES ('outreach','2026-04-02','5'), ('malformed','2026-05-02','invalid')");
    }

    private void visit(SQLiteDatabase db, String client, String type, String day, String... details) {
        String id = client + day;
        db.execSQL("INSERT INTO visits (visit_id,base_entity_id,visit_type,processed) VALUES (?,?,?,1)",
                new Object[]{id, client, type});
        String insert = "INSERT INTO visit_details VALUES (?,?,?,0)";
        db.execSQL(insert, new Object[]{id, "mothermentor_visit_date", day});
        for (int i = 0; i < details.length; i += 2) {
            db.execSQL(insert, new Object[]{id, details[i], details[i + 1]});
        }
    }

    @Test
    public void rendersWorkbookInsideReportActivityWithoutInventingUnavailableCounts() throws Exception {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Context context = instrumentation.getTargetContext();
        Intent intent = new Intent(context, MotherMentorReportsViewActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(ChwReportsViewActivity.ARG_REPORT_PATH, Constants.ReportConstants.ReportPaths.MOTHER_MENTOR_REPORT_PATH)
                .putExtra(ChwReportsViewActivity.ARG_REPORT_DATE, "April 2026")
                .putExtra(ChwReportsViewActivity.ARG_REPORT_TITLE, R.string.mother_mentor_reports)
                // Avoid opening an unauthenticated database before replacing the bridge below.
                .putExtra(ChwReportsViewActivity.ARG_REPORT_TYPE, "rendering-fixture");
        MotherMentorReportsViewActivity activity = (MotherMentorReportsViewActivity) instrumentation.startActivitySync(intent);
        WebView webView = activity.findViewById(R.id.webview);
        instrumentation.runOnMainSync(() -> {
            webView.addJavascriptInterface(new FixtureBridge(), "Android");
            webView.stopLoading();
            webView.loadUrl("https://appassets.androidplatform.net/assets/reports/mother-mentor-report.html");
        });

        JSONObject rendered = null;
        long deadline = SystemClock.uptimeMillis() + 15000;
        while (SystemClock.uptimeMillis() < deadline) {
            String output = evaluate(instrumentation, webView,
                    "JSON.stringify({rows:document.querySelectorAll('#report_body tr').length,"
                            + "numbers:[...document.querySelectorAll('#report_body .number-cell')].map(c=>c.textContent).join(','),"
                            + "label5:document.getElementById('mm-5')?.closest('tr')?.querySelector('th')?.textContent,"
                            + "birthBoy:document.getElementById('mm-7-boys-male-under-1m')?.textContent,"
                            + "householdAgeClosed:!document.getElementById('mm-15-female-25-59'),"
                            + "period:document.getElementById('report_period')?.textContent,"
                            + "facility:document.getElementById('reporting_facility')?.textContent,"
                            + "psg:document.getElementById('mm-3')?.textContent,"
                            + "zero:document.getElementById('mm-4')?.textContent,"
                            + "sixWeek:document.getElementById('mm-8')?.textContent,"
                            + "child:document.getElementById('mm-9')?.textContent,"
                            + "girls:document.getElementById('mm-9-girls-female-1-11m')?.textContent,"
                            + "partnerTests:document.getElementById('mm-12')?.textContent,"
                            + "finalTest:document.getElementById('mm-10')?.textContent,"
                            + "positiveGirl:document.getElementById('mm-10-positive-female-12-23m')?.textContent,"
                            + "negativeBoy:document.getElementById('mm-10-negative-male-12-23m')?.textContent,"
                            + "partnerEducation:document.getElementById('mm-13')?.textContent,"
                            + "unavailable:document.getElementById('mm-13-hiv')?.textContent,"
                            + "households:document.getElementById('mm-14')?.textContent,"
                            + "householdCounselled:document.getElementById('mm-15')?.textContent,"
                            + "householdMale:document.getElementById('mm-15-male-total')?.textContent,"
                            + "householdFemale:document.getElementById('mm-15-female-total')?.textContent,"
                            + "aggregate:document.getElementById('mm-18')?.textContent,"
                            + "unknownAge:document.getElementById('mm-18-female-25-59')?.textContent,"
                            + "lastVisibleElement:[...document.querySelectorAll('main > *')]"
                            + ".filter(element=>element.getClientRects().length).pop()?.className,"
                            + "signOffHidden:document.querySelector('.signatures')?.getClientRects().length===0,"
                            + "notesAbsent:!document.querySelector('.legend,#counting_notes,#coverage_note,#unclassified_note'),"
                            + "errorHidden:document.getElementById('report_error')?.hidden,"
                            + "referrals:document.getElementById('mm-19')?.textContent})");
            Object decoded = new JSONTokener(output).nextValue();
            if (decoded instanceof String) {
                rendered = new JSONObject((String) decoded);
                if ("3".equals(rendered.optString("psg"))) break;
            }
            SystemClock.sleep(100);
        }
        assertTrue("Report fixture did not load", rendered != null);
        assertEquals(36, rendered.getInt("rows"));
        assertEquals("1,2,3,4,5,6,7,a,b,8,a,b,9,a,b,10,a,b,11,a,b,c,d,e,f,12,13,a,b,c,14,15,16,17,18,19",
                rendered.getString("numbers"));
        assertEquals("Idadi ya wateja wa PMTCT walioelimishwa na Mama Kinara", rendered.getString("label5"));
        assertEquals("1", rendered.getString("birthBoy"));
        assertTrue(rendered.getBoolean("householdAgeClosed"));
        assertEquals("April 2026", rendered.getString("period"));
        assertEquals("TEST FIXTURE — no client data", rendered.getString("facility"));
        assertEquals("3", rendered.getString("psg"));
        assertEquals("0", rendered.getString("zero"));
        assertEquals("2", rendered.getString("sixWeek"));
        assertEquals("1", rendered.getString("child"));
        assertEquals("1", rendered.getString("girls"));
        assertEquals("2", rendered.getString("partnerTests"));
        assertEquals("3", rendered.getString("finalTest"));
        assertEquals("1", rendered.getString("positiveGirl"));
        assertEquals("1", rendered.getString("negativeBoy"));
        assertEquals("—", rendered.getString("partnerEducation"));
        assertEquals("—", rendered.getString("unavailable"));
        assertEquals("2", rendered.getString("households"));
        assertEquals("5", rendered.getString("householdCounselled"));
        assertEquals("—", rendered.getString("householdMale"));
        assertEquals("—", rendered.getString("householdFemale"));
        assertEquals("10", rendered.getString("aggregate"));
        assertEquals("—", rendered.getString("unknownAge"));
        assertEquals("report-table", rendered.getString("lastVisibleElement"));
        assertTrue(rendered.getBoolean("signOffHidden"));
        assertTrue(rendered.getBoolean("notesAbsent"));
        assertTrue(rendered.getBoolean("errorHidden"));
        assertEquals("1", rendered.getString("referrals"));

        File evidence = context.getExternalFilesDir(null);
        try (FileOutputStream output = new FileOutputStream(new File(evidence, "mother-mentor-report-fixture.json"))) {
            output.write(rendered.toString(2).getBytes(StandardCharsets.UTF_8));
        }
        if (Boolean.parseBoolean(InstrumentationRegistry.getArguments()
                .getString("captureScreenshot", "true"))) {
            Bitmap screenshot = instrumentation.getUiAutomation().takeScreenshot();
            try (FileOutputStream output = new FileOutputStream(new File(evidence, "mother-mentor-report-fixture.png"))) {
                screenshot.compress(Bitmap.CompressFormat.PNG, 100, output);
            }
            screenshot.recycle();
        }
        // Optional bounded capture window for an external UIAutomator dump during manual QA.
        String captureWindow = InstrumentationRegistry.getArguments().getString("captureWindowMs", "0");
        SystemClock.sleep(Math.min(30000, Long.parseLong(captureWindow)));
        // A broken bridge must show an error and unavailable cells, never fabricated zeros.
        instrumentation.runOnMainSync(() -> {
            webView.addJavascriptInterface(new InvalidFixtureBridge(), "Android");
            webView.reload();
        });
        boolean failureDisplayed = false;
        deadline = SystemClock.uptimeMillis() + 15000;
        while (SystemClock.uptimeMillis() < deadline) {
            String state = evaluate(instrumentation, webView,
                    "!!document.getElementById('report_error') && !document.getElementById('report_error').hidden "
                            + "&& document.getElementById('mm-3').textContent === '—'");
            if ("true".equals(state)) { failureDisplayed = true; break; }
            SystemClock.sleep(100);
        }
        assertTrue("Invalid report data must show unavailable cells and an error", failureDisplayed);
        instrumentation.runOnMainSync(activity::finish);
    }

    private String evaluate(Instrumentation instrumentation, WebView webView, String script) throws Exception {
        AtomicReference<String> output = new AtomicReference<>();
        CountDownLatch result = new CountDownLatch(1);
        instrumentation.runOnMainSync(() -> webView.evaluateJavascript(script, value -> {
            output.set(value);
            result.countDown();
        }));
        assertTrue("WebView did not return its rendered state", result.await(20, TimeUnit.SECONDS));
        return output.get();
    }

    public static class InvalidFixtureBridge extends FixtureBridge {
        @Override @JavascriptInterface public String getDataForReport() { return "invalid json"; }
    }

    public static class FixtureBridge {
        @JavascriptInterface
        public String getDataPeriod() { return "April 2026"; }

        @JavascriptInterface
        public String getReportingFacility() { return "TEST FIXTURE — no client data"; }

        @JavascriptInterface
        public String getDataForReport() {
            return "{\"nameValuePairs\":{\"mm-3\":3,\"mm-3-male-total\":1,\"mm-3-female-total\":2,"
                    + "\"mm-3-male-20-24\":1,\"mm-3-female-25-59\":2,\"mm-4\":0,"
                    + "\"mm-8\":2,\"mm-12\":2,\"mm-10\":3,"
                    + "\"mm-10-positive-female-12-23m\":1,\"mm-10-negative-male-12-23m\":1,"
                    + "\"mm-7-boys-male-under-1m\":1,\"mm-7-unknown-sex\":1,\"mm-13-missing-records\":2,"
                    + "\"mm-11-missing-records\":2,\"mm-9\":1,\"mm-9-girls-female-1-11m\":1,\"mm-5\":4,\"mm-5-unclassified\":1,"
                    + "\"mm-14\":2,\"mm-15\":5,\"mm-15-role-visits\":1,\"mm-15-missing-records\":0,"
                    + "\"mm-18\":10,\"mm-18-male-total\":3,\"mm-18-female-total\":7,\"mm-19\":1}}";
        }
    }
}
