package org.smartregister.chw.util;

import static org.smartregister.AllConstants.TEAM_ROLE_IDENTIFIER;
import static org.smartregister.chw.core.utils.CoreConstants.INTENT_KEY.CLIENT;
import static org.smartregister.chw.core.utils.Utils.getDuration;
import static org.smartregister.chw.core.utils.Utils.passToolbarTitle;
import static org.smartregister.chw.util.Constants.ENTITY_TYPE_EC_INDEPENDENT_CLIENT;
import static org.smartregister.opd.utils.OpdDbConstants.KEY.REGISTER_TYPE;
import static org.smartregister.util.Utils.showShortToast;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.appcompat.app.AlertDialog;

import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.smartregister.chw.R;
import org.smartregister.chw.activity.AboveFiveChildProfileActivity;
import org.smartregister.chw.activity.AgywProfileActivity;
import org.smartregister.chw.activity.AllClientsMemberProfileActivity;
import org.smartregister.chw.activity.AncMemberProfileActivity;
import org.smartregister.chw.activity.AsrhMemberProfileActivity;
import org.smartregister.chw.activity.AypOutSchoolMemberProfileActivity;
import org.smartregister.chw.activity.CecapMemberProfileActivity;
import org.smartregister.chw.activity.ChildProfileActivity;
import org.smartregister.chw.activity.FamilyOtherMemberProfileActivity;
import org.smartregister.chw.activity.FPMemberProfileActivity;
import org.smartregister.chw.activity.FamilyOtherMemberProfileActivityFlv;
import org.smartregister.chw.activity.HarmReductionProfileActivity;
import org.smartregister.chw.activity.HarmReductionSoberHouseProfileActivity;
import org.smartregister.chw.activity.HivProfileActivity;
import org.smartregister.chw.activity.HpsMemberProfileActivity;
import org.smartregister.chw.activity.IccmProfileActivity;
import org.smartregister.chw.activity.KvpPrEPProfileActivity;
import org.smartregister.chw.activity.MalariaProfileActivity;
import org.smartregister.chw.activity.MotherMentorChildEidRegisterActivity;
import org.smartregister.chw.activity.MotherMentorProfileActivity;
import org.smartregister.chw.activity.MotherMentorRegisterActivity;
import org.smartregister.chw.activity.PncMemberProfileActivity;
import org.smartregister.chw.activity.SbcMemberProfileActivity;
import org.smartregister.chw.activity.TbLeprosyProfileActivity;
import org.smartregister.chw.activity.TbProfileActivity;
import org.smartregister.chw.agyw.dao.AGYWDao;
import org.smartregister.chw.anc.domain.MemberObject;
import org.smartregister.chw.application.ChwApplication;
import org.smartregister.chw.asrh.dao.AsrhDao;
import org.smartregister.chw.ayp.dao.AypDao;
import org.smartregister.chw.cecap.dao.CecapDao;
import org.smartregister.chw.core.application.CoreChwApplication;
import org.smartregister.chw.core.dao.AncDao;
import org.smartregister.chw.core.utils.ChildDBConstants;
import org.smartregister.chw.core.utils.CoreChildUtils;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.dao.FamilyDao;
import org.smartregister.chw.harmreduction.dao.HarmReductionDao;
import org.smartregister.chw.hiv.dao.HivDao;
import org.smartregister.chw.hivst.dao.HivstDao;
import org.smartregister.chw.hps.dao.HpsDao;
import org.smartregister.chw.kvp.dao.KvpDao;
import org.smartregister.chw.malaria.dao.IccmDao;
import org.smartregister.chw.model.FamilyDetailsModel;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.sbc.dao.SbcDao;
import org.smartregister.chw.tb.dao.TbDao;
import org.smartregister.chw.tbleprosy.dao.TbLeprosyDao;
import org.smartregister.clientandeventmodel.Client;
import org.smartregister.commonregistry.CommonPersonObject;
import org.smartregister.commonregistry.CommonPersonObjectClient;
import org.smartregister.commonregistry.CommonRepository;
import org.smartregister.family.domain.FamilyEventClient;
import org.smartregister.family.util.Constants;
import org.smartregister.family.util.DBConstants;
import org.smartregister.family.util.JsonFormUtils;
import org.smartregister.family.util.Utils;
import org.smartregister.opd.pojo.OpdEventClient;
import org.smartregister.opd.utils.OpdDbConstants;
import org.smartregister.repository.AllSharedPreferences;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class AllClientsUtils {
    private static final String MAMA_KINARA_ROLE = "PE_MAMA_KINARA";

    public static void goToChildProfile(Activity activity, CommonPersonObjectClient patient, Bundle bundle) {
        String dobString = getDuration(Utils.getValue(patient.getColumnmaps(), DBConstants.KEY.DOB, false));
        Integer yearOfBirth = CoreChildUtils.dobStringToYear(dobString);
        Intent intent;
        if (yearOfBirth != null && yearOfBirth >= 5) {
            intent = new Intent(activity, AboveFiveChildProfileActivity.class);
        } else {
            intent = new Intent(activity, ChildProfileActivity.class);
        }
        if (bundle != null) {
            intent.putExtras(bundle);
        }
        passToolbarTitle(activity, intent);
        intent.putExtra(Constants.INTENT_KEY.BASE_ENTITY_ID, patient.getCaseId());
        intent.putExtra(org.smartregister.chw.anc.util.Constants.ANC_MEMBER_OBJECTS.MEMBER_PROFILE_OBJECT, new MemberObject(patient));
        activity.startActivity(intent);
    }

    public static void gotToPncProfile(Activity activity, CommonPersonObjectClient patient, Bundle bundle) {
        patient.getColumnmaps().putAll(CoreChwApplication.pncRegisterRepository().getPncCommonPersonObject(patient.entityId()).getColumnmaps());
        activity.startActivity(initProfileActivityIntent(activity, patient, bundle, PncMemberProfileActivity.class));
    }

    public static void goToAncProfile(Activity activity, CommonPersonObjectClient patient) {
        AncMemberProfileActivity.startMe(activity, patient.getCaseId());
    }

    public static void gotToMalariaProfile(Activity activity, CommonPersonObjectClient patient) {
        MalariaProfileActivity.startMalariaActivity(activity, patient.getCaseId());
    }

    public static void gotToIccmProfile(Activity activity, CommonPersonObjectClient patient) {
        IccmProfileActivity.startMalariaActivity(activity, patient.getColumnmaps().get("base_entity_id"));
    }

    public static void goToFamilyPlanningProfile(Activity activity, CommonPersonObjectClient patient) {
        FPMemberProfileActivity.startFpMemberProfileActivity(activity, patient.getCaseId());
    }

    public static void goToHivProfile(Activity activity, CommonPersonObjectClient patient) {
        HivProfileActivity.startHivProfileActivity(activity, HivDao.getMember(patient.getCaseId()));
    }

    public static void goToTbProfile(Activity activity, CommonPersonObjectClient patient) {
        TbProfileActivity.startTbProfileActivity(activity, TbDao.getMember(patient.getCaseId()));
    }

    public static void goToAgywProfile(Activity activity, CommonPersonObjectClient client) {
        AgywProfileActivity.startProfile(activity, client.getCaseId());
    }

    public static void goToKvpPrepProfile(Activity activity, CommonPersonObjectClient client) {
        KvpPrEPProfileActivity.startProfileActivity(activity, client.getCaseId());
    }

    public static void goToAypProfile(Activity activity, CommonPersonObjectClient client) {
        AypOutSchoolMemberProfileActivity.startProfileActivity(activity, client.getCaseId());
    }

    public static void goToMotherMentorProfile(Activity activity, CommonPersonObjectClient client) {
        MotherMentorProfileActivity.startMe(activity, client.getCaseId());
    }

    public static void goToMotherMentorFollowUpProfile(Activity activity, CommonPersonObjectClient client,
                                                     MotherMentorFollowUpType followUpType) {
        MotherMentorProfileActivity.startFollowUpProfile(activity, client.getCaseId(), followUpType);
    }

    public static void goToTbLeprosyProfile(Activity activity, CommonPersonObjectClient client) {
        TbLeprosyProfileActivity.startProfileActivity(activity, client.getCaseId());
    }

    public static void goToHarmReductionProfile(Activity activity, CommonPersonObjectClient client) {
        HarmReductionProfileActivity.startProfileActivity(activity, client.getCaseId());
    }

    public static void goToHarmReductionSoberHouseProfile(Activity activity, CommonPersonObjectClient client) {
        HarmReductionSoberHouseProfileActivity.startProfileActivity(activity, client.getCaseId());
    }

    public static void goToSbcProfile(Activity activity, CommonPersonObjectClient client) {
        SbcMemberProfileActivity.startMe(activity, client.getCaseId());
    }

    public static void goToCecapProfile(Activity activity, CommonPersonObjectClient client) {
        CecapMemberProfileActivity.startMe(activity, client.getCaseId());
    }

    public static void goToAsrhProfile(Activity activity, CommonPersonObjectClient client) {
        AsrhMemberProfileActivity.startMe(activity, client.getCaseId());
    }

    public static void goToHpsProfile(Activity activity, CommonPersonObjectClient client) {
        HpsMemberProfileActivity.startMe(activity, client.getCaseId());
    }

    private static Intent initProfileActivityIntent(Activity activity, CommonPersonObjectClient patient, Bundle bundle, Class clazz) {
        Intent intent = new Intent(activity, clazz);
        if (bundle != null) {
            intent.putExtras(bundle);
        }
        intent.putExtra(org.smartregister.chw.anc.util.Constants.ANC_MEMBER_OBJECTS.BASE_ENTITY_ID, patient.entityId());
        intent.putExtra(CLIENT, patient);
        passToolbarTitle(activity, intent);
        return intent;
    }

    public static String getClientGender(String baseEntityId) {
        CommonRepository commonRepository = Utils.context().commonrepository(Utils.metadata().familyMemberRegister.tableName);

        final CommonPersonObject commonPersonObject = commonRepository.findByBaseEntityId(baseEntityId);
        final CommonPersonObjectClient client = new CommonPersonObjectClient(commonPersonObject.getCaseId(), commonPersonObject.getDetails(), "");
        client.setColumnmaps(commonPersonObject.getColumnmaps());
        return Utils.getValue(commonPersonObject.getColumnmaps(), DBConstants.KEY.GENDER, false);
    }

    public static void goToOtherMemberProfile(Activity activity, CommonPersonObjectClient patient,
                                              Bundle bundle, String familyHead, String primaryCaregiver) {

        if (StringUtils.isBlank(familyHead) && StringUtils.isBlank(primaryCaregiver)) {
            showShortToast(activity, activity.getString(R.string.error_opening_profile));
        } else {
            String registerType = patient.getDetails().get(REGISTER_TYPE);
            launchGenericProfile(activity, patient, bundle, familyHead, primaryCaregiver,
                    CoreConstants.REGISTER_TYPE.INDEPENDENT.equals(registerType));
        }
    }

    public static void goToGenericMemberProfile(Activity activity, CommonPersonObjectClient patient,
                                                FamilyDetailsModel family) {
        String entityType = Utils.getValue(patient.getColumnmaps(), DBConstants.KEY.ENTITY_TYPE, false);
        String familyId = family == null ? null : family.getBaseEntityId();
        if (StringUtils.isBlank(familyId)) {
            familyId = Utils.getValue(patient.getColumnmaps(), ChildDBConstants.KEY.RELATIONAL_ID, false);
        }
        boolean independent = ENTITY_TYPE_EC_INDEPENDENT_CLIENT.equalsIgnoreCase(entityType)
                || (StringUtils.isBlank(entityType) && StringUtils.isBlank(familyId));
        Bundle bundle = new Bundle();
        bundle.putString(Constants.INTENT_KEY.FAMILY_BASE_ENTITY_ID, familyId);
        if (family != null) {
            bundle.putString(Constants.INTENT_KEY.FAMILY_NAME, family.getFamilyName());
        }
        launchGenericProfile(activity, patient, bundle,
                family == null ? null : family.getFamilyHead(),
                family == null ? null : family.getPrimaryCareGiver(), independent);
    }

    private static void launchGenericProfile(Activity activity, CommonPersonObjectClient patient,
            Bundle bundle, String familyHead, String primaryCaregiver, boolean independent) {
        Intent intent = new Intent(activity, independent
                ? AllClientsMemberProfileActivity.class : FamilyOtherMemberProfileActivity.class);
        intent.putExtras(bundle != null ? bundle : new Bundle());
        intent.putExtra(Constants.INTENT_KEY.BASE_ENTITY_ID, patient.getCaseId());
        intent.putExtra(CoreConstants.INTENT_KEY.CHILD_COMMON_PERSON, patient);
        intent.putExtra(Constants.INTENT_KEY.FAMILY_HEAD, familyHead);
        intent.putExtra(Constants.INTENT_KEY.PRIMARY_CAREGIVER, primaryCaregiver);
        intent.putExtra(Constants.INTENT_KEY.VILLAGE_TOWN, patient.getDetails().get(OpdDbConstants.KEY.HOME_ADDRESS));
        passToolbarTitle(activity, intent);
        activity.startActivity(intent);
    }

    @NotNull
    public static List<OpdEventClient> getOpdEventClients(String jsonString) {
        List<OpdEventClient> allClientMemberEvents = new ArrayList<>();

        FamilyEventClient locationDetailsEvent = JsonFormUtils.processFamilyUpdateForm(
                Utils.context().allSharedPreferences(), jsonString);
        if (locationDetailsEvent == null) {
            return allClientMemberEvents;
        }

        FamilyEventClient clientDetailsEvent = JsonFormUtils.processFamilyHeadRegistrationForm(
                Utils.context().allSharedPreferences(), jsonString, locationDetailsEvent.getClient().getBaseEntityId());
        if (clientDetailsEvent == null) {
            return allClientMemberEvents;
        }

        if (clientDetailsEvent.getClient() != null && locationDetailsEvent.getClient() != null) {
            String headUniqueId = clientDetailsEvent.getClient().getIdentifier(Utils.metadata().uniqueIdentifierKey);
            if (StringUtils.isNotBlank(headUniqueId)) {
                String familyUniqueId = headUniqueId + Constants.IDENTIFIER.FAMILY_SUFFIX;
                locationDetailsEvent.getClient().addIdentifier(Utils.metadata().uniqueIdentifierKey, familyUniqueId);
            }
        }

        // Update the family head and primary caregiver
        Client familyClient = locationDetailsEvent.getClient();
        familyClient.addRelationship(Utils.metadata().familyRegister.familyHeadRelationKey, clientDetailsEvent.getClient().getBaseEntityId());
        familyClient.addRelationship(Utils.metadata().familyRegister.familyCareGiverRelationKey, clientDetailsEvent.getClient().getBaseEntityId());

        //Use different entity type for independent members
        locationDetailsEvent.getEvent().setEntityType(CoreConstants.TABLE_NAME.INDEPENDENT_CLIENT);
        clientDetailsEvent.getEvent().setEntityType(CoreConstants.TABLE_NAME.INDEPENDENT_CLIENT);

        allClientMemberEvents.add(new OpdEventClient(locationDetailsEvent.getClient(), locationDetailsEvent.getEvent()));
        allClientMemberEvents.add(new OpdEventClient(clientDetailsEvent.getClient(), clientDetailsEvent.getEvent()));
        return allClientMemberEvents;
    }

    public static void updateOptionsMenu(Menu menu, CommonPersonObjectClient commonPersonObject) {
        String baseEntityId = commonPersonObject.entityId();
        FamilyOtherMemberProfileActivity.Flavor flavor = new FamilyOtherMemberProfileActivityFlv();
        String gender = org.smartregister.chw.util.Utils.getValue(commonPersonObject.getColumnmaps(), DBConstants.KEY.GENDER, false);
        String entityType = org.smartregister.chw.util.Utils.getValue(commonPersonObject.getColumnmaps(), DBConstants.KEY.ENTITY_TYPE, false);

        // Cache menu items to avoid multiple lookups
        MenuItem locationInfo = menu.findItem(R.id.action_location_info);
        MenuItem tbRegistration = menu.findItem(R.id.action_tb_registration);
        MenuItem sickChildFollowUp = menu.findItem(R.id.action_sick_child_follow_up);
        MenuItem malariaDiagnosis = menu.findItem(R.id.action_malaria_diagnosis);
        MenuItem removeMember = menu.findItem(R.id.action_remove_member);

        // Set visibility for the common items
        if (locationInfo != null && entityType.equalsIgnoreCase(ENTITY_TYPE_EC_INDEPENDENT_CLIENT)) locationInfo.setVisible(true);
        if (tbRegistration != null) tbRegistration.setVisible(false);
        if (sickChildFollowUp != null) sickChildFollowUp.setVisible(false);
        if (malariaDiagnosis != null) malariaDiagnosis.setVisible(false);
        if (removeMember != null) removeMember.setVisible(true);

        // Get shared preferences once
        String teamRoleIdentifier = getTeamRoleIdentifier();

        // Helper methods for commonly repeated logic
        int age = getPersonAge(commonPersonObject);
        boolean isFemaleOfReproductiveAge = age >= 0 && gender.equalsIgnoreCase("Female") && flavor.isOfReproductiveAge(commonPersonObject, "Female");

        // Handle team role logic
        if (!teamRoleIdentifier.isEmpty()) {
            switch (teamRoleIdentifier) {
                case MAMA_KINARA_ROLE:
                    restrictProfileMenuForMamaKinara(menu);
                    break;
                case "cbhs_provider":
                    flavor.updateHivMenuItems(baseEntityId, menu);
                    break;
                case "iccm_provider":
                    updateIccmMenu(menu, baseEntityId, flavor);
                    break;
                case "AYP_OUT_OF_SCHOOL":
                    // Handle AYP Out of School menu items
                    if (ChwApplication.getApplicationFlavor().hasAyp()) {
                        setMenuItemVisibility(menu, R.id.action_ayp_out_school_enrollment, !AypDao.isRegisteredForAypOutSchoolServices(baseEntityId) && age >= 10 && age < 25);
                    }
                    break;
                case "icchw": {
                    // Handle HPS menu items
                    if (ChwApplication.getApplicationFlavor().hasHps()) {
                        setMenuItemVisibility(menu, R.id.action_hps_enrollment, !HpsDao.isRegisteredForHps(baseEntityId) && age >= 10);
                    }
                    updateDefaultMenu(menu, baseEntityId, commonPersonObject, flavor, gender, age, isFemaleOfReproductiveAge);
                    break;
                }
                default:
                    updateDefaultMenu(menu, baseEntityId, commonPersonObject, flavor, gender, age, isFemaleOfReproductiveAge);
                    break;
            }
        } else {
            updateDefaultMenu(menu, baseEntityId, commonPersonObject, flavor, gender, age, isFemaleOfReproductiveAge);
        }

        updateMotherMentorEnrollmentItems(menu, baseEntityId, gender, age);
    }

    private static String getTeamRoleIdentifier() {
        AllSharedPreferences allSharedPreferences = org.smartregister.util.Utils.getAllSharedPreferences();
        SharedPreferences preferences = allSharedPreferences.getPreferences();
        return preferences != null ? preferences.getString(TEAM_ROLE_IDENTIFIER, "") : "";
    }

    public static boolean isMamaKinaraUser() {
        return MAMA_KINARA_ROLE.equals(getTeamRoleIdentifier());
    }

    public static boolean restrictProfileMenuForMamaKinara(Menu menu) {
        if (!isMamaKinaraUser()) return false;
        for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            switch (item.getItemId()) {
                case R.id.action_registration:
                case R.id.action_anc_member_registration:
                case R.id.action_pnc_member_registration:
                case R.id.action_location_info:
                case R.id.action_remove_member:
                case R.id.action_view_households:
                case R.id.action_mother_mentor_enrollment:
                case R.id.action_mother_mentor_enroll_iit:
                case R.id.action_mothermentor_direct_child_eid:
                    break;
                default:
                    item.setVisible(false);
            }
        }
        setMenuItemVisibility(menu, R.id.action_location_info, true);
        return true;
    }

    public static boolean updateMamaKinaraProfileMenu(
            Activity activity, Menu menu, String clientId, String familyId) {
        if (!restrictProfileMenuForMamaKinara(menu)) return false;
        if (menu.findItem(R.id.action_location_info) == null) {
            addHouseholdLocationInfo(activity, menu, clientId);
        }
        CommonPersonObjectClient client =
                org.smartregister.chw.core.utils.Utils.getCommonPersonObjectClient(clientId);
        updateMotherMentorEnrollmentActions(activity, menu, client, familyId);
        MotherMentorChildEidRegisterActivity.updateDirectEnrollmentMenu(activity, menu, clientId);
        return true;
    }

    public static void addHouseholdLocationInfo(Activity activity, Menu menu, String clientId) {
        addMenuItemIfMissing(menu, R.id.action_location_info, R.string.location_info, true)
                .setOnMenuItemClickListener(item -> {
                    FamilyDetailsModel family = StringUtils.isBlank(clientId)
                            ? null : FamilyDao.getFamilyDetail(clientId);
                    String village = family == null ? "" : family.getVillageTown();
                    new AlertDialog.Builder(activity)
                            .setTitle(R.string.location_info)
                            .setMessage(StringUtils.defaultIfBlank(village, activity.getString(R.string.not_provided)))
                            .setPositiveButton(android.R.string.ok, null)
                            .show();
                    return true;
                });
    }

    private static void updateIccmMenu(Menu menu, String baseEntityId, FamilyOtherMemberProfileActivity.Flavor flavor) {
        MenuItem iccmRegistration = menu.findItem(R.id.action_iccm_registration);
        if (!IccmDao.isRegisteredForIccm(baseEntityId) && iccmRegistration != null) {
            iccmRegistration.setVisible(true);
        }
        setMenuItemVisibility(menu, R.id.action_anc_registration, false);
        setMenuItemVisibility(menu, R.id.action_cbhs_registration, false);
        setMenuItemVisibility(menu, R.id.action_pregnancy_out_come, false);
    }

    private static void updateDefaultMenu(Menu menu, String baseEntityId, CommonPersonObjectClient commonPersonObject,
                                          FamilyOtherMemberProfileActivity.Flavor flavor, String gender, int age, boolean isFemaleOfReproductiveAge) {

        // Handle HIV Menu items
        if (!ChwApplication.getApplicationFlavor().hasHIV()) {
            setMenuItemVisibility(menu, R.id.action_cbhs_registration, false);
        } else {
            flavor.updateHivMenuItems(baseEntityId, menu);
        }

        // Handle Family Planning Menu items
        if (age >= 0 && ChwApplication.getApplicationFlavor().hasFamilyPlanning() && flavor.isOfReproductiveAge(commonPersonObject, gender)) {
            flavor.updateFpMenuItems(baseEntityId, menu);
        } else {
            setMenuItemVisibility(menu, R.id.action_fp_initiation, false);
        }

        // Handle ANC related items
        if (ChwApplication.getApplicationFlavor().hasANC()) {
            setMenuItemVisibility(menu, R.id.action_anc_registration, !AncDao.isANCMember(baseEntityId) && isFemaleOfReproductiveAge);
            setMenuItemVisibility(menu, R.id.action_pregnancy_out_come, isFemaleOfReproductiveAge);
        }

        // Handle Malaria Menu items
        if (ChwApplication.getApplicationFlavor().hasMalaria()) {
            flavor.updateMalariaMenuItems(baseEntityId, menu);
        } else {
            setMenuItemVisibility(menu, R.id.action_malaria_registration, false);
        }

        // Handle HIVST menu items
        if (ChwApplication.getApplicationFlavor().hasHIVST()) {
            setMenuItemVisibility(menu, R.id.action_hivst_registration, !HivstDao.isRegisteredForHivst(baseEntityId) && age >= 15);
        }

        // Handle AGYW menu items
        if (ChwApplication.getApplicationFlavor().hasAGYW() && gender.equalsIgnoreCase("Female") && age >= 10 && age <= 24 && !AGYWDao.isRegisteredForAgyw(baseEntityId)) {
            setMenuItemVisibility(menu, R.id.action_agyw_screening, true);
        }

        // Handle Kvp menu items
        if (ChwApplication.getApplicationFlavor().hasKvp()) {
            setMenuItemVisibility(menu, R.id.action_kvp_prep_registration, !KvpDao.isRegisteredForKvpPrEP(baseEntityId) && age >= 15);
        }

        // Handle Tb Leprosy menu items
        if (ChwApplication.getApplicationFlavor().hasTbLeprosy()) {
            setMenuItemVisibility(menu, R.id.action_tbleprosy_screening, !TbLeprosyDao.isRegisteredForTbLeprosy(baseEntityId));
        }

        // Handle Harm Reduction menu items
        if (ChwApplication.getApplicationFlavor().hasHarmReduction()) {
            boolean isRegisteredForHarmReduction = isRegisteredForHarmReduction(baseEntityId);
            setMenuItemVisibility(menu, R.id.action_harm_reduction_assessment, !isRegisteredForHarmReduction && age >= 14);
        } else {
            setMenuItemVisibility(menu, R.id.action_harm_reduction_assessment, false);
        }

        // Handle Sober House menu items
        if (ChwApplication.getApplicationFlavor().hasHarmReductionSoberHouse()) {
            boolean isRegisteredForHarmReductionSoberHouse = isRegisteredForHarmReductionSoberHouse(baseEntityId);
            setMenuItemVisibility(menu, R.id.action_harm_reduction_sober_house_enrollment, !isRegisteredForHarmReductionSoberHouse && age >= 14);
        } else {
            setMenuItemVisibility(menu, R.id.action_harm_reduction_sober_house_enrollment, false);
        }

        // Handle SBC menu items
        if (ChwApplication.getApplicationFlavor().hasSbc()) {
            setMenuItemVisibility(menu, R.id.action_sbc_registration, !SbcDao.isRegisteredForSbc(baseEntityId) && age >= 10);
        }

        // Handle Cecap menu items
        if (ChwApplication.getApplicationFlavor().hasCecap()) {
            setMenuItemVisibility(menu, R.id.action_cancer_preventive_services_registration, !CecapDao.isRegisteredForCecap(baseEntityId) && age >= 14);
        }

        // Handle Asrh menu items
        if (ChwApplication.getApplicationFlavor().hasAsrh()) {
            setMenuItemVisibility(menu, R.id.action_asrh_registration, !AsrhDao.isRegisteredForAsrh(baseEntityId) && age >= 10 && age < 25);
        }

        if (age >= 30) {
            // Handle Diabetes Risk Assessment menu item for clients aged 30 and above
            // Disable it here because in the current implementation, we are only using it for clients who are being enrolled in HPS and not as a standalone service.
            setMenuItemVisibility(menu, R.id.action_diabetes_risk, false);
        }

        // Handle AYP menu items
        if (ChwApplication.getApplicationFlavor().hasAyp()) {
            setMenuItemVisibility(menu, R.id.action_ayp_in_school_enrollment, !AypDao.isRegisteredForAypInSchoolServices(baseEntityId) && age >= 10 && age < 25);
            setMenuItemVisibility(menu, R.id.action_ayp_parental_enrollment, !AypDao.isRegisteredForAypParentalServices(baseEntityId) && age >= 25);
            setMenuItemVisibility(menu, R.id.action_ayp_out_school_enrollment, !AypDao.isRegisteredForAypOutSchoolServices(baseEntityId) && age >= 10 && age < 25);
        }
    }

    public static boolean canOfferMotherMentorEnrollment(String gender, int age) {
        return ChwApplication.getApplicationFlavor().hasMotherMentor()
                && "Female".equalsIgnoreCase(gender) && age >= 10;
    }

    public static void updateMotherMentorEnrollmentItems(Menu menu, CommonPersonObjectClient client) {
        if (client == null) return;
        String gender = Utils.getValue(client.getColumnmaps(), DBConstants.KEY.GENDER, false);
        updateMotherMentorEnrollmentItems(menu, client.entityId(), gender, getPersonAge(client));
    }

    public static void updateMotherMentorEnrollmentActions(
            Activity activity, Menu menu, CommonPersonObjectClient client, String familyId) {
        if (client == null) return;
        String clientId = client.entityId();
        String gender = Utils.getValue(client.getColumnmaps(), DBConstants.KEY.GENDER, false);
        int age = getPersonAge(client);
        MenuItem pmtct = addMenuItemIfMissing(
                menu, R.id.action_mother_mentor_enrollment, R.string.mother_mentor_enrollment, false);
        pmtct.setOnMenuItemClickListener(item -> {
            MotherMentorRegisterActivity.startRegistration(activity, clientId, familyId, gender, age);
            return true;
        });
        updateMotherMentorEnrollmentItems(menu, clientId, gender, age);
        menu.findItem(R.id.action_mother_mentor_enroll_iit).setOnMenuItemClickListener(item -> {
            MotherMentorRegisterActivity.startRegistration(activity, clientId, familyId, gender, age,
                    org.smartregister.chw.mothermentor.util.Constants.FORMS.MOTHERMENTOR_ENROLL_IIT);
            return true;
        });
    }

    private static void updateMotherMentorEnrollmentItems(
            Menu menu, String clientId, String gender, int age) {
        boolean eligible = canOfferMotherMentorEnrollment(gender, age);
        boolean offerPmtct = eligible && !MotherMentorDao.isRegisteredForMotherMentor(clientId);
        setMenuItemVisibility(menu, R.id.action_mother_mentor_enrollment, offerPmtct);
        addMenuItemIfMissing(menu, R.id.action_mother_mentor_enroll_iit,
                R.string.mother_mentor_enroll_iit,
                eligible && !MotherMentorDao.isRegisteredForMotherMentorIit(clientId));
    }

    public static void addTbLeprosyMenuItem(Menu menu, String baseEntityId) {
        if (isMamaKinaraUser()) {
            setMenuItemVisibility(menu, R.id.action_tbleprosy_screening, false);
            return;
        }
        MenuItem tbLeprosyMenu = menu.findItem(R.id.action_tbleprosy_screening);
        if (tbLeprosyMenu == null) {
            tbLeprosyMenu = menu.add(Menu.NONE, R.id.action_tbleprosy_screening, Menu.NONE, R.string.tbleprosy_screening);
            tbLeprosyMenu.setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        }

        boolean showItem = ChwApplication.getApplicationFlavor().hasTbLeprosy()
                && !TbLeprosyDao.isRegisteredForTbLeprosy(baseEntityId);
        tbLeprosyMenu.setVisible(showItem);
    }

    private static MenuItem addMenuItemIfMissing(Menu menu, int itemId, int titleRes, boolean visible) {
        MenuItem item = menu.findItem(itemId);
        if (item == null) {
            item = menu.add(Menu.NONE, itemId, Menu.NONE, titleRes);
            item.setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        }
        item.setVisible(visible);
        return item;
    }

    public static void setMenuItemVisibility(Menu menu, int itemId, boolean visible) {
        MenuItem item = menu.findItem(itemId);
        if (item != null) {
            item.setVisible(visible);
        }
    }

    private static int getPersonAge(CommonPersonObjectClient commonPersonObject) {
        String dob = org.smartregister.chw.util.Utils.getValue(commonPersonObject.getColumnmaps(), DBConstants.KEY.DOB, false);
        if (StringUtils.isBlank(dob)) {
            return -1;
        }
        try {
            return org.smartregister.chw.util.Utils.getAgeFromDate(dob);
        } catch (IllegalArgumentException e) {
            // An unknown age must not qualify the client for an age-gated service.
            return -1;
        }
    }

    private static boolean isRegisteredForHarmReduction(String baseEntityId) {
        return StringUtils.isNotBlank(HarmReductionDao.getRegistrationStatus(baseEntityId));
    }

    private static boolean isRegisteredForHarmReductionSoberHouse(String baseEntityId) {
        return HarmReductionDao.getSoberHouseMember(baseEntityId) != null;
    }

}
