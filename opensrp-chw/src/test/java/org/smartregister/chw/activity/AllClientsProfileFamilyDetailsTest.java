package org.smartregister.chw.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import android.app.Application;

import androidx.appcompat.view.menu.MenuBuilder;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowToast;
import org.smartregister.Context;
import org.smartregister.chw.R;
import org.smartregister.chw.core.form_data.NativeFormsDataBinder;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.core.utils.CoreJsonFormUtils;
import org.smartregister.commonregistry.CommonPersonObject;
import org.smartregister.commonregistry.CommonPersonObjectClient;
import org.smartregister.commonregistry.CommonRepository;
import org.smartregister.family.domain.FamilyMetadata;
import org.smartregister.family.util.DBConstants;
import org.smartregister.family.util.Utils;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class AllClientsProfileFamilyDetailsTest {
    private static final String CLIENT_ID = "test-client";
    private static final String FAMILY_ID = "test-family";
    private static final String FAMILY_UPDATE = "Update Family Registration";
    private final CommonRepository families = mock(CommonRepository.class);
    private RecordingProfile profile;
    private MockedStatic<Utils> familyUtils;
    private Locale previousFormLocale;

    @Before
    public void setUp() {
        previousFormLocale = CoreConstants.JSON_FORM.locale;
        CoreConstants.JSON_FORM.locale = Locale.ENGLISH;
        CommonRepository clients = mock(CommonRepository.class);
        when(clients.findByBaseEntityId(CLIENT_ID)).thenReturn(person(CLIENT_ID, "client-opensrp-id"));
        Context register = mock(Context.class);
        when(register.commonrepository("ec_family")).thenReturn(families);
        when(register.commonrepository("ec_family_member")).thenReturn(clients);

        FamilyMetadata metadata = new FamilyMetadata(null, null, null, "unique_id", false);
        metadata.updateFamilyRegister("", "ec_family", "", FAMILY_UPDATE, "", "", "");
        metadata.updateFamilyMemberRegister("", "ec_family_member", "", "Update Family Member Registration", "", "");
        familyUtils = mockStatic(Utils.class);
        familyUtils.when(Utils::metadata).thenReturn(metadata);
        familyUtils.when(Utils::context).thenReturn(register);

        profile = Robolectric.buildActivity(RecordingProfile.class).get();
        profile.setClientAndFamily();
    }

    @After
    public void tearDown() {
        CoreConstants.JSON_FORM.locale = previousFormLocale;
        if (familyUtils != null) {
            familyUtils.close();
        }
    }

    @Test
    public void registrationEditKeepsProfileOpenWhenFamilyRowIsMissing() {
        select(R.id.action_registration);

        assertFamilyUnavailable();
    }

    @Test
    public void locationEditKeepsProfileOpenWhenFamilyRowIsMissing() {
        select(R.id.action_location_info);

        assertFamilyUnavailable();
    }

    @Test
    public void registrationEditOpensExistingFormWhenFamilyRowExists() {
        when(families.findByBaseEntityId(FAMILY_ID)).thenReturn(person(FAMILY_ID, "family-opensrp-id"));
        JSONObject form = new JSONObject();
        try (MockedConstruction<NativeFormsDataBinder> binder = mockConstruction(NativeFormsDataBinder.class,
                (instance, context) -> when(instance.getPrePopulatedForm(CoreConstants.JSON_FORM.getAllClientUpdateRegistrationInfoForm()))
                        .thenReturn(form))) {
            select(R.id.action_registration);

            assertSame(form, profile.launchedForm);
        }
    }

    @Test
    public void locationEditPrefillsTheVerifiedFamilyEntity() {
        when(families.findByBaseEntityId(FAMILY_ID)).thenReturn(person(FAMILY_ID, "family-opensrp-id"));
        JSONObject form = new JSONObject();
        String formName = CoreConstants.JSON_FORM.getFamilyDetailsRegister();
        try (MockedStatic<CoreJsonFormUtils> forms = mockStatic(CoreJsonFormUtils.class)) {
            forms.when(() -> CoreJsonFormUtils.getAutoPopulatedJsonEditFormString(
                    eq(formName), eq(profile),
                    any(CommonPersonObjectClient.class), eq(FAMILY_UPDATE)))
                    .thenAnswer(invocation -> {
                        CommonPersonObjectClient family = invocation.getArgument(2);
                        assertEquals(FAMILY_ID, family.getCaseId());
                        assertEquals("family-opensrp-id", family.getColumnmaps().get(DBConstants.KEY.UNIQUE_ID));
                        return form;
                    });
            select(R.id.action_location_info);

            assertSame(form, profile.launchedForm);
        }
    }

    private void select(int itemId) {
        MenuBuilder menu = new MenuBuilder(profile);
        assertTrue(profile.onOptionsItemSelected(menu.add(0, itemId, 0, "Action")));
    }

    private void assertFamilyUnavailable() {
        assertNull(profile.launchedForm);
        assertEquals(profile.getString(R.string.family_details_not_available), ShadowToast.getTextOfLatestToast());
    }

    private static CommonPersonObject person(String entityId, String identifier) {
        Map<String, String> columns = Collections.singletonMap(DBConstants.KEY.UNIQUE_ID, identifier);
        CommonPersonObject person = new CommonPersonObject(entityId, null, columns, "");
        person.setColumnmaps(columns);
        return person;
    }

    public static class RecordingProfile extends AllClientsMemberProfileActivity {
        JSONObject launchedForm;

        void setClientAndFamily() {
            commonPersonObject = new CommonPersonObjectClient(CLIENT_ID, Collections.emptyMap(), "");
            familyBaseEntityId = FAMILY_ID;
            isIndependent = true;
        }

        @Override
        public void startFormActivity(JSONObject form) {
            launchedForm = form;
        }
    }
}
