package org.smartregister.chw.application;

import static org.koin.core.context.GlobalContext.getOrNull;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Build;
import android.util.Log;

import com.crashlytics.android.Crashlytics;
import com.crashlytics.android.core.CrashlyticsCore;
import com.evernote.android.job.JobManager;
import com.mapbox.mapboxsdk.Mapbox;
import com.vijay.jsonwizard.NativeFormLibrary;
import com.vijay.jsonwizard.domain.Form;

import org.apache.commons.lang3.StringUtils;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import org.jetbrains.annotations.NotNull;
import org.json.JSONObject;
import org.koin.core.context.GlobalContextKt;
import org.smartregister.AllConstants;
import org.smartregister.Context;
import org.smartregister.CoreLibrary;
import org.smartregister.P2POptions;
import org.smartregister.chw.BuildConfig;
import org.smartregister.chw.util.Android16WindowInsets;
import org.smartregister.chw.activity.AddoLinkageRegisterActivity;
import org.smartregister.chw.activity.AgywRegisterActivity;
import org.smartregister.chw.activity.AypInSchoolRegisterActivity;
import org.smartregister.chw.activity.AypParentalRegisterActivity;
import org.smartregister.chw.activity.AllClientsRegisterActivity;
import org.smartregister.chw.activity.AncRegisterActivity;
import org.smartregister.chw.activity.AsrhRegisterActivity;
import org.smartregister.chw.activity.AypOutSchoolRegisterActivity;
import org.smartregister.chw.activity.CdpRegisterActivity;
import org.smartregister.chw.activity.CecapRegisterActivity;
import org.smartregister.chw.activity.ChildRegisterActivity;
import org.smartregister.chw.activity.FamilyProfileActivity;
import org.smartregister.chw.activity.FamilyRegisterActivity;
import org.smartregister.chw.activity.FpRegisterActivity;
import org.smartregister.chw.activity.HarmReductionRegisterActivity;
import org.smartregister.chw.activity.HarmReductionSoberHouseRegisterActivity;
import org.smartregister.chw.activity.HivIndexContactsContactsRegisterActivity;
import org.smartregister.chw.activity.HivRegisterActivity;
import org.smartregister.chw.activity.HivstRegisterActivity;
import org.smartregister.chw.activity.HpsRegisterActivity;
import org.smartregister.chw.activity.IccmRegisterActivity;
import org.smartregister.chw.activity.KvpPrEPRegisterActivity;
import org.smartregister.chw.activity.LTFURegisterActivity;
import org.smartregister.chw.activity.LoginActivity;
import org.smartregister.chw.activity.MalariaRegisterActivity;
import org.smartregister.chw.activity.MotherChampionRegisterActivity;
import org.smartregister.chw.activity.MotherMentorRegisterActivity;
import org.smartregister.chw.activity.NcdRegisterActivity;
import org.smartregister.chw.activity.PncRegisterActivity;
import org.smartregister.chw.activity.ReferralRegisterActivity;
import org.smartregister.chw.activity.SbcMonthlySocialMediaReportRegisterActivity;
import org.smartregister.chw.activity.SbcRegisterActivity;
import org.smartregister.chw.activity.TbLeprosyRegisterActivity;
import org.smartregister.chw.activity.TbRegisterActivity;
import org.smartregister.chw.activity.UpdatesRegisterActivity;
import org.smartregister.chw.agyw.AGYWLibrary;
import org.smartregister.chw.anc.AncLibrary;
import org.smartregister.chw.anc.domain.Visit;
import org.smartregister.chw.asrh.AsrhLibrary;
import org.smartregister.chw.cdp.CdpLibrary;
import org.smartregister.chw.ayp.AypLibrary;
import org.smartregister.chw.cecap.CecapLibrary;
import org.smartregister.chw.configs.AllClientsRegisterRowOptions;
import org.smartregister.chw.core.application.CoreChwApplication;
import org.smartregister.chw.core.custom_views.NavigationMenu;
import org.smartregister.chw.core.loggers.CrashlyticsTree;
import org.smartregister.chw.core.service.CoreAuthorizationService;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.core.utils.FormUtils;
import org.smartregister.chw.custom_view.NavigationMenuFlv;
import org.smartregister.chw.event.LocationSyncCompleteEvent;
import org.smartregister.chw.fp.FpLibrary;
import org.smartregister.chw.hiv.HivLibrary;
import org.smartregister.chw.hivst.HivstLibrary;
import org.smartregister.chw.harmreduction.HarmReductionLibrary;
import org.smartregister.chw.hps.HpsLibrary;
import org.smartregister.chw.job.ChwJobCreator;
import org.smartregister.chw.kvp.KvpLibrary;
import org.smartregister.chw.malaria.MalariaLibrary;
import org.smartregister.chw.model.NavigationModelFlv;
import org.smartregister.chw.mothermentor.MotherMentorLibrary;
import org.smartregister.chw.ncd.NcdLibrary;
import org.smartregister.chw.pmtct.PmtctLibrary;
import org.smartregister.chw.pnc.PncLibrary;
import org.smartregister.chw.provider.ChwAllClientsRegisterQueryProvider;
import org.smartregister.chw.referral.ReferralLibrary;
import org.smartregister.chw.repository.ChwRepository;
import org.smartregister.chw.repository.DelegatingRepository;
import org.smartregister.chw.sbc.SbcLibrary;
import org.smartregister.chw.schedulers.ChwScheduleTaskExecutor;
import org.smartregister.chw.service.ChildAlertService;
import org.smartregister.chw.sync.ChwClientProcessor;
import org.smartregister.chw.tb.TbLibrary;
import org.smartregister.chw.tbleprosy.TbLeprosyLibrary;
import org.smartregister.chw.util.ChwLocationBasedClassifier;
import org.smartregister.chw.util.FailSafeRecalledID;
import org.smartregister.chw.util.FileUtils;
import org.smartregister.chw.util.JsonFormUtils;
import org.smartregister.chw.util.LocationUtils;
import org.smartregister.chw.util.NavigationDrawerRefreshUtils;
import org.smartregister.chw.util.Utils;
import org.smartregister.commonregistry.CommonFtsObject;
import org.smartregister.configurableviews.ConfigurableViewsLibrary;
import org.smartregister.configurableviews.helper.JsonSpecHelper;
import org.smartregister.family.FamilyLibrary;
import org.smartregister.family.domain.FamilyMetadata;
import org.smartregister.family.util.AppExecutors;
import org.smartregister.family.util.Constants;
import org.smartregister.growthmonitoring.GrowthMonitoringConfig;
import org.smartregister.growthmonitoring.GrowthMonitoringLibrary;
import org.smartregister.immunization.ImmunizationLibrary;
import org.smartregister.location.helper.LocationHelper;
import org.smartregister.opd.OpdLibrary;
import org.smartregister.opd.configuration.OpdConfiguration;
import org.smartregister.receiver.SyncStatusBroadcastReceiver;
import org.smartregister.reporting.ReportingLibrary;
import org.smartregister.repository.AllSharedPreferences;
import org.smartregister.repository.Repository;
import org.smartregister.sync.P2PClassifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import io.fabric.sdk.android.Fabric;
import io.ona.kujaku.KujakuLibrary;
import timber.log.Timber;

