package org.smartregister.chw.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;
import static org.smartregister.AllConstants.TEAM_ROLE_IDENTIFIER;

import android.app.Application;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.view.ContextThemeWrapper;
import android.view.MenuInflater;
import android.widget.TextView;

import androidx.appcompat.view.menu.MenuBuilder;

import net.zetetic.database.sqlcipher.SQLiteDatabase;

import org.joda.time.DateTimeUtils;
import org.joda.time.LocalDate;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.R;
import org.smartregister.chw.activity.AboveFiveChildProfileActivity;
import org.smartregister.chw.activity.AllClientsMemberProfileActivity;
import org.smartregister.chw.activity.ChildProfileActivity;
import org.smartregister.chw.activity.FamilyOtherMemberProfileActivity;
import org.smartregister.chw.application.ChwApplication;
import org.smartregister.chw.core.activity.CoreFamilyOtherMemberProfileActivity;
import org.smartregister.chw.core.application.CoreChwApplication;
import org.smartregister.chw.dao.FamilyDao;
import org.smartregister.chw.hiv.dao.HivDao;
import org.smartregister.chw.model.FamilyDetailsModel;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.chw.presenter.AboveFiveChildProfilePresenter;
import org.smartregister.chw.repository.MotherMentorChildEidRepository;
import org.smartregister.chw.tbleprosy.dao.TbLeprosyDao;
import org.smartregister.commonregistry.CommonPersonObjectClient;
import org.smartregister.family.util.DBConstants;
import org.smartregister.repository.AllSharedPreferences;
import org.smartregister.repository.Repository;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class MotherMentorEnrollmentMenuTest {
    private ChwApplication.Flavor flavor;
    private MockedStatic<ChwApplication> application;
    private MockedStatic<org.smartregister.util.Utils> coreUtils;
    private MockedStatic<MotherMentorDao> enrollments;
    private SharedPreferences rolePreferences;

    @Before
    public void setUp() {
        setDate(24);
        flavor = mock(ChwApplication.Flavor.class);
        when(flavor.hasMotherMentor()).thenReturn(true);
        application = mockStatic(ChwApplication.class);
        application.when(ChwApplication::getApplicationFlavor).thenReturn(flavor);
        enrollments = mockStatic(MotherMentorDao.class);
        AllSharedPreferences preferences = mock(AllSharedPreferences.class);
        rolePreferences = mock(SharedPreferences.class);
        when(rolePreferences.getString(TEAM_ROLE_IDENTIFIER, "")).thenReturn("");
        when(preferences.getPreferences()).thenReturn(rolePreferences);
        coreUtils = mockStatic(org.smartregister.util.Utils.class, invocation ->
                "getAllSharedPreferences".equals(invocation.getMethod().getName())
                        ? preferences : invocation.callRealMethod());
    }

    @After
    public void tearDown() {
        coreUtils.close();
        enrollments.close();
        application.close();
        DateTimeUtils.setCurrentMillisSystem();
    }

    @Test
    public void hidesBothActionsForGirlsAgedThreeAndNine() {
        assertActions("Female", "2023-11-24", false);
        assertActions("Female", "2017-11-24", false);
    }

    @Test
    public void offersBothActionsStartingOnTheTenthBirthday() {
        setDate(23);
        assertActions("Female", "2016-11-24", false);
        setDate(24);
        assertActions("Female", "2016-11-24", true);
    }

    @Test
    public void offersBothActionsForA50YearOldWoman() {
        assertActions("female", "1976-11-24", true);
    }

    @Test
    public void hidesBothActionsForMalesBelowAtAndAboveTen() {
        assertActions("Male", "2017-11-24", false);
        assertActions("Male", "2016-11-24", false);
        assertActions("Male", "1976-11-24", false);
    }

    @Test
    public void hidesBothActionsWhenAgeOrSexIsUnknown() {
        assertActions("Female", "", false);
        assertActions("Female", "invalid", false);
        assertActions("", "1976-11-24", false);
    }

    @Test
    public void disabledFeatureHidesBothActionsForAnOtherwiseEligibleClient() {
        when(flavor.hasMotherMentor()).thenReturn(false);
        assertActions("Female", "1976-11-24", false);
    }

    @Test
    public void bothProfileMenusHideOpenEnrollmentsAndOfferThemAgainWhenClosed() {
        CommonPersonObjectClient client = client("Female", "1990-11-24");
        String clientId = client.entityId();
        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentor(clientId)).thenReturn(true);
        Context context = localizedContext(Locale.ENGLISH);
        MenuBuilder allClients = profileMenu(AllClientsMemberProfileActivity.class, client, context);
        MenuBuilder allHouseholds = profileMenu(FamilyOtherMemberProfileActivity.class, client, context);

        assertActions(allClients, false, true);
        assertActions(allHouseholds, false, true);

        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentorIit(clientId)).thenReturn(true);
        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentor(clientId)).thenReturn(false);
        AllClientsUtils.updateMotherMentorEnrollmentItems(allClients, client);
        AllClientsUtils.updateMotherMentorEnrollmentItems(allHouseholds, client);

        assertActions(allClients, true, false);
        assertActions(allHouseholds, true, false);
    }

    @Test
    public void bothProfileRoutesShowTheEnglishPmtctEnrollmentLabel() {
        assertProfileTitles(Locale.ENGLISH, "PMTCT Services Enrolment", false);
    }

    @Test
    public void bothProfileRoutesShowTheKiswahiliPmtctEnrollmentLabel() {
        assertProfileTitles(new Locale("sw"), "Usajili wa huduma za PMTCT", false);
    }

    @Test
    public void mamaKinaraKeepsOnlyItsEnrollmentsAndProfileActionsInBothLocales() {
        setRole("PE_MAMA_KINARA");
        when(flavor.hasHIV()).thenReturn(true);
        when(flavor.hasTbLeprosy()).thenReturn(true);
        try (MockedStatic<HivDao> hiv = mockStatic(HivDao.class);
                MockedStatic<TbLeprosyDao> tb = mockStatic(TbLeprosyDao.class)) {
            assertProfileTitles(Locale.ENGLISH, "PMTCT Services Enrolment", true);
            assertProfileTitles(new Locale("sw"), "Usajili wa huduma za PMTCT", true);
        }
    }

    @Test
    public void mamaKinaraUsesExactAgeAndIndependentOpenCardChecksInBothRoutes() {
        setRole("PE_MAMA_KINARA");
        CommonPersonObjectClient tenToday = client("Female", "2016-11-24");
        Context context = localizedContext(Locale.ENGLISH);
        setDate(23);
        for (MenuBuilder menu : bothProfileMenus(tenToday, context)) {
            assertActions(menu, false, false);
            assertProfileActions(menu);
        }
        setDate(24);
        for (MenuBuilder menu : bothProfileMenus(tenToday, context)) {
            assertActions(menu, true, true);
        }
        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentor(tenToday.entityId()))
                .thenReturn(true);
        for (MenuBuilder menu : bothProfileMenus(tenToday, context)) {
            assertActions(menu, false, true);
        }
        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentor(tenToday.entityId()))
                .thenReturn(false);
        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentorIit(tenToday.entityId()))
                .thenReturn(true);
        for (MenuBuilder menu : bothProfileMenus(tenToday, context)) {
            assertActions(menu, true, false);
        }
        for (MenuBuilder menu : bothProfileMenus(client("Male", "2000-11-24"), context)) {
            assertActions(menu, false, false);
            assertProfileActions(menu);
        }
    }

    @Test
    public void cbhsRoleKeepsCbhsEnrollmentAndExistingProfileMenuInBothRoutes() {
        setRole("cbhs_provider");
        Context context = localizedContext(Locale.ENGLISH);
        CommonPersonObjectClient client = client("Female", "1990-11-24");
        try (MockedStatic<HivDao> hiv = mockStatic(HivDao.class)) {
            for (MenuBuilder menu : bothProfileMenus(client, context)) {
                assertTrue(menu.findItem(R.id.action_cbhs_registration).isVisible());
                assertTrue(menu.findItem(R.id.action_registration).isVisible());
                assertTrue(menu.findItem(R.id.action_remove_member).isVisible());
                assertFalse(menu.findItem(R.id.action_location_info).isVisible());
                assertActions(menu, true, true);
            }
        }
    }

    @Test
    public void mamaKinaraCanOpenLocationInfoForAHouseholdMember() {
        setRole("PE_MAMA_KINARA");
        CommonPersonObjectClient client = client("Female", "1990-11-24");
        FamilyDetailsModel family = new FamilyDetailsModel(
                "synthetic-family", "synthetic-head", "synthetic-caregiver", "Synthetic family");
        family.setVillageTown("Synthetic village");
        MenuBuilder menu = profileMenu(FamilyOtherMemberProfileActivity.class,
                client, localizedContext(Locale.ENGLISH));
        try (MockedStatic<FamilyDao> families = mockStatic(FamilyDao.class)) {
            families.when(() -> FamilyDao.getFamilyDetail(client.entityId())).thenReturn(family);
            assertTrue(menu.performIdentifierAction(R.id.action_location_info, 0));
        }
        Dialog dialog = ShadowDialog.getLatestDialog();
        TextView message = dialog.findViewById(android.R.id.message);
        assertEquals("Synthetic village", message.getText().toString());
        dialog.dismiss();
    }

    @Test
    public void youngChildRouteKeepsProfileActionsAndOffersOnlyEligibleDirectEid() {
        setRole("PE_MAMA_KINARA");
        Context context = localizedContext(Locale.ENGLISH);
        ChildProfileActivity activity = spy(Robolectric.buildActivity(ChildProfileActivity.class).get());
        ReflectionHelpers.setField(activity, "childBaseEntityId", "synthetic-child");
        doReturn(new MenuInflater(context)).when(activity).getMenuInflater();
        MenuBuilder menu = new MenuBuilder(context);
        Repository repository = mock(Repository.class);
        CoreChwApplication coreApplication = mock(CoreChwApplication.class);
        AtomicBoolean eligible = new AtomicBoolean(true);
        when(coreApplication.getRepository()).thenReturn(repository);
        when(repository.getReadableDatabase()).thenReturn(mock(SQLiteDatabase.class));

        activity.onCreateOptionsMenu(menu);
        try (MockedStatic<CoreChwApplication> core = mockStatic(CoreChwApplication.class);
                MockedConstruction<MotherMentorChildEidRepository> childRepositories =
                        mockConstruction(MotherMentorChildEidRepository.class, (childRepository, args) ->
                                when(childRepository.canEnrollDirectChild("synthetic-child", true))
                                        .thenAnswer(ignored -> eligible.get()))) {
            core.when(CoreChwApplication::getInstance).thenReturn(coreApplication);
            activity.onPrepareOptionsMenu(menu);
            assertProfileActions(menu);
            assertTrue(menu.findItem(R.id.action_mothermentor_direct_child_eid).isVisible());
            assertFalse(menu.findItem(R.id.action_iccm_registration).isVisible());
            assertFalse(menu.findItem(R.id.action_malaria_registration).isVisible());
            assertNull(menu.findItem(R.id.action_mother_mentor_enrollment));

            eligible.set(false);
            activity.onPrepareOptionsMenu(menu);
            assertFalse(menu.findItem(R.id.action_mothermentor_direct_child_eid).isVisible());
        }
    }

    @Test
    public void olderChildRouteOffersPmtctAndIitWhenAFemaleReachesTen() {
        setRole("PE_MAMA_KINARA");
        Context context = localizedContext(Locale.ENGLISH);
        AboveFiveChildProfileActivity activity =
                spy(Robolectric.buildActivity(AboveFiveChildProfileActivity.class).get());
        doReturn(new MenuInflater(context)).when(activity).getMenuInflater();
        AboveFiveChildProfilePresenter presenter = mock(AboveFiveChildProfilePresenter.class);
        doReturn(presenter).when(activity).presenter();
        when(presenter.getChildClient()).thenReturn(client("Female", "2016-11-24"));
        MenuBuilder menu = new MenuBuilder(context);

        setDate(23);
        activity.onCreateOptionsMenu(menu);
        activity.onPrepareOptionsMenu(menu);
        assertActions(menu, false, false);
        assertProfileActions(menu);
        assertFalse(menu.findItem(R.id.action_anc_registration).isVisible());
        assertNull(menu.findItem(R.id.action_mothermentor_direct_child_eid));

        setDate(24);
        activity.onPrepareOptionsMenu(menu);
        assertActions(menu, true, true);
        assertEquals("PMTCT Services Enrolment",
                menu.findItem(R.id.action_mother_mentor_enrollment).getTitle().toString());
    }

    private void setRole(String role) {
        when(rolePreferences.getString(TEAM_ROLE_IDENTIFIER, "")).thenReturn(role);
    }

    private void assertProfileTitles(Locale locale, String expected, boolean mamaKinara) {
        CommonPersonObjectClient client = client("Female", "1990-11-24");
        Context context = localizedContext(locale);
        for (MenuBuilder menu : bothProfileMenus(client, context)) {
            assertActions(menu, true, true);
            assertEquals(expected, menu.findItem(R.id.action_mother_mentor_enrollment).getTitle().toString());
            assertNull(menu.findItem(R.id.action_mother_mentor_registration));
            if (mamaKinara) {
                assertProfileActions(menu);
                assertFalse(menu.findItem(R.id.action_cbhs_registration).isVisible());
                assertFalse(menu.findItem(R.id.action_tbleprosy_screening).isVisible());
                assertFalse(menu.findItem(R.id.action_anc_registration).isVisible());
                assertFalse(menu.findItem(R.id.action_pregnancy_out_come).isVisible());
            }
        }
    }

    private void assertProfileActions(MenuBuilder menu) {
        assertTrue(menu.findItem(R.id.action_registration).isVisible());
        assertTrue(menu.findItem(R.id.action_location_info).isVisible());
        assertTrue(menu.findItem(R.id.action_remove_member).isVisible());
    }

    private MenuBuilder[] bothProfileMenus(CommonPersonObjectClient client, Context context) {
        return new MenuBuilder[] {
            profileMenu(AllClientsMemberProfileActivity.class, client, context),
            profileMenu(FamilyOtherMemberProfileActivity.class, client, context)
        };
    }

    private MenuBuilder profileMenu(Class<? extends CoreFamilyOtherMemberProfileActivity> type,
            CommonPersonObjectClient client, Context context) {
        CoreFamilyOtherMemberProfileActivity activity = spy(Robolectric.buildActivity(type).get());
        activity.setTheme(R.style.Theme_AppCompat);
        ReflectionHelpers.setField(activity, "commonPersonObject", client);
        ReflectionHelpers.setField(activity, "baseEntityId", client.entityId());
        doReturn(new MenuInflater(context)).when(activity).getMenuInflater();
        MenuBuilder menu = new MenuBuilder(context);
        activity.onCreateOptionsMenu(menu);
        return menu;
    }

    private Context localizedContext(Locale locale) {
        Application application = RuntimeEnvironment.getApplication();
        Configuration configuration = new Configuration(application.getResources().getConfiguration());
        configuration.setLocale(locale);
        return new ContextThemeWrapper(application.createConfigurationContext(configuration), R.style.Theme_AppCompat);
    }

    private void assertActions(String gender, String dob, boolean expected) {
        assertActions(menu(client(gender, dob)), expected, expected);
    }

    private CommonPersonObjectClient client(String gender, String dob) {
        Map<String, String> columns = new HashMap<>();
        columns.put(DBConstants.KEY.GENDER, gender);
        columns.put(DBConstants.KEY.DOB, dob);
        CommonPersonObjectClient client = new CommonPersonObjectClient("synthetic-client", columns, "");
        client.setColumnmaps(columns);
        return client;
    }

    private MenuBuilder menu(CommonPersonObjectClient client) {
        Application context = RuntimeEnvironment.getApplication();
        MenuBuilder menu = new MenuBuilder(context);
        new MenuInflater(context).inflate(org.smartregister.chw.core.R.menu.other_member_menu, menu);
        AllClientsUtils.updateOptionsMenu(menu, client);
        return menu;
    }

    private void assertActions(MenuBuilder menu, boolean pmtct, boolean iit) {
        assertEquals(pmtct, menu.findItem(R.id.action_mother_mentor_enrollment).isVisible());
        assertEquals(iit, menu.findItem(R.id.action_mother_mentor_enroll_iit).isVisible());
    }

    private void setDate(int day) {
        DateTimeUtils.setCurrentMillisFixed(
                new LocalDate(2026, 11, day).toDateTimeAtStartOfDay().plusHours(12).getMillis());
    }
}
