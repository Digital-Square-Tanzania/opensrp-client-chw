package org.smartregister.chw.fragment;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.NonNull;

import org.smartregister.chw.R;
import org.smartregister.chw.activity.AllClientsRegisterActivity;
import org.smartregister.chw.activity.MotherMentorProfileActivity;
import org.smartregister.chw.core.fragment.CoreAllClientsRegisterFragment;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.ayp.dao.AypDao;
import org.smartregister.chw.dao.FamilyDao;
import org.smartregister.chw.model.FamilyDetailsModel;
import org.smartregister.chw.mothermentor.dao.MotherMentorPartnerFollowUpDao;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.provider.OpdRegisterProvider;
import org.smartregister.chw.util.AllClientsRegisterClassification;
import org.smartregister.chw.util.AllClientsUtils;
import org.smartregister.commonregistry.CommonPersonObjectClient;
import org.smartregister.cursoradapter.RecyclerViewPaginatedAdapter;
import org.smartregister.family.util.Constants;
import org.smartregister.opd.utils.OpdDbConstants;

import java.util.Date;

public class AllClientsRegisterFragment extends CoreAllClientsRegisterFragment {
    public static final String REGISTER_TYPE = "register_type";
    private static final String AYP_REGISTER_TAG = "AYP";
    private static final String HARM_REDUCTION_SOBER_HOUSE_REGISTER_TYPE = "Harm Reduction Sober House";

    @Override
    public void setupViews(View view) {
        super.setupViews(view);
        View dueOnlyLayout = view.findViewById(R.id.due_only_layout);
        dueOnlyLayout.setVisibility(View.GONE);
    }