public class ChwApplication extends CoreChwApplication {

    private static final String LOG_TAG = ChwApplication.class.getSimpleName();
    private static Flavor flavor = new ChwApplicationFlv();
    private AppExecutors appExecutors;
    private CommonFtsObject commonFtsObject;
    private String repositoryPassword;

    public static Flavor getApplicationFlavor() {
        return flavor;
    }

    public static void prepareGuideBooksFolder() {
        String rootFolder = getGuideBooksDirectory();
        createFolders(rootFolder, false);
        boolean onSdCard = FileUtils.canWriteToExternalDisk();
        if (onSdCard)
            createFolders(rootFolder, true);
    }

    private static void createFolders(String rootFolder, boolean onSdCard) {
        try {
            FileUtils.createDirectory(rootFolder, onSdCard);
        } catch (Exception e) {
            Timber.v(e);
        }
    }

    public static String getGuideBooksDirectory() {
        String[] packageName = ChwApplication.getInstance().getContext().applicationContext().getPackageName().split("\\.");
        String suffix = packageName[packageName.length - 1];
        return "opensrp_guidebooks_" + (suffix.equalsIgnoreCase("chw") ? "liberia" : suffix);
    }

    public CommonFtsObject getCommonFtsObject() {
        if (commonFtsObject == null) {

            String[] tables = flavor.getFTSTables();

            Map<String, String[]> searchMap = flavor.getFTSSearchMap();
            Map<String, String[]> sortMap = flavor.getFTSSortMap();

            commonFtsObject = new CommonFtsObject(tables);
            for (String ftsTable : commonFtsObject.getTables()) {
                commonFtsObject.updateSearchFields(ftsTable, searchMap.get(ftsTable));
                commonFtsObject.updateSortFields(ftsTable, sortMap.get(ftsTable));
            }
        }
        return commonFtsObject;
    }

