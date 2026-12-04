package org.smartregister.chw.provider;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Application;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.R;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.mothermentor.dao.MotherMentorAllClientsDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorAllClientsDao.Enrollment;
import org.smartregister.chw.util.AllClientsUtils;
import org.smartregister.commonregistry.CommonPersonObjectClient;
import org.smartregister.opd.configuration.OpdRegisterProviderMetadata;
import org.smartregister.opd.holders.OpdRegisterViewHolder;
import org.smartregister.opd.utils.OpdDbConstants;

import java.util.Collections;
import java.util.function.BooleanSupplier;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class MotherMentorAllClientsTagTest {
    private OpdRegisterProvider provider;

    @Before
    public void setUp() {
        provider = mock(OpdRegisterProvider.class, CALLS_REAL_METHODS);
        ReflectionHelpers.setField(provider, "context", RuntimeEnvironment.getApplication());
    }

    @Test
    @Config(qualifiers = "en")
    public void englishMotherMentorTagsRetainTheirExistingNames() {
        assertEquals("Mother Mentor", translated(CoreConstants.REGISTER_TYPE.MOTHER_MENTOR));
        assertEquals(
                "Mother Mentor Partner",
                translated(CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_PARTNER));
        assertEquals(
                "Mother Mentor Child IED",
                translated(CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_CHILD_EID));
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliMotherMentorTagsUseTheirLocalizedNames() {
        assertEquals("Mama Kinara", translated(CoreConstants.REGISTER_TYPE.MOTHER_MENTOR));
        assertEquals(
                "Mama Kinara: Mwenzi",
                translated(CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_PARTNER));
        assertEquals(
                "Mtoto wa ufuatiliaji wa ukusanyaji wa DBS",
                translated(CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_CHILD_EID));
    }

    @Test
    @Config(qualifiers = "sw")
    public void primaryTagTranslationAcceptsDifferentStoredCapitalization() {
        assertEquals("Mama Kinara", translated("MOTHER MENTOR"));
    }

    @Test
    public void unrelatedUnknownTagsKeepTheirStoredNames() {
        assertEquals("Other register", translated("Other register"));
    }

    @Test
    @Config(qualifiers = "sw")
    public void recycledRowUsesCurrentEnrollmentAndKeepsPickerAndOtherRoleTags() {
        OpdRegisterProviderMetadata metadata = mock(OpdRegisterProviderMetadata.class);
        ReflectionHelpers.setField(org.smartregister.opd.provider.OpdRegisterProvider.class, provider,
                "context", RuntimeEnvironment.getApplication());
        ReflectionHelpers.setField(org.smartregister.opd.provider.OpdRegisterProvider.class, provider,
                "opdRegisterProviderMetadata", metadata);
        ReflectionHelpers.setField(provider, "opdRegisterProviderMetadata", metadata);
        BooleanSupplier isProfileRegister = mock(BooleanSupplier.class);
        when(isProfileRegister.getAsBoolean()).thenReturn(true, true, false, true);
        ReflectionHelpers.setField(provider, "isProfileRegister", isProfileRegister);
        CommonPersonObjectClient client = mock(CommonPersonObjectClient.class);
        when(client.getCaseId()).thenReturn("synthetic-client");
        when(client.getColumnmaps()).thenReturn(Collections.singletonMap(
                OpdDbConstants.KEY.REGISTER_TYPE, CoreConstants.REGISTER_TYPE.HPS));
        when(metadata.getClientFirstName(client.getColumnmaps())).thenReturn("Test");
        when(metadata.getClientMiddleName(client.getColumnmaps())).thenReturn("");
        when(metadata.getClientLastName(client.getColumnmaps())).thenReturn("Client");
        when(metadata.getDob(client.getColumnmaps())).thenReturn("2000-01-01");
        OpdRegisterViewHolder holder = mock(OpdRegisterViewHolder.class);
        holder.childColumn = mock(View.class);
        holder.dueButton = mock(Button.class);
        holder.tvRegisterType = new TextView(RuntimeEnvironment.getApplication());
        holder.firstDotDivider = new TextView(RuntimeEnvironment.getApplication());
        doCallRealMethod().when(holder).showRegisterType();
        doCallRealMethod().when(holder).hideRegisterType();
        try (MockedStatic<AllClientsUtils> role = Mockito.mockStatic(AllClientsUtils.class);
                MockedStatic<MotherMentorAllClientsDao> dao = Mockito.mockStatic(MotherMentorAllClientsDao.class)) {
            role.when(AllClientsUtils::isMamaKinaraUser).thenReturn(true, true, false);
            dao.when(() -> MotherMentorAllClientsDao.findApplicableEnrollment("synthetic-client"))
                    .thenReturn(Enrollment.PARTNER, Enrollment.NONE);

            provider.populatePatientColumn(client, holder);
            assertEquals(View.VISIBLE, holder.tvRegisterType.getVisibility());
            assertEquals("Mama Kinara: Mwenzi", holder.tvRegisterType.getText().toString());

            provider.populatePatientColumn(client, holder);
            assertEquals(View.GONE, holder.tvRegisterType.getVisibility());
            assertEquals(View.GONE, holder.firstDotDivider.getVisibility());

            provider.populatePatientColumn(client, holder);
            assertEquals(View.VISIBLE, holder.tvRegisterType.getVisibility());
            assertEquals("ICCHW", holder.tvRegisterType.getText().toString());

            provider.populatePatientColumn(client, holder);
            assertEquals(View.VISIBLE, holder.tvRegisterType.getVisibility());
            assertEquals("ICCHW", holder.tvRegisterType.getText().toString());
        }
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliPartnerTitleAndHistoryUseMwenzi() {
        Application application = RuntimeEnvironment.getApplication();
        assertEquals("MWENZI", application.getString(R.string.mothermentor_partner));
        assertEquals(
                "Tarehe mwenzi aliyotakiwa kituoni",
                application.getString(
                        R.string.mothermentor_history_partner_expected_facility_visit_date));
        assertEquals(
                "Rudi kwa Wateja wote wa Ufuatiliaji wa Mwenzi",
                application.getString(R.string.return_to_all_partner_followup_clients));
    }

    private String translated(String registerType) {
        return ReflectionHelpers.callInstanceMethod(
                provider,
                "getTranslatedRegisterType",
                ReflectionHelpers.ClassParameter.from(String.class, registerType));
    }
}
