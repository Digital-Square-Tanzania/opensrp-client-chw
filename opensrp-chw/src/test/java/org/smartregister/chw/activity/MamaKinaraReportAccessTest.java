package org.smartregister.chw.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.smartregister.AllConstants.TEAM_ROLE_IDENTIFIER;
import static org.smartregister.chw.activity.ChwReportsViewActivity.ARG_REPORT_PATH;
import static org.smartregister.chw.activity.ChwReportsViewActivity.ARG_REPORT_TYPE;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.MenuItem;
import android.view.View;
import android.webkit.WebView;
import android.widget.TextView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.smartregister.CoreLibrary;
import org.smartregister.chw.R;
import org.smartregister.chw.custom_view.NavigationMenuFlv;
import org.smartregister.chw.util.Constants;
import org.smartregister.chw.util.ReportUtils;
import org.smartregister.repository.AllSharedPreferences;
import org.smartregister.util.Cache;
import org.smartregister.util.LangUtils;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, shadows = MamaKinaraReportAccessTest.PrintShadow.class)
public class MamaKinaraReportAccessTest {
    private static final String MAMA_KINARA = "PE_MAMA_KINARA";
    private static final String CBHS_PROVIDER = "cbhs_provider";

    private SharedPreferences preferences;

    @Before
    public void setUp() {
        Application application = RuntimeEnvironment.getApplication();
        preferences = application.getSharedPreferences("report-role", Context.MODE_PRIVATE);
        org.smartregister.Context coreContext = mock(org.smartregister.Context.class);
        when(coreContext.applicationContext()).thenReturn(application);
        when(coreContext.allSharedPreferences()).thenReturn(new AllSharedPreferences(preferences));
        when(coreContext.typefaceCache()).thenReturn(new Cache<>());
        CoreLibrary.reset(coreContext);
    }

    @After
    public void clearPrintReferences() {
        ChwReportsViewActivity.printWebView = null;
        PrintShadow.printedView = null;
    }

    @Test
    @Config(qualifiers = "en")
    public void mamaKinaraSeesOnlyHerMonthlyReportInEnglish() {
        LangUtils.saveLanguage(RuntimeEnvironment.getApplication(), "en");
        assertMamaKinaraReportEntry("REPORTS", "Mama Kinara Monthly Report");
    }

    @Test
    @Config(qualifiers = "sw")
    public void mamaKinaraSeesOnlyHerMonthlyReportInKiswahili() {
        LangUtils.saveLanguage(RuntimeEnvironment.getApplication(), "sw");
        assertMamaKinaraReportEntry("RIPOTI", "Ripoti ya mwezi ya Mama Kinara");
    }

    @Test
    public void staleReportTileIsDeniedAndResumingRestoresTheCurrentRolesList() {
        setRole("icchw");
        InAppReportsActivity reports = openReports();
        View cbhs = reports.findViewById(R.id.cbhs_summary);
        assertEquals(View.VISIBLE, cbhs.getVisibility());
        assertEquals(View.VISIBLE, reports.findViewById(R.id.iccm_reports).getVisibility());

        setRole(MAMA_KINARA);
        cbhs.performClick();
        assertNull(Shadows.shadowOf(reports).getNextStartedActivity());
        assertVisibleReports(reports, R.id.mother_mentor_reports);

        setRole(CBHS_PROVIDER);
        reports.onResumption();
        assertVisibleReports(reports, R.id.cbhs_summary);
        cbhs.performClick();
        assertEquals(CBHSReportsActivity.class.getName(),
                Shadows.shadowOf(reports).getNextStartedActivity().getComponent().getClassName());
    }

    @Test
    public void staleMonthSelectionCannotOpenAnotherModulesPreview() {
        setRole(CBHS_PROVIDER);
        ActivityController<CBHSReportsActivity> picker = Robolectric.buildActivity(CBHSReportsActivity.class);
        CBHSReportsActivity cbhs = picker.get();
        setRole(MAMA_KINARA);
        View monthlyReport = new View(cbhs);
        monthlyReport.setId(R.id.cbhs_monthly_summary);
        cbhs.onClick(monthlyReport);
        Intent selection = Shadows.shadowOf(cbhs).getNextStartedActivity();

        CBHSReportsViewActivity preview = Robolectric.buildActivity(CBHSReportsViewActivity.class, selection)
                .create().get();
        assertTrue(preview.isFinishing());
        assertNull(preview.findViewById(R.id.webview));
    }