    @Override
    public void onCreate() {
        // Keep dependency coverage disabled without opening the signed APK as a JAR at startup.
        if (System.getProperty("jacoco-agent.output") == null) {
            System.setProperty("jacoco-agent.output", "none");
        }
        super.onCreate();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            registerActivityLifecycleCallbacks(new Android16WindowInsets());
        }

        mInstance = this;
        context = Context.getInstance();
        context.updateApplicationContext(getApplicationContext());
        context.updateCommonFtsObject(getCommonFtsObject());

        //Necessary to determine the right form to pick from assets
        CoreConstants.JSON_FORM.setLocaleAndAssetManager(ChwApplication.getCurrentLocale(),
                ChwApplication.getInstance().getApplicationContext().getAssets());

        //Setup Navigation menu. Done only once when app is created
        NavigationMenu.setupNavigationMenu(this, new NavigationMenuFlv(), new NavigationModelFlv(),
                getRegisteredActivities(), flavor.hasP2P());

        if (BuildConfig.DEBUG) {
            Timber.plant(new Timber.DebugTree());
        } else {
            boolean crashlyticsInitialized = initializeCrashlytics();
            if (crashlyticsInitialized) {
                Timber.plant(new CrashlyticsTree(ChwApplication.getInstance().getContext().allSharedPreferences().fetchRegisteredANM()));
            } else {
                Timber.w("Crashlytics build ID missing; skipping Crashlytics initialization.");
            }
        }

        initializeLibraries();

        // init json helper
        this.jsonSpecHelper = new JsonSpecHelper(this);

        //init Job Manager
        JobManager.create(this).addJobCreator(new ChwJobCreator());

        initOfflineSchedules();

        setOpenSRPUrl();

