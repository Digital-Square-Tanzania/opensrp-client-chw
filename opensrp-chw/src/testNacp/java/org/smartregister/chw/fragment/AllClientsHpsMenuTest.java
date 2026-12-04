package org.smartregister.chw.fragment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;
import static org.robolectric.Shadows.shadowOf;
import static org.smartregister.AllConstants.TEAM_ROLE_IDENTIFIER;

import android.app.Application;
import android.content.Intent;
import android.content.SharedPreferences;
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
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.R;
import org.smartregister.chw.activity.AllClientsRegisterActivity;
import org.smartregister.chw.activity.HpsMemberProfileActivity;
import org.smartregister.chw.activity.MotherMentorRegisterActivity;
import org.smartregister.chw.application.ChwApplication;
import org.smartregister.chw.application.ChwApplicationFlv;
import org.smartregister.chw.ayp.dao.AypDao;
import org.smartregister.chw.cecap.dao.CecapDao;
import org.smartregister.chw.core.application.CoreChwApplication;
import org.smartregister.chw.core.dao.AncDao;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.dao.FamilyDao;
import org.smartregister.chw.fp.dao.FpDao;
import org.smartregister.chw.hivst.dao.HivstDao;
import org.smartregister.chw.hps.domain.MemberObject;
import org.smartregister.chw.kvp.dao.KvpDao;
import org.smartregister.chw.malaria.dao.IccmDao;
import org.smartregister.chw.model.FamilyDetailsModel;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.repository.MotherMentorChildEidRepository;
import org.smartregister.chw.sbc.dao.SbcDao;
import org.smartregister.chw.tbleprosy.dao.TbLeprosyDao;
import org.smartregister.chw.util.LocationUtils;
import org.smartregister.commonregistry.CommonPersonObjectClient;
import org.smartregister.repository.AllSharedPreferences;
import org.smartregister.repository.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class AllClientsHpsMenuTest {
    private static final String CLIENT_ID = "synthetic-hps-client";
    private static final String FAMILY_ID = "synthetic-hps-family";

    private final List<MockedStatic<?>> staticMocks = new ArrayList<>();
    private SharedPreferences rolePreferences;
    private MockedStatic<MotherMentorDao> enrollments;
    private MemberObject member;
    private ContextThemeWrapper context;

    @Before
    public void setUp() {
        Application app = RuntimeEnvironment.getApplication();
        context = new ContextThemeWrapper(app, R.style.Theme_AppCompat);
        rolePreferences = app.getSharedPreferences("hps-menu-test-role", Application.MODE_PRIVATE);
        AllSharedPreferences preferences = mock(AllSharedPreferences.class);
        when(preferences.getPreferences()).thenReturn(rolePreferences);
        stubStatics(org.smartregister.util.Utils.class)
                .when(org.smartregister.util.Utils::getAllSharedPreferences).thenReturn(preferences);
        stubStatics(ChwApplication.class)
                .when(ChwApplication::getApplicationFlavor).thenReturn(new ChwApplicationFlv());

        // Supply an unregistered synthetic member to each module without opening a database.
        stubStatics(AypDao.class);
        stubStatics(FamilyDao.class);
        stubStatics(LocationUtils.class);
        stubStatics(AncDao.class);
        stubStatics(FpDao.class);
        stubStatics(HivstDao.class);
        stubStatics(KvpDao.class);
        stubStatics(IccmDao.class);
        stubStatics(SbcDao.class);
        stubStatics(CecapDao.class);
        stubStatics(TbLeprosyDao.class);
        enrollments = stubStatics(MotherMentorDao.class);

        member = mock(MemberObject.class);
        when(member.getBaseEntityId()).thenReturn(CLIENT_ID);
        when(member.getFamilyBaseEntityId()).thenReturn(FAMILY_ID);
        when(member.getGender()).thenReturn("Female");
        when(member.getAge()).thenReturn(32);
    }

    @After
    public void tearDown() {
        Collections.reverse(staticMocks);
        staticMocks.forEach(MockedStatic::close);
    }

    @Test
    @Config(qualifiers = "en")
    public void mamaKinaraHpsMenuUsesEnglishEnrollmentTitles() {
        assertMamaKinaraMenu("PMTCT Services Enrolment", "Mother Mentor Enroll IIT");
    }

    @Test
    @Config(qualifiers = "sw")
    public void mamaKinaraHpsMenuUsesKiswahiliEnrollmentTitles() {
        assertMamaKinaraMenu("Usajili wa huduma za PMTCT", "Ufuatiliaji wa Mama IIT (Mama Kinara)");
    }

    @Test
    public void cbhsRoleKeepsItsExistingHpsMenu() {
        MenuBuilder menu = menu(openHpsProfile("cbhs_provider"));

        assertTrue(menu.findItem(R.id.action_cbhs_registration).isVisible());
        assertTrue(menu.findItem(R.id.action_anc_registration).isVisible());
        assertTrue(menu.findItem(R.id.action_fp_initiation).isVisible());
        assertTrue(menu.findItem(R.id.action_tbleprosy_screening).isVisible());
        assertProfileActions(menu);
    }

    @Test
    public void mamaKinaraHpsMenuRechecksEligibilityOnPrepare() {
        HpsMemberProfileActivity profile = openHpsProfile("PE_MAMA_KINARA");
        MenuBuilder menu = menu(profile);
        menu.findItem(R.id.action_cbhs_registration).setVisible(true);
        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentor(CLIENT_ID)).thenReturn(true);
        CoreChwApplication core = mock(CoreChwApplication.class);
        Repository repository = mock(Repository.class);
        when(core.getRepository()).thenReturn(repository);
        when(repository.getReadableDatabase()).thenReturn(mock(SQLiteDatabase.class));
        try (MockedStatic<CoreChwApplication> app = mockStatic(CoreChwApplication.class);
                MockedConstruction<MotherMentorChildEidRepository> childDao = mockConstruction(
                        MotherMentorChildEidRepository.class, (dao, args) ->
                                when(dao.canEnrollDirectChild(CLIENT_ID, true)).thenReturn(false))) {
            app.when(CoreChwApplication::getInstance).thenReturn(core);
            profile.onPrepareOptionsMenu(menu);
        }
        assertFalse(menu.findItem(R.id.action_cbhs_registration).isVisible());
        assertFalse(menu.findItem(R.id.action_mother_mentor_enrollment).isVisible());
        assertTrue(menu.findItem(R.id.action_mother_mentor_enroll_iit).isVisible());
        assertProfileActions(menu);
    }

    @Test
    public void mamaKinaraHpsMenuKeepsIndependentOpenCardAndAgeGuards() {
        HpsMemberProfileActivity profile = openHpsProfile("PE_MAMA_KINARA");
        when(member.getAge()).thenReturn(9);
        MenuBuilder underTen = menu(profile);
        assertFalse(underTen.findItem(R.id.action_mother_mentor_enrollment).isVisible());
        assertFalse(underTen.findItem(R.id.action_mother_mentor_enroll_iit).isVisible());
        assertProfileActions(underTen);

        when(member.getAge()).thenReturn(10);
        MenuBuilder eligible = menu(profile);
        MenuItem pmtct = eligible.findItem(R.id.action_mother_mentor_enrollment);
        MenuItem iit = eligible.findItem(R.id.action_mother_mentor_enroll_iit);
        assertTrue(pmtct.isVisible());
        assertTrue(iit.isVisible());

        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentor(CLIENT_ID)).thenReturn(true);
        MenuBuilder openPmtct = menu(profile);
        assertFalse(openPmtct.findItem(pmtct.getItemId()).isVisible());
        assertTrue(openPmtct.findItem(iit.getItemId()).isVisible());
        assertTrue(profile.onOptionsItemSelected(pmtct));
        assertNull(shadowOf(profile).getNextStartedActivity());

        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentor(CLIENT_ID)).thenReturn(false);
        enrollments.when(() -> MotherMentorDao.isRegisteredForMotherMentorIit(CLIENT_ID)).thenReturn(true);
        MenuBuilder openIit = menu(profile);
        assertTrue(openIit.findItem(pmtct.getItemId()).isVisible());
        assertFalse(openIit.findItem(iit.getItemId()).isVisible());
        assertTrue(profile.onOptionsItemSelected(iit));
        assertNull(shadowOf(profile).getNextStartedActivity());
    }

    private void assertMamaKinaraMenu(String pmtctTitle, String iitTitle) {
        HpsMemberProfileActivity profile = openHpsProfile("PE_MAMA_KINARA");
        MenuBuilder menu = menu(profile);
        assertFalse("CBHS Registration", menu.findItem(R.id.action_cbhs_registration).isVisible());
        assertFalse("ANC Registration", menu.findItem(R.id.action_anc_registration).isVisible());
        assertFalse("Family planning", menu.findItem(R.id.action_fp_initiation).isVisible());
        assertFalse("TB/Leprosy screening", menu.findItem(R.id.action_tbleprosy_screening).isVisible());
        assertProfileActions(menu);

        MenuItem pmtct = menu.findItem(R.id.action_mother_mentor_enrollment);
        MenuItem iit = menu.findItem(R.id.action_mother_mentor_enroll_iit);
        assertTrue(pmtct.isVisible());
        assertTrue(iit.isVisible());
        assertEquals(pmtctTitle, pmtct.getTitle().toString());
        assertEquals(iitTitle, iit.getTitle().toString());
        assertEquals(6, menu.getVisibleItems().size());

        assertTrue(profile.onOptionsItemSelected(pmtct));
        Intent wizard = shadowOf(profile).getNextStartedActivity();
        assertNotNull(wizard);
        assertEquals(MotherMentorRegisterActivity.class.getName(), wizard.getComponent().getClassName());
        assertEquals(CLIENT_ID, wizard.getStringExtra(Constants.ACTIVITY_PAYLOAD.BASE_ENTITY_ID));
        assertEquals(Constants.FORMS.MOTHER_MENTOR_ENROLLMENT,
                wizard.getStringExtra(Constants.ACTIVITY_PAYLOAD.MOTHER_MENTOR_FORM_NAME));
    }

    private HpsMemberProfileActivity openHpsProfile(String role) {
        rolePreferences.edit().putString(TEAM_ROLE_IDENTIFIER, role).apply();
        AllClientsRegisterActivity register = Robolectric.buildActivity(AllClientsRegisterActivity.class).get();
        if ("PE_MAMA_KINARA".equals(role)) {
            HpsMemberProfileActivity.startMe(register, CLIENT_ID);
        } else {
            AllClientsRegisterFragment fragment = mock(AllClientsRegisterFragment.class);
            doReturn(register).when(fragment).getActivity();
            CommonPersonObjectClient client = new CommonPersonObjectClient(CLIENT_ID,
                    Collections.singletonMap(AllClientsRegisterFragment.REGISTER_TYPE, CoreConstants.REGISTER_TYPE.HPS),
                    "Synthetic HPS client");
            doCallRealMethod().when(fragment).goToClientDetailActivity(client);
            fragment.goToClientDetailActivity(client);
        }

        Intent intent = shadowOf(register).getNextStartedActivity();
        assertNotNull(intent);
        assertEquals(HpsMemberProfileActivity.class.getName(), intent.getComponent().getClassName());
        assertEquals(CLIENT_ID, intent.getStringExtra(
                org.smartregister.chw.hps.util.Constants.ACTIVITY_PAYLOAD.BASE_ENTITY_ID));
        HpsMemberProfileActivity profile = spy(Robolectric.buildActivity(HpsMemberProfileActivity.class, intent).get());
        doReturn(new MenuInflater(context)).when(profile).getMenuInflater();
        doReturn(context.getResources()).when(profile).getResources();
        ReflectionHelpers.setField(profile, "memberObject", member);
        ReflectionHelpers.setField(profile, "headedFamilies",
                Collections.singletonList(mock(FamilyDetailsModel.class)));
        return profile;
    }

    private MenuBuilder menu(HpsMemberProfileActivity profile) {
        MenuBuilder menu = new MenuBuilder(context);
        assertTrue(profile.onCreateOptionsMenu(menu));
        return menu;
    }

    private void assertProfileActions(MenuBuilder menu) {
        assertTrue(menu.findItem(R.id.action_registration).isVisible());
        assertTrue(menu.findItem(R.id.action_location_info).isVisible());
        assertTrue(menu.findItem(R.id.action_remove_member).isVisible());
        assertTrue(menu.findItem(R.id.action_view_households).isVisible());
    }

    private <T> MockedStatic<T> stubStatics(Class<T> type) {
        MockedStatic<T> mocked = mockStatic(type);
        staticMocks.add(mocked);
        return mocked;
    }
}
