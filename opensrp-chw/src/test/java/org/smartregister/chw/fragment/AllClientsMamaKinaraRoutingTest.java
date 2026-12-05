package org.smartregister.chw.fragment;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;
import static org.robolectric.Shadows.shadowOf;

import android.content.Intent;

import androidx.fragment.app.FragmentActivity;

import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.robolectric.Robolectric;
import org.robolectric.annotation.Config;
import org.smartregister.chw.BaseUnitTest;
import org.smartregister.chw.activity.AllClientsMemberProfileActivity;
import org.smartregister.chw.activity.FamilyOtherMemberProfileActivity;
import org.smartregister.chw.activity.MotherMentorProfileActivity;
import org.smartregister.chw.ayp.dao.AypDao;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.dao.FamilyDao;
import org.smartregister.chw.model.FamilyDetailsModel;
import org.smartregister.chw.mothermentor.dao.MotherMentorAllClientsDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorAllClientsDao.Enrollment;
import org.smartregister.chw.mothermentor.dao.MotherMentorPartnerFollowUpDao;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.util.AllClientsUtils;
import org.smartregister.commonregistry.CommonPersonObjectClient;
import org.smartregister.family.util.Constants;
import org.smartregister.family.util.DBConstants;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Config(sdk = 28)
public class AllClientsMamaKinaraRoutingTest extends BaseUnitTest {
    private static final String BASE_ENTITY_ID = "synced-client";

    @Test
    public void otherModuleEnrollmentRoutesToGenericHelperWithCurrentFamilyContext() {
        CommonPersonObjectClient client = hpsRow();
        FamilyDetailsModel household = new FamilyDetailsModel("family", "head", "caregiver", "Family");
        try (MockedStatic<AllClientsUtils> navigation = Mockito.mockStatic(AllClientsUtils.class);
                MockedStatic<FamilyDao> family = Mockito.mockStatic(FamilyDao.class);
                MockedStatic<MotherMentorAllClientsDao> dao = Mockito.mockStatic(MotherMentorAllClientsDao.class);
                MockedStatic<AypDao> ayp = Mockito.mockStatic(AypDao.class)) {
            navigation.when(AllClientsUtils::isMamaKinaraUser).thenReturn(true, true, false);
            dao.when(() -> MotherMentorAllClientsDao.findApplicableEnrollment(BASE_ENTITY_ID))
                    .thenReturn(Enrollment.NONE);
            family.when(() -> FamilyDao.getFamilyDetail(BASE_ENTITY_ID)).thenReturn(null, household, household);
            AllClientsRegisterFragment fragment = new AllClientsRegisterFragment();

            fragment.goToClientDetailActivity(client);
            navigation.verify(() -> AllClientsUtils.goToHpsProfile(null, client), never());
            navigation.verify(() -> AllClientsUtils.goToGenericMemberProfile(null, client, null));

            fragment.goToClientDetailActivity(client);
            navigation.verify(() -> AllClientsUtils.goToGenericMemberProfile(null, client, household));
            assertEquals(CoreConstants.REGISTER_TYPE.HPS, client.getDetails().get(AllClientsRegisterFragment.REGISTER_TYPE));
            ayp.verifyNoInteractions();

            fragment.goToClientDetailActivity(client);
            navigation.verify(() -> AllClientsUtils.goToHpsProfile(null, client));
        }
    }

