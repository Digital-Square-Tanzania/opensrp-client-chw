package org.smartregister.chw.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;
import static org.smartregister.AllConstants.TEAM_ROLE_IDENTIFIER;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.view.ContextThemeWrapper;
import android.view.MenuInflater;
import android.view.MenuItem;

import androidx.appcompat.view.menu.MenuBuilder;

import net.zetetic.database.sqlcipher.SQLiteDatabase;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.R;
import org.smartregister.chw.application.ChwApplication;
import org.smartregister.chw.core.application.CoreChwApplication;
import org.smartregister.chw.hiv.dao.HivDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.repository.MotherMentorChildEidRepository;
import org.smartregister.chw.tbleprosy.dao.TbLeprosyDao;
import org.smartregister.commonregistry.CommonPersonObject;
import org.smartregister.commonregistry.CommonRepository;
import org.smartregister.family.domain.FamilyMetadata;
import org.smartregister.family.util.DBConstants;
import org.smartregister.repository.AllSharedPreferences;
import org.smartregister.repository.Repository;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class MamaKinaraModuleProfileMenuTest {
    private static final String CLIENT_ID = "synthetic-module-client";
    private static final String FAMILY_ID = "synthetic-household";

    private final Map<String, String> columns = new HashMap<>();
    private SharedPreferences role;
    private MockedStatic<org.smartregister.util.Utils> preferences;
    private MockedStatic<org.smartregister.family.util.Utils> familyUtils;
    private MockedStatic<ChwApplication> application;
    private MockedStatic<CoreChwApplication> coreApplication;
    private MockedConstruction<MotherMentorChildEidRepository> childRepositories;
    private MockedStatic<HivDao> hiv;
    private MockedStatic<TbLeprosyDao> tb;
    private MockedStatic<MotherMentorDao> enrollments;
    private final AtomicBoolean directChildEligible = new AtomicBoolean();

    @Before
    public void setUp() {
        columns.put(DBConstants.KEY.GENDER, "Female");
        columns.put(DBConstants.KEY.DOB, "1990-11-24");
        columns.put(DBConstants.KEY.ENTITY_TYPE, "ec_family_member");
        CommonPersonObject person = mock(CommonPersonObject.class);
        when(person.getCaseId()).thenReturn(CLIENT_ID);
        when(person.getDetails()).thenReturn(columns);
        when(person.getColumnmaps()).thenReturn(columns);
        CommonRepository clients = mock(CommonRepository.class);
        when(clients.findByBaseEntityId(CLIENT_ID)).thenReturn(person);
        org.smartregister.Context register = mock(org.smartregister.Context.class);
        when(register.commonrepository(any(String.class))).thenReturn(clients);
        FamilyMetadata metadata = new FamilyMetadata(null, null, null, "unique_id", false);
        metadata.updateFamilyMemberRegister("", "ec_family_member", "", "", "", "");
        familyUtils = mockStatic(org.smartregister.family.util.Utils.class,
                invocation -> invocation.callRealMethod());
        familyUtils.when(org.smartregister.family.util.Utils::context).thenReturn(register);
        familyUtils.when(org.smartregister.family.util.Utils::metadata).thenReturn(metadata);

        AllSharedPreferences shared = mock(AllSharedPreferences.class);
        role = mock(SharedPreferences.class);
        when(shared.getPreferences()).thenReturn(role);
        setRole("PE_MAMA_KINARA");
        preferences = mockStatic(org.smartregister.util.Utils.class, invocation ->
                "getAllSharedPreferences".equals(invocation.getMethod().getName())
                        ? shared : invocation.callRealMethod());

        application = mockStatic(ChwApplication.class);
        ChwApplication.Flavor flavor = mock(ChwApplication.Flavor.class);
        when(flavor.hasMotherMentor()).thenReturn(true);
        when(flavor.hasHIV()).thenReturn(true);
        when(flavor.hasTbLeprosy()).thenReturn(true);
        application.when(ChwApplication::getApplicationFlavor).thenReturn(flavor);
        CoreChwApplication core = mock(CoreChwApplication.class);
        Repository repository = mock(Repository.class);
        when(core.getRepository()).thenReturn(repository);
        when(repository.getReadableDatabase()).thenReturn(mock(SQLiteDatabase.class));
        coreApplication = mockStatic(CoreChwApplication.class);
        coreApplication.when(CoreChwApplication::getInstance).thenReturn(core);
        childRepositories = mockConstruction(MotherMentorChildEidRepository.class, (dao, args) ->
                when(dao.canEnrollDirectChild(CLIENT_ID, true))
                        .thenAnswer(invocation -> directChildEligible.get()));
        hiv = mockStatic(HivDao.class);
        tb = mockStatic(TbLeprosyDao.class);
        enrollments = mockStatic(MotherMentorDao.class);
    }

    @After
    public void tearDown() {
        enrollments.close();
        tb.close();
        hiv.close();
        childRepositories.close();
        coreApplication.close();
        application.close();
        preferences.close();
        familyUtils.close();
    }

    @Test
    public void tbLeprosyProfileRestrictsMamaKinaraInBothLocales() {
        assertRestrictedInBothLocales(TbLeprosyProfileActivity.class);
    }

    @Test
    public void kvpProfileRestrictsMamaKinaraInBothLocales() {
        assertRestrictedInBothLocales(KvpPrEPProfileActivity.class);
    }

    @Test
    public void aypProfileRestrictsMamaKinaraInBothLocales() {
        assertRestrictedInBothLocales(AypOutSchoolMemberProfileActivity.class);
    }

    @Test
    public void householdChildMenuRechecksDirectEidEligibilityAndKeepsProfileActions() {
        columns.put(DBConstants.KEY.DOB, "2025-11-24");
        directChildEligible.set(true);
        Activity activity = profile(TbLeprosyProfileActivity.class, Locale.ENGLISH);
        MenuBuilder menu = createMenu(activity);
        assertVisible(menu, R.id.action_mother_mentor_enrollment, false);
        assertVisible(menu, R.id.action_mother_mentor_enroll_iit, false);
        assertVisible(menu, R.id.action_mothermentor_direct_child_eid, true);
        assertVisible(menu, R.id.action_registration, true);
        assertVisible(menu, R.id.action_location_info, true);
        assertVisible(menu, R.id.action_remove_member, true);
        assertTrue(menu.performIdentifierAction(R.id.action_mothermentor_direct_child_eid, 0));
        Intent wizard = Shadows.shadowOf(activity).getNextStartedActivity();
        assertEquals(MotherMentorChildEidRegisterActivity.class.getName(), wizard.getComponent().getClassName());

        directChildEligible.set(false);
        activity.onPrepareOptionsMenu(menu);
        assertVisible(menu, R.id.action_mothermentor_direct_child_eid, false);
    }

    @Test
    public void icchwKeepsCbhsAndApplicableTbLeprosyScreening() {
        setRole("icchw");
        for (Class<? extends Activity> profile : Arrays.asList(
                TbLeprosyProfileActivity.class, KvpPrEPProfileActivity.class,
                AypOutSchoolMemberProfileActivity.class)) {
            Activity activity = profile(profile, Locale.ENGLISH);
            MenuBuilder menu = createMenu(activity);
            assertVisible(menu, R.id.action_cbhs_registration, true);
            assertVisible(menu, R.id.action_registration, true);
            assertVisible(menu, R.id.action_remove_member, true);
            assertVisible(menu, R.id.action_tbleprosy_screening, true);
        }
    }

    private void assertRestrictedInBothLocales(Class<? extends Activity> profile) {
        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentor(CLIENT_ID)).thenReturn(false);
        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentorIit(CLIENT_ID)).thenReturn(false);
        assertRestricted(profile, Locale.ENGLISH, "PMTCT Services Enrolment");
        assertRestricted(profile, new Locale("sw"), "Usajili wa huduma za PMTCT");
    }

    private void assertRestricted(Class<? extends Activity> profile, Locale locale, String pmtctTitle) {
        Activity activity = profile(profile, locale);
        MenuBuilder menu = createMenu(activity);

        assertVisible(menu, R.id.action_cbhs_registration, false);
        assertVisible(menu, R.id.action_tbleprosy_screening, false);
        assertVisible(menu, R.id.action_registration, true);
        assertVisible(menu, R.id.action_location_info, true);
        assertVisible(menu, R.id.action_remove_member, true);
        assertVisible(menu, R.id.action_mother_mentor_enrollment, true);
        assertVisible(menu, R.id.action_mother_mentor_enroll_iit, true);
        assertEquals(pmtctTitle, menu.findItem(R.id.action_mother_mentor_enrollment).getTitle().toString());
        assertLaunchesWizard(activity, menu, R.id.action_mother_mentor_enrollment,
                Constants.FORMS.MOTHER_MENTOR_ENROLLMENT);
        assertLaunchesWizard(activity, menu, R.id.action_mother_mentor_enroll_iit,
                Constants.FORMS.MOTHERMENTOR_ENROLL_IIT);

        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentor(CLIENT_ID)).thenReturn(true);
        activity.onPrepareOptionsMenu(menu);
        assertVisible(menu, R.id.action_mother_mentor_enrollment, false);
        assertVisible(menu, R.id.action_mother_mentor_enroll_iit, true);
        assertVisible(menu, R.id.action_tbleprosy_screening, false);

        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentor(CLIENT_ID)).thenReturn(false);
        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentorIit(CLIENT_ID)).thenReturn(true);
        activity.onPrepareOptionsMenu(menu);
        assertVisible(menu, R.id.action_mother_mentor_enrollment, true);
        assertVisible(menu, R.id.action_mother_mentor_enroll_iit, false);
        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentorIit(CLIENT_ID)).thenReturn(false);
    }

    private void assertLaunchesWizard(Activity activity, MenuBuilder menu, int id, String form) {
        assertTrue(menu.performIdentifierAction(id, 0));
        Intent wizard = Shadows.shadowOf(activity).getNextStartedActivity();
        assertEquals(MotherMentorRegisterActivity.class.getName(), wizard.getComponent().getClassName());
        assertEquals(CLIENT_ID, wizard.getStringExtra(Constants.ACTIVITY_PAYLOAD.BASE_ENTITY_ID));
        assertEquals(FAMILY_ID, wizard.getStringExtra(Constants.ACTIVITY_PAYLOAD.FAMILY_BASE_ENTITY_ID));
        assertEquals(form, wizard.getStringExtra(Constants.ACTIVITY_PAYLOAD.MOTHER_MENTOR_FORM_NAME));
    }

    private Activity profile(Class<? extends Activity> type, Locale locale) {
        Activity activity = spy(Robolectric.buildActivity(type).get());
        Configuration configuration = new Configuration(
                RuntimeEnvironment.getApplication().getResources().getConfiguration());
        configuration.setLocale(locale);
        Context context = new ContextThemeWrapper(
                RuntimeEnvironment.getApplication().createConfigurationContext(configuration),
                R.style.Theme_AppCompat);
        doReturn(new MenuInflater(context)).when(activity).getMenuInflater();
        doReturn(context.getResources()).when(activity).getResources();
        if (type == TbLeprosyProfileActivity.class) {
            org.smartregister.chw.tbleprosy.domain.MemberObject member =
                    mock(org.smartregister.chw.tbleprosy.domain.MemberObject.class);
            when(member.getBaseEntityId()).thenReturn(CLIENT_ID);
            when(member.getFamilyBaseEntityId()).thenReturn(FAMILY_ID);
            ReflectionHelpers.setField(activity, "memberObject", member);
        } else if (type == KvpPrEPProfileActivity.class) {
            org.smartregister.chw.kvp.domain.MemberObject member =
                    mock(org.smartregister.chw.kvp.domain.MemberObject.class);
            when(member.getBaseEntityId()).thenReturn(CLIENT_ID);
            when(member.getFamilyBaseEntityId()).thenReturn(FAMILY_ID);
            ReflectionHelpers.setField(activity, "memberObject", member);
        } else {
            org.smartregister.chw.ayp.domain.MemberObject member =
                    mock(org.smartregister.chw.ayp.domain.MemberObject.class);
            when(member.getBaseEntityId()).thenReturn(CLIENT_ID);
            when(member.getFamilyBaseEntityId()).thenReturn(FAMILY_ID);
            ReflectionHelpers.setField(activity, "memberObject", member);
        }
        return activity;
    }

    private MenuBuilder createMenu(Activity activity) {
        MenuBuilder menu = new MenuBuilder(activity);
        assertTrue(activity.onCreateOptionsMenu(menu));
        return menu;
    }

    private void setRole(String teamRole) {
        when(role.getString(TEAM_ROLE_IDENTIFIER, "")).thenReturn(teamRole);
    }

    private void assertVisible(MenuBuilder menu, int id, boolean expected) {
        MenuItem item = menu.findItem(id);
        assertEquals(menu.getContext().getResources().getResourceEntryName(id),
                expected, item != null && item.isVisible());
    }
}
