package org.smartregister.chw.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.smartregister.chw.activity.AllClientsMemberProfileActivity;
import org.smartregister.chw.activity.FamilyOtherMemberProfileActivity;
import org.smartregister.chw.core.utils.ChildDBConstants;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.model.FamilyDetailsModel;
import org.smartregister.commonregistry.CommonPersonObjectClient;
import org.smartregister.family.util.Constants;
import org.smartregister.family.util.DBConstants;
import org.smartregister.opd.utils.OpdDbConstants;

import java.util.HashMap;
import java.util.Map;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class GenericClientProfileNavigationTest {
    private static final String CLIENT_ID = "synthetic-client";
    private static final String FAMILY_ID = "synthetic-family";

    @Test
    public void independentClientOpensItsProfileWithoutHouseholdDetails() {
        Activity register = Robolectric.buildActivity(Activity.class).get();
        CommonPersonObjectClient client = client("ec_independent_client", "");

        AllClientsUtils.goToGenericMemberProfile(register, client, null);

        Intent profile = shadowOf(register).getNextStartedActivity();
        assertEquals(AllClientsMemberProfileActivity.class.getName(), profile.getComponent().getClassName());
        assertEquals(CLIENT_ID, profile.getStringExtra(Constants.INTENT_KEY.BASE_ENTITY_ID));
        assertNull(profile.getStringExtra(Constants.INTENT_KEY.FAMILY_HEAD));
        assertEquals(CoreConstants.REGISTER_TYPE.HPS, client.getDetails().get(OpdDbConstants.KEY.REGISTER_TYPE));
    }

    @Test
    public void householdClientRetainsItsFamilyContextAndModuleTag() {
        Activity register = Robolectric.buildActivity(Activity.class).get();
        CommonPersonObjectClient client = client("ec_family_member", FAMILY_ID);
        FamilyDetailsModel family = new FamilyDetailsModel(FAMILY_ID, "head", "caregiver", "Synthetic family");

        AllClientsUtils.goToGenericMemberProfile(register, client, family);

        Intent profile = shadowOf(register).getNextStartedActivity();
        assertEquals(FamilyOtherMemberProfileActivity.class.getName(), profile.getComponent().getClassName());
        assertEquals(CLIENT_ID, profile.getStringExtra(Constants.INTENT_KEY.BASE_ENTITY_ID));
        assertEquals(FAMILY_ID, profile.getStringExtra(Constants.INTENT_KEY.FAMILY_BASE_ENTITY_ID));
        assertEquals("head", profile.getStringExtra(Constants.INTENT_KEY.FAMILY_HEAD));
        assertEquals("caregiver", profile.getStringExtra(Constants.INTENT_KEY.PRIMARY_CAREGIVER));
        assertEquals(CoreConstants.REGISTER_TYPE.HPS, client.getDetails().get(OpdDbConstants.KEY.REGISTER_TYPE));
    }

    @Test
    public void householdClientCanUseItsRegisterRelationBeforeTheFamilyProjectionExists() {
        Activity register = Robolectric.buildActivity(Activity.class).get();

        AllClientsUtils.goToGenericMemberProfile(register, client("ec_family_member", FAMILY_ID), null);

        Intent profile = shadowOf(register).getNextStartedActivity();
        assertEquals(FamilyOtherMemberProfileActivity.class.getName(), profile.getComponent().getClassName());
        assertEquals(FAMILY_ID, profile.getStringExtra(Constants.INTENT_KEY.FAMILY_BASE_ENTITY_ID));
    }

    private CommonPersonObjectClient client(String registrationType, String familyId) {
        Map<String, String> columns = new HashMap<>();
        columns.put(DBConstants.KEY.ENTITY_TYPE, registrationType);
        columns.put(ChildDBConstants.KEY.RELATIONAL_ID, familyId);
        columns.put(OpdDbConstants.KEY.REGISTER_TYPE, CoreConstants.REGISTER_TYPE.HPS);
        CommonPersonObjectClient client = new CommonPersonObjectClient(CLIENT_ID, columns, "Synthetic client");
        client.setColumnmaps(columns);
        return client;
    }
}
