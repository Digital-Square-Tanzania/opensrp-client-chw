package org.smartregister.chw.activity;

import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.webkit.WebView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.appbar.AppBarLayout;

import org.apache.commons.lang3.StringUtils;
import org.smartregister.chw.R;
import org.smartregister.chw.util.AllClientsUtils;
import org.smartregister.chw.util.Constants;
import org.smartregister.chw.util.ReportUtils;
import org.smartregister.util.LangUtils;
import org.smartregister.view.customcontrols.CustomFontTextView;

import java.util.Locale;

public class ChwReportsViewActivity  extends AppCompatActivity {
    protected static final String ARG_REPORT_PATH = "ARG_REPORT_PATH";
    protected static final String ARG_REPORT_TITLE = "ARG_REPORT_TITLE";
    protected static final String ARG_REPORT_DATE = "ARG_REPORT_DATE";
    protected static final String ARG_REPORT_TYPE = "ARG_REPORT_TYPE";
    public static WebView printWebView;
    protected CustomFontTextView toolBarTextView;
    protected AppBarLayout appBarLayout;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isSelectedReportAllowed(AllClientsUtils.isMamaKinaraUser())) {
            finish();
            return;
        }

        setContentView(R.layout.activity_reports_view);

        String language = LangUtils.getLanguage(this);

        Locale locale = new Locale(language);
        Locale.setDefault(locale);
        Configuration config = getBaseContext().getResources().getConfiguration();
        config.locale = locale;
        getBaseContext().getResources().updateConfiguration(config,
                getBaseContext().getResources().getDisplayMetrics());

        String reportPath = getIntent().getStringExtra(ARG_REPORT_PATH);
        String reportDate = getIntent().getStringExtra(ARG_REPORT_DATE);
        String reportType = getIntent().getStringExtra(ARG_REPORT_TYPE);
        int reportTitle = getIntent().getIntExtra(ARG_REPORT_TITLE, 0);
        setUpToolbar(reportTitle);
        WebView webView = findViewById(R.id.webview);
        ReportUtils.setReportPeriod(reportDate);
        ReportUtils.loadReportView(reportPath, webView, this, reportType);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isSelectedReportAllowed(AllClientsUtils.isMamaKinaraUser())) {
            finish();
        }
    }

    private boolean isSelectedReportAllowed(boolean isMamaKinaraUser) {
        return !isMamaKinaraUser
                || (Constants.ReportConstants.ReportPaths.MOTHER_MENTOR_REPORT_PATH.equals(
                        getIntent().getStringExtra(ARG_REPORT_PATH))
                && Constants.ReportConstants.ReportTypes.MOTHER_MENTOR_REPORT.equals(
                        getIntent().getStringExtra(ARG_REPORT_TYPE)));
    }

    public void setUpToolbar(int reportTitle) {
        Toolbar toolbar = findViewById(org.smartregister.chw.core.R.id.back_to_nav_toolbar);
        toolBarTextView = toolbar.findViewById(org.smartregister.chw.core.R.id.toolbar_title);
        setSupportActionBar(toolbar);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
            final Drawable upArrow = getResources().getDrawable(org.smartregister.chw.core.R.drawable.ic_arrow_back_white_24dp);
            actionBar.setHomeAsUpIndicator(upArrow);
            actionBar.setElevation(0);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
        if (StringUtils.isNotBlank(getString(reportTitle))) {
            toolBarTextView.setText(getString(reportTitle));
        } else {
            toolBarTextView.setText(R.string.reports_title);
        }
        toolBarTextView.setOnClickListener(v -> finish());
        appBarLayout = findViewById(org.smartregister.chw.core.R.id.app_bar);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            appBarLayout.setOutlineProvider(null);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.reports_view_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_print) {
            boolean isMamaKinaraUser = AllClientsUtils.isMamaKinaraUser();
            if (!isSelectedReportAllowed(isMamaKinaraUser)) {
                finish();
                return true;
            }

            WebView reportWebView = printWebView;
            // The shared print reference may still belong to a previous report while this one loads.
            if (reportWebView != null && (!isMamaKinaraUser || reportWebView == findViewById(R.id.webview))) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    ReportUtils.printTheWebPage(reportWebView, this);
                } else {
                    Toast.makeText(this, "Not available for device below Android LOLLIPOP", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "WebPage not fully loaded", Toast.LENGTH_SHORT).show();
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