    @Test
    public void mixedEnrollmentRoutesToAllFourApplicableMotherMentorProfiles() {
        CommonPersonObjectClient client = hpsRow();
        when(client.getCaseId()).thenReturn("");
        try (MockedStatic<AllClientsUtils> roles = Mockito.mockStatic(AllClientsUtils.class);
                MockedStatic<FamilyDao> family = Mockito.mockStatic(FamilyDao.class);
                MockedStatic<MotherMentorAllClientsDao> dao = Mockito.mockStatic(MotherMentorAllClientsDao.class);
                MockedStatic<MotherMentorPartnerFollowUpDao> partner = Mockito.mockStatic(MotherMentorPartnerFollowUpDao.class);
                MockedStatic<MotherMentorProfileActivity> profiles = Mockito.mockStatic(MotherMentorProfileActivity.class)) {
            roles.when(AllClientsUtils::isMamaKinaraUser).thenReturn(true);
            dao.when(() -> MotherMentorAllClientsDao.findApplicableEnrollment(BASE_ENTITY_ID))
                    .thenReturn(Enrollment.MOTHER, Enrollment.MOTHER_IIT, Enrollment.PARTNER, Enrollment.CHILD_EID);
            AllClientsRegisterFragment fragment = new AllClientsRegisterFragment();

            fragment.goToClientDetailActivity(client);
            profiles.verify(() -> MotherMentorProfileActivity.startMe(null, BASE_ENTITY_ID));
            fragment.goToClientDetailActivity(client);
            profiles.verify(() -> MotherMentorProfileActivity.startFollowUpProfile(
                    null, BASE_ENTITY_ID, MotherMentorFollowUpType.MOTHER_IIT));
            fragment.goToClientDetailActivity(client);
            profiles.verify(() -> MotherMentorProfileActivity.startFollowUpProfile(
                    null, BASE_ENTITY_ID, MotherMentorFollowUpType.PARTNER));
            fragment.goToClientDetailActivity(client);
            profiles.verify(() -> MotherMentorProfileActivity.startFollowUpProfile(
                    null, BASE_ENTITY_ID, MotherMentorFollowUpType.CHILD_EID));
            partner.verifyNoInteractions();
            assertEquals(CoreConstants.REGISTER_TYPE.HPS,
                    client.getDetails().get(AllClientsRegisterFragment.REGISTER_TYPE));
        }
    }

    @Test
    public void closedPartnerUsesTheGenericProfileForItsRegistrationIdentity() {
        FragmentActivity activity = Robolectric.buildActivity(FragmentActivity.class).get();
        AllClientsRegisterFragment fragment = spy(new AllClientsRegisterFragment());
        doReturn(activity).when(fragment).getActivity();
        Map<String, String> columns = new HashMap<>();
        columns.put(AllClientsRegisterFragment.REGISTER_TYPE, CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_PARTNER);
        CommonPersonObjectClient client = new CommonPersonObjectClient(BASE_ENTITY_ID, columns, "Synthetic partner");
        client.setColumnmaps(columns);
        try (MockedStatic<AllClientsUtils> role = Mockito.mockStatic(AllClientsUtils.class,
                    invocation -> "isMamaKinaraUser".equals(invocation.getMethod().getName())
                            ? true : invocation.callRealMethod());
                MockedStatic<FamilyDao> families = Mockito.mockStatic(FamilyDao.class);
                MockedStatic<MotherMentorAllClientsDao> dao = Mockito.mockStatic(MotherMentorAllClientsDao.class)) {
            dao.when(() -> MotherMentorAllClientsDao.findApplicableEnrollment(BASE_ENTITY_ID))
                    .thenReturn(Enrollment.NONE);
            columns.put(DBConstants.KEY.ENTITY_TYPE, "ec_independent_client");
            fragment.goToClientDetailActivity(client);
            Intent independent = shadowOf(activity).getNextStartedActivity();
            assertEquals(AllClientsMemberProfileActivity.class.getName(), independent.getComponent().getClassName());
            assertEquals(BASE_ENTITY_ID, independent.getStringExtra(Constants.INTENT_KEY.BASE_ENTITY_ID));

            columns.put(DBConstants.KEY.ENTITY_TYPE, "ec_family_member");
            families.when(() -> FamilyDao.getFamilyDetail(BASE_ENTITY_ID))
                    .thenReturn(new FamilyDetailsModel("family", "head", "caregiver", "Synthetic family"));
            fragment.goToClientDetailActivity(client);
            Intent household = shadowOf(activity).getNextStartedActivity();
            assertEquals(FamilyOtherMemberProfileActivity.class.getName(), household.getComponent().getClassName());
            assertEquals("family", household.getStringExtra(Constants.INTENT_KEY.FAMILY_BASE_ENTITY_ID));
            assertEquals(CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_PARTNER,
                    client.getDetails().get(AllClientsRegisterFragment.REGISTER_TYPE));
        }
    }

    private CommonPersonObjectClient hpsRow() {
        CommonPersonObjectClient client = mock(CommonPersonObjectClient.class);
        when(client.getCaseId()).thenReturn(BASE_ENTITY_ID);
        when(client.entityId()).thenReturn(BASE_ENTITY_ID);
        when(client.getDetails()).thenReturn(Collections.singletonMap(
                AllClientsRegisterFragment.REGISTER_TYPE, CoreConstants.REGISTER_TYPE.HPS));
        return client;
    }
}
