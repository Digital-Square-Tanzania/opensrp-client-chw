package org.smartregister.chw.fragment;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.robolectric.annotation.Config;
import org.smartregister.chw.BaseUnitTest;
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

import java.util.Collections;
import java.util.Date;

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
            partner.when(() -> MotherMentorPartnerFollowUpDao.getContext(eq(BASE_ENTITY_ID), isNull(), any(Date.class)))
                    .thenReturn(new MotherMentorPartnerFollowUpDao.Context(
                            "link", "mother", "episode", "yes", false, true));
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