    @Override
    protected void goToClientDetailActivity(@NonNull CommonPersonObjectClient commonPersonObjectClient) {

        Activity activity = getActivity();
        String baseEntityId = commonPersonObjectClient.getCaseId();
        if (TextUtils.isEmpty(baseEntityId)) {
            baseEntityId = commonPersonObjectClient.entityId();
        }
        if (isClientPicker(activity)) {
            Intent data = new Intent();
            data.putExtra(Constants.INTENT_KEY.BASE_ENTITY_ID, baseEntityId);
            data.putExtra(org.smartregister.chw.util.Constants.EXTRA_EXISTING_HEAD_CLIENT, commonPersonObjectClient);
            activity.setResult(Activity.RESULT_OK, data);
            activity.finish();
            return;
        }

        boolean isMamaKinara = AllClientsUtils.isMamaKinaraUser();
        String registerType = AllClientsRegisterClassification.resolve(commonPersonObjectClient, isMamaKinara,
                commonPersonObjectClient.getDetails().get(REGISTER_TYPE));
        if (isMamaKinara && registerType == null) {
            AllClientsUtils.goToGenericMemberProfile(activity, commonPersonObjectClient,
                    FamilyDao.getFamilyDetail(commonPersonObjectClient.entityId()));
            return;
        }
        if (!isMamaKinara && !TextUtils.isEmpty(baseEntityId)) {
            boolean isAypClient = AypDao.isRegisteredForAypInSchoolServices(baseEntityId)
                    || AypDao.isRegisteredForAypParentalServices(baseEntityId);
            if (isAypClient && TextUtils.isEmpty(registerType)) {
                registerType = AYP_REGISTER_TAG;
                commonPersonObjectClient.getDetails().put(REGISTER_TYPE, registerType);
                commonPersonObjectClient.getColumnmaps().put(OpdDbConstants.KEY.REGISTER_TYPE, registerType);
            }
        }

        if (!isMamaKinara && CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_PARTNER.equals(registerType)) {
            MotherMentorPartnerFollowUpDao.Context state = MotherMentorPartnerFollowUpDao.getContext(
                    baseEntityId, null, new Date());
            if (state != null && !TextUtils.isEmpty(state.getLinkageId()) && !state.isActive()) {
                filterandSortExecute(countBundle());
                return;
            }
        }

        Bundle bundle = new Bundle();
        FamilyDetailsModel familyDetailsModel = FamilyDao.getFamilyDetail(commonPersonObjectClient.entityId());

        if (familyDetailsModel != null) {
            bundle.putString(org.smartregister.family.util.Constants.INTENT_KEY.FAMILY_BASE_ENTITY_ID, familyDetailsModel.getBaseEntityId());
            bundle.putString(org.smartregister.family.util.Constants.INTENT_KEY.FAMILY_HEAD, familyDetailsModel.getFamilyHead());
            bundle.putString(org.smartregister.family.util.Constants.INTENT_KEY.PRIMARY_CAREGIVER, familyDetailsModel.getPrimaryCareGiver());
            bundle.putString(org.smartregister.family.util.Constants.INTENT_KEY.FAMILY_NAME, familyDetailsModel.getFamilyName());
            bundle.putString(Constants.INTENT_KEY.VILLAGE_TOWN, commonPersonObjectClient.getDetails().get(OpdDbConstants.KEY.HOME_ADDRESS));
        }

        String motherMentorProfileId = isMamaKinara ? baseEntityId : commonPersonObjectClient.getCaseId();
        if (registerType != null) {
            switch (registerType) {
                case CoreConstants.REGISTER_TYPE.CHILD:
                    AllClientsUtils.goToChildProfile(this.getActivity(), commonPersonObjectClient, bundle);
                    break;
                case CoreConstants.REGISTER_TYPE.ANC:
                    AllClientsUtils.goToAncProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.PNC:
                    AllClientsUtils.gotToPncProfile(this.getActivity(), commonPersonObjectClient, bundle);
                    break;
                case CoreConstants.REGISTER_TYPE.MALARIA:
                    AllClientsUtils.gotToMalariaProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.ICCM:
                    AllClientsUtils.gotToIccmProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.FAMILY_PLANNING:
                    AllClientsUtils.goToFamilyPlanningProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.TB:
                    AllClientsUtils.goToTbProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.HIV:
                case CoreConstants.REGISTER_TYPE.CBHS:
                    AllClientsUtils.goToHivProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.AGYW:
                    AllClientsUtils.goToAgywProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.KVP_PrEP:
                    AllClientsUtils.goToKvpPrepProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.TBLEPROSY:
                    AllClientsUtils.goToTbLeprosyProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.AYP_OUT_SCHOOL:
                    AllClientsUtils.goToAypProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.MOTHER_MENTOR:
                    MotherMentorProfileActivity.startMe(activity, motherMentorProfileId);
                    break;
                case CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_IIT:
                    MotherMentorProfileActivity.startFollowUpProfile(activity, motherMentorProfileId,
                            MotherMentorFollowUpType.MOTHER_IIT);
                    break;
                case CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_PARTNER:
                    MotherMentorProfileActivity.startFollowUpProfile(activity, motherMentorProfileId,
                            MotherMentorFollowUpType.PARTNER);
                    break;
                case CoreConstants.REGISTER_TYPE.MOTHER_MENTOR_CHILD_EID:
                    MotherMentorProfileActivity.startFollowUpProfile(activity, motherMentorProfileId,
                            MotherMentorFollowUpType.CHILD_EID);
                    break;
                case CoreConstants.REGISTER_TYPE.SBC:
                    AllClientsUtils.goToSbcProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.CECAP:
                    AllClientsUtils.goToCecapProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.AYSRH:
                    AllClientsUtils.goToAsrhProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.HPS:
                    AllClientsUtils.goToHpsProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case CoreConstants.REGISTER_TYPE.HARM_REDUCTION:
                    AllClientsUtils.goToHarmReductionProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                case HARM_REDUCTION_SOBER_HOUSE_REGISTER_TYPE:
                    AllClientsUtils.goToHarmReductionSoberHouseProfile(this.getActivity(), commonPersonObjectClient);
                    break;
                default:
                    AllClientsUtils.goToOtherMemberProfile(this.getActivity(), commonPersonObjectClient, bundle,
                            familyDetailsModel.getFamilyHead(), familyDetailsModel.getPrimaryCareGiver());
                    break;
            }
        } else {
            if (familyDetailsModel != null) {
                AllClientsUtils.goToOtherMemberProfile(this.getActivity(), commonPersonObjectClient, bundle,
                        familyDetailsModel.getFamilyHead(), familyDetailsModel.getPrimaryCareGiver());
            }
        }
    }

    private static boolean isClientPicker(Activity activity) {
        return activity instanceof AllClientsRegisterActivity
                && ((AllClientsRegisterActivity) activity).isClientPickerMode();
    }

    @Override
    public void initializeAdapter() {
        Activity activity = getActivity();
        OpdRegisterProvider childRegisterProvider = new OpdRegisterProvider(activity, registerActionHandler,
                paginationViewHandler, () -> !isClientPicker(activity));
        clientAdapter = new RecyclerViewPaginatedAdapter(null, childRegisterProvider, context().commonrepository(this.tablename));
        clientAdapter.setCurrentlimit(20);
        clientsView.setAdapter(clientAdapter);
    }
}