    @Test
    public void resumingAnOpenPreviewRechecksTheRole() {
        setRole(CBHS_PROVIDER);
        InAppReportsActivity reports = openReports();
        CBHSReportsViewActivity.startMe(reports, "cbhs-summary-monthly", "04-2026");
        ActivityController<CBHSReportsViewActivity> controller = Robolectric.buildActivity(
                CBHSReportsViewActivity.class, Shadows.shadowOf(reports).getNextStartedActivity());
        CBHSReportsViewActivity preview = controller.create().start().resume().get();
        assertFalse(preview.isFinishing());

        controller.pause();
        setRole(MAMA_KINARA);
        controller.resume();
        assertTrue(preview.isFinishing());
    }

    @Test
    public void mamaKinaraCanOpenAndPrintTheMonthlyReportUsingItsOwnWebView() {
        setRole(MAMA_KINARA);
        InAppReportsActivity reports = openReports();
        MotherMentorReportsActivity monthPicker = Robolectric.buildActivity(MotherMentorReportsActivity.class)
                .get();
        monthPicker.reportPeriod = "04-2026";
        View monthlyReport = new View(monthPicker);
        monthlyReport.setId(R.id.cbhs_monthly_summary);
        monthPicker.onClick(monthlyReport);
        Intent selection = Shadows.shadowOf(monthPicker).getNextStartedActivity();
        assertEquals(Constants.ReportConstants.ReportTypes.MOTHER_MENTOR_REPORT,
                selection.getStringExtra(ARG_REPORT_TYPE));
        assertEquals(Constants.ReportConstants.ReportPaths.MOTHER_MENTOR_REPORT_PATH,
                selection.getStringExtra(ARG_REPORT_PATH));
        MotherMentorReportsViewActivity preview = Robolectric.buildActivity(MotherMentorReportsViewActivity.class,
                selection).create().get();
        assertFalse(preview.isFinishing());
        WebView reportWebView = preview.findViewById(R.id.webview);
        assertEquals("https://appassets.androidplatform.net/assets/reports/mother-mentor-report.html",
                Shadows.shadowOf(reportWebView).getLastLoadedUrl());

        MenuItem print = mock(MenuItem.class);
        when(print.getItemId()).thenReturn(R.id.action_print);
        ChwReportsViewActivity.printWebView = new WebView(reports);
        assertTrue(preview.onOptionsItemSelected(print));
        assertNull(PrintShadow.printedView);

        ChwReportsViewActivity.printWebView = reportWebView;
        assertTrue(preview.onOptionsItemSelected(print));
        assertSame(reportWebView, PrintShadow.printedView);
    }

    private void assertMamaKinaraReportEntry(String reportsLabel, String monthlyReportLabel) {
        setRole(MAMA_KINARA);
        InAppReportsActivity reports = openReports();
        assertEquals(reportsLabel, reports.toolBarTextView.getText().toString());
        TextView title = reports.findViewById(R.id.textViewTitle_motherMentor);
        assertEquals(monthlyReportLabel, title.getText().toString());
        assertVisibleReports(reports, R.id.mother_mentor_reports);
        reports.findViewById(R.id.mother_mentor_reports).performClick();
        assertEquals(MotherMentorReportsActivity.class.getName(),
                Shadows.shadowOf(reports).getNextStartedActivity().getComponent().getClassName());
    }

    private InAppReportsActivity openReports() {
        InAppReportsActivity reports = Robolectric.buildActivity(InAppReportsActivity.class).get();
        assertEquals(InAppReportsActivity.class.getName(),
                new NavigationMenuFlv().getInAppReportsActivityIntent(reports).getComponent().getClassName());
        reports.setTheme(R.style.ChwTheme_NoActionBar);
        reports.setContentView(R.layout.activity_in_app_reports);
        reports.setUpToolbar();
        reports.setUpViews();
        reports.onResumption();
        return reports;
    }

    private void assertVisibleReports(InAppReportsActivity reports, int expected) {
        int[] tiles = {R.id.hps_reports, R.id.cbhs_summary, R.id.mother_mentor_reports, R.id.cdp_reports,
                R.id.agyw_reports, R.id.iccm_reports, R.id.ecd_reports, R.id.sbc_reports,
                R.id.harm_reduction_reports, R.id.harm_reduction_sober_house_reports, R.id.asrh_reports,
                R.id.cecap_reports, R.id.tb_leprosy_reports, R.id.ayp_out_school_report, R.id.kvp_reports};
        for (int id : tiles) {
            assertEquals(reports.getResources().getResourceEntryName(id),
                    id == expected ? View.VISIBLE : View.GONE, reports.findViewById(id).getVisibility());
        }
    }

    private void setRole(String role) {
        preferences.edit().putString(TEAM_ROLE_IDENTIFIER, role).apply();
    }

    @Implements(ReportUtils.class)
    public static class PrintShadow {
        static WebView printedView;

        @Implementation
        protected static void printTheWebPage(WebView view, Context context) {
            printedView = view;
        }
    }
}