        Configuration configuration = getApplicationContext().getResources().getConfiguration();
        String language;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            language = configuration.getLocales().get(0).getLanguage();
        } else {
            language = configuration.locale.getLanguage();
        }

        if (language.equals(Locale.FRENCH.getLanguage())) {
            saveLanguage(Locale.FRENCH.getLanguage());
        }

        // create a folder for guidebooks
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
                prepareGuideBooksFolder();
            }
        } else {
            prepareGuideBooksFolder();
        }

        EventBus.getDefault().register(this);

        if (getApplicationFlavor().hasMap()) {
            initializeMapBox();
        }
    }

    private boolean initializeCrashlytics() {
        try {
            CrashlyticsCore crashlyticsCore = new CrashlyticsCore.Builder().disabled(BuildConfig.DEBUG).build();
            Fabric.with(this, new Crashlytics.Builder().core(crashlyticsCore).build());
            return true;
        } catch (Exception e) {
            Log.e(LOG_TAG, "Failed to initialize Crashlytics", e);
            return false;
        }
    }

    protected void initializeMapBox() {
        // Init Kujaku
        Mapbox.getInstance(getApplicationContext(), BuildConfig.MAPBOX_SDK_ACCESS_TOKEN);
        KujakuLibrary.init(getApplicationContext());
    }

    private void initializeLibraries() {
        //Initialize Modules
        P2POptions p2POptions = new P2POptions(true);
        p2POptions.setAuthorizationService(flavor.hasForeignData() ? new LmhAuthorizationService() : new CoreAuthorizationService());
        p2POptions.setRecalledIdentifier(new FailSafeRecalledID());

        CoreLibrary.init(context, new ChwSyncConfiguration(), BuildConfig.BUILD_TIMESTAMP, p2POptions);
        CoreLibrary.getInstance().setEcClientFieldsFile(CoreConstants.EC_CLIENT_FIELDS);

        // init libraries
        ImmunizationLibrary.init(context, getRepository(), null, BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        ImmunizationLibrary.getInstance().setAllowSyncImmediately(flavor.saveOnSubmission());

        ConfigurableViewsLibrary.init(context);
        FamilyLibrary.init(context, getMetadata(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        AncLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        AncLibrary.getInstance().setSubmitOnSave(flavor.saveOnSubmission());

        PncLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        MalariaLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        FpLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        // Init Reporting library
        ReportingLibrary.init(context,
                new DelegatingRepository(getApplicationContext(), context.session(), this::getRepository),
                null, BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        GrowthMonitoringConfig growthMonitoringConfig = new GrowthMonitoringConfig();
        growthMonitoringConfig.setWeightForHeightZScoreFile("weight_for_height.csv");
        GrowthMonitoringLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION, growthMonitoringConfig);

        if (hasReferrals() && getOrNull() == null) {
            //Setup referral library and initialize Koin dependencies once
            ReferralLibrary.init(this);
            ReferralLibrary.getInstance().setAppVersion(BuildConfig.VERSION_CODE);
            ReferralLibrary.getInstance().setDatabaseVersion(BuildConfig.DATABASE_VERSION);
        }

        if (hasHIV()) {
            //Setup hiv library
            HivLibrary.init(this);
            HivLibrary.getInstance().setAppVersion(BuildConfig.VERSION_CODE);
            HivLibrary.getInstance().setDatabaseVersion(BuildConfig.DATABASE_VERSION);
        }

        if (hasTB()) {
            //Setup tb library
            TbLibrary.init(this);
            TbLibrary.getInstance().setAppVersion(BuildConfig.VERSION_CODE);
            TbLibrary.getInstance().setDatabaseVersion(BuildConfig.DATABASE_VERSION);
        }

        if (hasPmtct()) {
            //Setup pmtct library
            PmtctLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        }

        if (flavor.hasKvp()) {
            KvpLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        }

        if (flavor.hasTbLeprosy()) {
            TbLeprosyLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        }

        MotherMentorLibrary.init(context,
                new DelegatingRepository(getApplicationContext(), context.session(), this::getRepository),
                BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);

        if (flavor.hasHarmReduction() || flavor.hasHarmReductionSoberHouse()) {
            HarmReductionLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        }

        HivstLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);

        if (flavor.hasAGYW()) {
            //setup agyw lib
            AGYWLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        }

        if (flavor.hasSbc()) {
            SbcLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        }

        if (flavor.hasAsrh()) {
            AsrhLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        }

        if (flavor.hasCecap()) {
            CecapLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        }

        if (flavor.hasHps()) {
            HpsLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        }

        if (flavor.hasAyp()) {
            AypLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        }

        OpdLibrary.init(context, getRepository(),
                new OpdConfiguration.Builder(ChwAllClientsRegisterQueryProvider.class)
                        .setBottomNavigationEnabled(true)
                        .setOpdRegisterRowOptions(AllClientsRegisterRowOptions.class)
                        .build(),
                BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION
        );

        CdpLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);

        SyncStatusBroadcastReceiver.init(this);

        LocationHelper.init(new ArrayList<>(Arrays.asList(BuildConfig.DEBUG ? BuildConfig.ALLOWED_LOCATION_LEVELS_DEBUG : BuildConfig.ALLOWED_LOCATION_LEVELS)), BuildConfig.DEBUG ? BuildConfig.DEFAULT_LOCATION_DEBUG : BuildConfig.DEFAULT_LOCATION);

        NcdLibrary.init(context, getRepository(), BuildConfig.VERSION_CODE, BuildConfig.DATABASE_VERSION);
        // set up processor
        FamilyLibrary.getInstance().setClientProcessorForJava(ChwClientProcessor.getInstance(getApplicationContext()));
        MotherMentorLibrary.getInstance().setClientProcessorForJava(
                ChwClientProcessor.getInstance(getApplicationContext()));

        // Set display date format for date pickers in native forms
        Form form = new Form();
        form.setDatePickerDisplayFormat("dd-MM-yyyy");

        NativeFormLibrary.getInstance().setClientFormDao(CoreLibrary.getInstance().context().getClientFormRepository());
    }

    @Override
    public void onTerminate() {
        super.onTerminate();
        GlobalContextKt.stopKoin();
    }

    @Override
    public void logoutCurrentUser() {
        Intent intent = new Intent(getApplicationContext(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.addCategory(Intent.CATEGORY_HOME);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        getApplicationContext().startActivity(intent);
        context.userService().logoutSession();
    }

    @Override
    public FamilyMetadata getMetadata() {
        FamilyMetadata metadata = FormUtils.getFamilyMetadata(new FamilyProfileActivity(), getDefaultLocationLevel(), getFacilityHierarchy(), getFamilyLocationFields());

        HashMap<String, String> setting = new HashMap<>();
        setting.put(Constants.CustomConfig.FAMILY_FORM_IMAGE_STEP, JsonFormUtils.STEP1);
        setting.put(Constants.CustomConfig.FAMILY_MEMBER_FORM_IMAGE_STEP, JsonFormUtils.STEP2);
        metadata.setCustomConfigs(setting);
        return metadata;
    }

    @Override
    public ArrayList<String> getAllowedLocationLevels() {
        return new ArrayList<>(Arrays.asList(BuildConfig.DEBUG ? BuildConfig.ALLOWED_LOCATION_LEVELS_DEBUG : BuildConfig.ALLOWED_LOCATION_LEVELS));
    }

    @Override
    public ArrayList<String> getFacilityHierarchy() {
        return new ArrayList<>(Arrays.asList(BuildConfig.LOCATION_HIERACHY));
    }

    @Override
    public String getDefaultLocationLevel() {
        return BuildConfig.DEBUG ? BuildConfig.DEFAULT_LOCATION_DEBUG : BuildConfig.DEFAULT_LOCATION;
    }

    @NotNull
    public Map<String, Class> getRegisteredActivities() {
        Map<String, Class> registeredActivities = new HashMap<>();
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.ANC_REGISTER_ACTIVITY, AncRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.FAMILY_REGISTER_ACTIVITY, FamilyRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.CHILD_REGISTER_ACTIVITY, ChildRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.PNC_REGISTER_ACTIVITY, PncRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.REFERRALS_REGISTER_ACTIVITY, ReferralRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.ALL_CLIENTS_REGISTERED_ACTIVITY, AllClientsRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.HIV_REGISTER_ACTIVITY, HivRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.HIV_INDEX_REGISTER_ACTIVITY, HivIndexContactsContactsRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.LTFU_REFERRALS_REGISTER_ACTIVITY, LTFURegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.HIV_SELF_TESTING_REGISTER_ACTIVITY, HivstRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.TB_REGISTER_ACTIVITY, TbRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.CDP_REGISTER_ACTIVITY, CdpRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.KVP_PrEP_REGISTER_ACTIVITY, KvpPrEPRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.TBLEPROSY_REGISTER_ACTIVITY, TbLeprosyRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.HARM_REDUCTION_REGISTER_ACTIVITY, HarmReductionRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.HARM_REDUCTION_SOBER_HOUSE_REGISTER_ACTIVITY, HarmReductionSoberHouseRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.MALARIA_REGISTER_ACTIVITY, MalariaRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.ICCM_REGISTER_ACTIVITY, IccmRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.FP_REGISTER_ACTIVITY, FpRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.SBC_REGISTER_ACTIVITY, SbcRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.SBC_MONTHLY_SOCIAL_MEDIA_REGISTER_ACTIVITY, SbcMonthlySocialMediaReportRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.UPDATES_REGISTER_ACTIVITY, UpdatesRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.MOTHER_CHAMPION_ACTIVITY, MotherChampionRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.AGYW_REGISTER_ACTIVITY, AgywRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.ASRH_REGISTER_ACTIVITY, AsrhRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.AYP_REGISTER_ACTIVITY, AypInSchoolRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.AYP_OUT_SCHOOL_REGISTER_ACTIVITY, AypOutSchoolRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.AYP_PARENTAL_REGISTER_ACTIVITY, AypParentalRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.MOTHER_MENTOR_REGISTER_ACTIVITY, MotherMentorRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.CECAP_REGISTER_ACTIVITY, CecapRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.ADDO_LINKAGE_ACTIVITY, AddoLinkageRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.HPS_REGISTER_ACTIVITY, HpsRegisterActivity.class);
        registeredActivities.put(CoreConstants.REGISTERED_ACTIVITIES.NCD_REGISTER_ACTIVITY, NcdRegisterActivity.class);
        return registeredActivities;
    }

    @Override
    public Repository getRepository() {
        try {
            String currentPassword = CoreChwApplication.getInstance().getPassword();
            if (repository == null
                    || (StringUtils.isNotBlank(currentPassword) && !currentPassword.equals(repositoryPassword))) {
                if (repository != null) {
                    repository.close();
                }
                repository = new ChwRepository(getInstance().getApplicationContext(), context);
                repositoryPassword = currentPassword;
            }
        } catch (UnsatisfiedLinkError e) {
            Timber.e(e);
        }
        return repository;
    }

    public void setOpenSRPUrl() {
        AllSharedPreferences preferences = Utils.getAllSharedPreferences();
        preferences.savePreference(AllConstants.DRISHTI_BASE_URL,
                BuildConfig.DEBUG ? BuildConfig.opensrp_url_debug : BuildConfig.opensrp_url
        );
    }

    public boolean hasReferrals() {
        return flavor.hasReferrals();
    }

    public boolean hasHIV() {
        return flavor.hasHIV();
    }

    public boolean hasTB() {
        return flavor.hasTB();
    }

    public boolean hasADDO() {
        return LocationUtils.hasADDO();
    }


    public boolean hasPmtct() {
        return flavor.hasPmtct();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onVisitEvent(Visit visit) {
        if (visit != null) {
            Timber.v("Visit Submitted re processing Schedule for event ' %s '  : %s", visit.getVisitType(), visit.getBaseEntityId());
            if (CoreLibrary.getInstance().isPeerToPeerProcessing() || SyncStatusBroadcastReceiver.getInstance().isSyncing())
                return;

            ChwScheduleTaskExecutor.getInstance().execute(visit.getBaseEntityId(), visit.getVisitType(), visit.getDate());

            ChildAlertService.updateAlerts(visit.getBaseEntityId());
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onLocationSyncComplete(LocationSyncCompleteEvent event) {
        NavigationDrawerRefreshUtils.refreshNavigationDrawer();
    }

    public AppExecutors getAppExecutors() {
        if (appExecutors == null) {
            appExecutors = new AppExecutors();
        }
        return appExecutors;
    }

    @Override
    public P2PClassifier<JSONObject> getP2PClassifier() {
        return flavor.hasForeignData() ? new ChwLocationBasedClassifier() : null;
    }

    @Override
    public boolean getChildFlavorUtil() {
        return flavor.getChildFlavorUtil();
    }

    public interface Flavor {
        boolean hasP2P();

        boolean syncUsingPost();

        boolean hasReferrals();

        boolean flvSetFamilyLocation();

        boolean hasANC();

        boolean hasPNC();

        boolean hasChildSickForm();

        boolean hasFamilyPlanning();

        boolean hasMalaria();

        boolean hasWashCheck();

        boolean hasFamilyKitCheck();

        boolean hasRoutineVisit();

        boolean hasServiceReport();

        boolean hasStockUsageReport();

        boolean hasJobAids();

        boolean hasQR();

        boolean hasPinLogin();

        boolean hasReports();

        boolean hasTasks();

        boolean hasDefaultDueFilterForChildClient();

        boolean launchChildClientsAtLogin();

        boolean hasJobAidsVitaminAGraph();

        boolean hasHIV();

        boolean hasTB();

        boolean hasPmtct();

        boolean hasJobAidsDewormingGraph();

        boolean hasChildrenMNPSupplementationGraph();

        boolean hasJobAidsBreastfeedingGraph();

        boolean hasJobAidsBirthCertificationGraph();

        boolean hasSurname();

        boolean showMyCommunityActivityReport();

        boolean useThinkMd();

        boolean hasFamilyLocationRow();

        boolean usesPregnancyRiskProfileLayout();

        boolean splitUpcomingServicesView();

        boolean getChildFlavorUtil();

        boolean showChildrenUnder5();

        boolean hasForeignData();

        boolean showNoDueVaccineView();

        boolean prioritizeChildNameOnChildRegister();

        boolean showChildrenUnderFiveAndGirlsAgeNineToEleven();

        boolean dueVaccinesFilterInChildRegister();

        boolean includeCurrentChild();

        boolean saveOnSubmission();

        boolean relaxVisitDateRestrictions();

        boolean showLastNameOnChildProfile();

        boolean showChildrenAboveTwoDueStatus();

        boolean showFamilyServicesScheduleWithChildrenAboveTwo();

        boolean showIconsForChildrenUnderTwoAndGirlsAgeNineToEleven();

        boolean hasMap();

        boolean hasEventDateOnFamilyProfile();

        boolean hasCdp();

        boolean hasHIVST();

        boolean hasKvp();

        boolean hasTbLeprosy();

        boolean hasHarmReduction();

        boolean hasHarmReductionSoberHouse();

        boolean hasICCM();

        boolean hasAGYW();

        boolean hasSbc();

        boolean hasHps();

        boolean hasAsrh();

        boolean hasCecap();

        boolean hasADDO();

        boolean hasAyp();

        boolean hasMotherMentor();

        String[] getFTSTables();

        Map<String, String[]> getFTSSearchMap();

        Map<String, String[]> getFTSSortMap();

        boolean hasNCD();
    }

}
