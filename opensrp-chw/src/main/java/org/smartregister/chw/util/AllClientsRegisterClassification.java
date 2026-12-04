package org.smartregister.chw.util;

import android.text.TextUtils;

import androidx.annotation.Nullable;

import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.mothermentor.dao.MotherMentorAllClientsDao;
import org.smartregister.commonregistry.CommonPersonObjectClient;

/** The type used for both the All Clients tag and the destination profile. */
public final class AllClientsRegisterClassification {
    private AllClientsRegisterClassification() {}

    @Nullable
    public static String resolve(CommonPersonObjectClient client, boolean isMamaKinara,
                                 @Nullable String legacyRegisterType) {
        if (!isMamaKinara) return legacyRegisterType;

        String baseEntityId = client.getCaseId();
        if (TextUtils.isEmpty(baseEntityId)) {
            baseEntityId = client.entityId();
        }
        switch (MotherMentorAllClientsDao.findApplicableEnrollment(baseEntityId)) {
            case MOTHER:
                return CoreConstants.REGISTER_TYPE.MOTHER_MENTOR;
            case MOTHER_IIT:
                return CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_IIT;
            case PARTNER:
                return CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_PARTNER;
            case CHILD_EID:
                return CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_CHILD_EID;
            default:
                return null;
        }
    }
}
