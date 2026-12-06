package org.smartregister.chw.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Application;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.mothermentor.dao.MotherMentorAllClientsDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorAllClientsDao.Enrollment;
import org.smartregister.commonregistry.CommonPersonObjectClient;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class AllClientsRegisterClassificationTest {
    @Test
    public void mamaKinaraUsesCurrentEnrollmentAcrossRebindingAndRoleChanges() {
        CommonPersonObjectClient client = mock(CommonPersonObjectClient.class);
        when(client.getCaseId()).thenReturn("mixed-client");
        String legacyType = CoreConstants.REGISTER_TYPE.HPS;
        try (MockedStatic<MotherMentorAllClientsDao> dao = Mockito.mockStatic(MotherMentorAllClientsDao.class)) {
            dao.when(() -> MotherMentorAllClientsDao.findApplicableEnrollment("mixed-client"))
                    .thenReturn(Enrollment.MOTHER, Enrollment.MOTHER_IIT, Enrollment.PARTNER,
                            Enrollment.CHILD_EID, Enrollment.NONE);
            assertEquals(legacyType, AllClientsRegisterClassification.resolve(client, false, legacyType));
            assertEquals(CoreConstants.REGISTER_TYPE.MOTHER_MENTOR,
                    AllClientsRegisterClassification.resolve(client, true, legacyType));
            assertEquals(CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_IIT,
                    AllClientsRegisterClassification.resolve(client, true, legacyType));
            assertEquals(CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_PARTNER,
                    AllClientsRegisterClassification.resolve(client, true, legacyType));
            assertEquals(CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_CHILD_EID,
                    AllClientsRegisterClassification.resolve(client, true, legacyType));
            assertNull(AllClientsRegisterClassification.resolve(client, true, legacyType));
            assertEquals(legacyType, AllClientsRegisterClassification.resolve(client, false, legacyType));
        }
    }

    @Test
    public void mamaKinaraLooksUpEntityIdWhenRegisterRowHasNoCaseId() {
        CommonPersonObjectClient client = mock(CommonPersonObjectClient.class);
        when(client.entityId()).thenReturn("synced-child");
        try (MockedStatic<MotherMentorAllClientsDao> dao = Mockito.mockStatic(MotherMentorAllClientsDao.class)) {
            dao.when(() -> MotherMentorAllClientsDao.findApplicableEnrollment("synced-child"))
                    .thenReturn(Enrollment.CHILD_EID);
            assertEquals(CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_CHILD_EID,
                    AllClientsRegisterClassification.resolve(client, true, null));
        }
    }
}
