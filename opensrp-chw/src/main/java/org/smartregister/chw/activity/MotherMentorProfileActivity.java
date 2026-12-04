package org.smartregister.chw.activity;

import static org.smartregister.chw.mothermentor.util.MotherMentorHeiSchedule.parseDate;
import static org.smartregister.chw.mothermentor.util.MotherMentorMotherPregnancyUtils.displayDate;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;

import net.zetetic.database.sqlcipher.SQLiteDatabase;

import org.joda.time.Days;
import org.joda.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONObject;
import org.smartregister.chw.BuildConfig;
import org.smartregister.chw.R;
import org.smartregister.chw.application.ChwApplication;
import org.smartregister.chw.core.activity.CoreMotherMentorProfileActivity;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.core.utils.FormUtils;
import org.smartregister.chw.model.ReferralTypeModel;
import org.smartregister.chw.mothermentor.MotherMentorLibrary;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorChildEidDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorMotherVisitDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorPartnerFollowUpDao;
import org.smartregister.chw.mothermentor.domain.MemberObject;
import org.smartregister.chw.mothermentor.domain.Visit;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherClosureRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorIitRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorChildEidRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorChildEidResultEvent;
import org.smartregister.chw.mothermentor.repository.MotherMentorChildEidResultEvent.PendingSample;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherChildRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorPartnerClosureRepository;
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.mothermentor.util.DBConstants;
import org.smartregister.chw.mothermentor.util.MotherMentorChildArt;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidClosureDialog;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidExit;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidFollowUpVisitUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidProfileUi;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidResultForm;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidStatusUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpArea;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.mothermentor.util.MotherMentorIitState;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherClosure;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherClosureLabels;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorPartnerFollowUpVisitUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorPartnerClosure;
import org.smartregister.chw.mothermentor.util.MotherMentorIitText;
import org.smartregister.chw.mothermentor.util.MotherMentorVisitCompletion;
import org.smartregister.chw.mothermentor.util.MotherMentorVisitsUtil;
import org.smartregister.chw.mothermentor.util.VisitUtils;
import org.smartregister.chw.util.MarkClientAsDeceasedHelper;
import org.smartregister.chw.util.MotherMentorDeathPropagation;
import org.smartregister.domain.Event;
import org.smartregister.chw.mothermentor.util.MotherMentorDeceasedVisitUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorDeliveryChildren;
import org.smartregister.chw.util.MotherMentorDailyVisitUtils;
import org.smartregister.chw.util.MotherMentorFollowUpVisitUtils;
import org.smartregister.chw.util.MotherMentorFormWizardUtils;
import org.smartregister.chw.util.MotherMentorIitClosureDialog;
import org.smartregister.chw.util.MotherMentorMotherClosureDialog;
import org.smartregister.chw.util.MotherMentorPartnerClosureText;
import org.smartregister.commonregistry.CommonPersonObject;
import org.smartregister.commonregistry.CommonRepository;
import org.smartregister.family.util.JsonFormUtils;
import org.smartregister.family.util.Utils;
import org.smartregister.util.AppExecutors;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import timber.log.Timber;

public class MotherMentorProfileActivity extends CoreMotherMentorProfileActivity {
    static final String EXTRA_FOLLOW_UP_PROFILE = "extra_follow_up_profile";
    private static final String FORM_MOTHERMENTOR_ENROLL_IIT = "mothermentor_enroll_iit";
    private static final int REQUEST_CHILD_EID_RESULT = 1196;
    private static final String STATE_CHILD_EID_RESULT_SOURCE = "child_eid_result_source";
    private static final String ATTENDANCE_TYPE = DBConstants.KEY.ATTENDANCE_TYPE;
    private static final String PSYCHOSOCIAL_GROUP_LINKAGE =
            DBConstants.KEY.HAS_BEEN_LINKED_TO_PSYCHOSOCIAL_SUPPORT_GROUP;
    private static final String IGA_GROUP_LINKAGE = DBConstants.KEY.HAS_BEEN_LINKED_TO_IGA_GROUP;
    private static final String EDUCATION_PROVIDED = DBConstants.KEY.EDUCATION_PROVIDED;
    private static final String REFERRAL_GIVEN = DBConstants.KEY.REFERRAL_GIVEN;
    private static final String NEXT_APPOINTMENT_DATE = DBConstants.KEY.NEXT_APPOINTMENT_DATE;
    private static final String COMMENTS = DBConstants.KEY.COMMENTS;
    private static final String FOLLOW_UP_STATUS = DBConstants.KEY.FOLLOW_UP_STATUS;
    private static final String SERVICE_INTERRUPTION_REASON =
            DBConstants.KEY.SERVICE_INTERRUPTION_REASON;
    private static final String SERVICE_INTERRUPTION_REASON_OTHER =
            DBConstants.KEY.SERVICE_INTERRUPTION_REASON_OTHER;
    private static final String EXPECTED_FACILITY_VISIT_DATE =
            DBConstants.KEY.EXPECTED_FACILITY_VISIT_DATE;
    private static final String RETURNED_TO_FACILITY = DBConstants.KEY.RETURNED_TO_FACILITY;
    private static final String FACILITY_RETURN_DATE = DBConstants.KEY.FACILITY_RETURN_DATE;
    private static final int HIGH_RISK_WEEK_THRESHOLD = 8;
    private static final String[] IIT_DATE_FORMATS = new String[] {"dd-MM-yyyy", "yyyy-MM-dd"};

    private static final Set<String> REQUIRED_MOTHER_MENTOR_SERVICE_FIELDS =
            new HashSet<>(
                    Arrays.asList(
                            ATTENDANCE_TYPE,
                            PSYCHOSOCIAL_GROUP_LINKAGE,
                            IGA_GROUP_LINKAGE,
                            EDUCATION_PROVIDED,
                            REFERRAL_GIVEN,
                            NEXT_APPOINTMENT_DATE,
                            COMMENTS));
    private static final Object DEATH_RECORD_LOCK = new Object();
    private final AppExecutors deathRecordExecutors = new AppExecutors();
    private boolean deathRecordInProgress;
    private TextView iitRiskTag;
    private View iitSummary;
    private TextView pregnancyWeekView;
    private TextView followUpRoleView;
    private TextView motherClosureBanner;
    private TextView motherClosureEditNotice;
    private boolean manualVisitCompletionInProgress;
    private TextView partnerClosureBanner;
    private LinearLayout iitProfileImageRow;
    private final MotherMentorChildEidProfileUi childProfileUi = new MotherMentorChildEidProfileUi();
    private final AppExecutors childProfileExecutors = new AppExecutors();
    private final MotherMentorMotherResultUi motherResults = new MotherMentorMotherResultUi(this);
    private volatile int childProfileLoadVersion;
    private String[] childEidResultSource;
    private boolean childEidResultBusy;
    private final Handler visitAvailabilityHandler = new Handler(Looper.getMainLooper());
    private final Runnable refreshVisitAvailability =
            () -> {
                if (memberObject != null && !isFinishing()) {
                    setupButtons();
                    if (!isFinishing()) scheduleVisitAvailabilityRefresh();
                }
            };
    private final BroadcastReceiver visitDateChangedReceiver =
            new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    refreshVisitAvailability.run();
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            childEidResultSource = savedInstanceState.getStringArray(STATE_CHILD_EID_RESULT_SOURCE);
        }
        super.onCreate(savedInstanceState);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArray(STATE_CHILD_EID_RESULT_SOURCE, childEidResultSource);
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter dateChanges = new IntentFilter(Intent.ACTION_DATE_CHANGED);
        dateChanges.addAction(Intent.ACTION_TIME_CHANGED);
        dateChanges.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(visitDateChangedReceiver, dateChanges);
        refreshVisitAvailability.run();
    }

    @Override
    protected void onPause() {
        visitAvailabilityHandler.removeCallbacks(refreshVisitAvailability);
        unregisterReceiver(visitDateChangedReceiver);
        super.onPause();
    }

    private void scheduleVisitAvailabilityRefresh() {
        visitAvailabilityHandler.removeCallbacks(refreshVisitAvailability);
        Date now = getVisitAvailabilityDate();
        Calendar tomorrow = Calendar.getInstance();
        tomorrow.setTime(now);
        tomorrow.add(Calendar.DAY_OF_YEAR, 1);
        tomorrow.set(Calendar.HOUR_OF_DAY, 0);
        tomorrow.set(Calendar.MINUTE, 0);
        tomorrow.set(Calendar.SECOND, 0);
        tomorrow.set(Calendar.MILLISECOND, 0);
        visitAvailabilityHandler.postDelayed(
                refreshVisitAvailability, tomorrow.getTimeInMillis() - now.getTime());
    }

    Date getVisitAvailabilityDate() {
        return new Date();
    }

    public static void startMe(Activity activity, String baseEntityId) {
        Intent intent = new Intent(activity, MotherMentorProfileActivity.class);
        intent.putExtra(Constants.ACTIVITY_PAYLOAD.BASE_ENTITY_ID, baseEntityId);
        intent.putExtra(
                Constants.ACTIVITY_PAYLOAD.PROFILE_TYPE,
                Constants.PROFILE_TYPES.MOTHERMENTOR_PROFILE);
        activity.startActivity(intent);
    }

    public static void startFollowUpProfile(Activity activity, String baseEntityId) {
        startFollowUpProfile(activity, baseEntityId, MotherMentorFollowUpType.MOTHER_IIT);
    }

    public static void startFollowUpProfile(
            Activity activity, String baseEntityId, MotherMentorFollowUpType followUpType) {
        Intent intent = new Intent(activity, MotherMentorProfileActivity.class);
        intent.putExtra(Constants.ACTIVITY_PAYLOAD.BASE_ENTITY_ID, baseEntityId);
        intent.putExtra(
                Constants.ACTIVITY_PAYLOAD.PROFILE_TYPE,
                Constants.PROFILE_TYPES.MOTHERMENTOR_PROFILE);
        intent.putExtra(EXTRA_FOLLOW_UP_PROFILE, true);
        intent.putExtra(MotherMentorFollowUpType.EXTRA_FOLLOW_UP_TYPE, followUpType.getValue());
        activity.startActivity(intent);
    }

    @Override
    protected MemberObject getMemberObject(String baseEntityId) {
        if (isIitProfile()) {
            return MotherMentorDao.getIitHistoryMember(baseEntityId);
        }
        if (!isFollowUpProfile()) {
            MemberObject mother = MotherMentorDao.getPrimaryMemberForHistory(baseEntityId);
            if (mother != null) return mother;
        }
        MemberObject memberObject = super.getMemberObject(baseEntityId);
        if (memberObject != null) {
            return memberObject;
        }

        memberObject = getHouseholdMember(baseEntityId);
        if (memberObject != null) {
            return memberObject;
        }

        memberObject = getSecondaryEnrollmentMember(baseEntityId);
        if (memberObject == null && isFollowUpProfile()
                && getFollowUpType() == MotherMentorFollowUpType.PARTNER) {
            memberObject = MotherMentorDao.getPartnerHistoryMember(baseEntityId);
        }
        if (memberObject == null && isChildEidProfile()) {
            Map<String, String> values = loadChildEidCardValues(baseEntityId);
            if (!values.isEmpty()) {
                memberObject = new MemberObject();
                memberObject.setBaseEntityId(baseEntityId);
                memberObject.setFirstName(childValue(values, DBConstants.KEY.FIRST_NAME));
                memberObject.setMiddleName(childValue(values, DBConstants.KEY.MIDDLE_NAME));
                memberObject.setLastName(childValue(values, DBConstants.KEY.LAST_NAME));
                memberObject.setDob(childValue(values, DBConstants.KEY.CHILD_DOB));
                memberObject.setGender(childValue(values, DBConstants.KEY.GENDER));
                memberObject.setPhoneNumber(childValue(values, DBConstants.KEY.PHONE_NUMBER));
                memberObject.setFamilyBaseEntityId(childValue(values, DBConstants.KEY.RELATIONAL_ID));
                memberObject.setRelationalId(childValue(values, DBConstants.KEY.RELATIONAL_ID));
                memberObject.setAddress(childValue(values, DBConstants.KEY.VILLAGE_TOWN));
                memberObject.setUniqueId(childValue(values, DBConstants.KEY.UNIQUE_ID));
            }
        }
        return memberObject;
    }

    private MemberObject getHouseholdMember(String baseEntityId) {
        if (TextUtils.isEmpty(baseEntityId)) {
            return null;
        }

        try {
            CommonRepository commonRepository =
                    Utils.context().commonrepository(Utils.metadata().familyRegister.tableName);
            if (commonRepository == null) {
                return null;
            }

            CommonPersonObject personObject = commonRepository.findByBaseEntityId(baseEntityId);
            if (personObject != null) {
                return commonPersonObjectToHouseholdMember(personObject);
            }
        } catch (Exception e) {
            Timber.e(e, "Unable to load Mother Mentor household profile");
        }
        return null;
    }

    private MemberObject commonPersonObjectToHouseholdMember(CommonPersonObject personObject) {
        MemberObject memberObject = new MemberObject();
        memberObject.setBaseEntityId(personObject.getCaseId());
        memberObject.setFamilyBaseEntityId(personObject.getCaseId());
        memberObject.setFirstName(
                Utils.getValue(personObject.getColumnmaps(), DBConstants.KEY.FIRST_NAME, false));
        memberObject.setLastName(
                Utils.getValue(personObject.getColumnmaps(), DBConstants.KEY.LAST_NAME, false));
        memberObject.setUniqueId(
                Utils.getValue(personObject.getColumnmaps(), DBConstants.KEY.UNIQUE_ID, false));
        memberObject.setAddress(
                Utils.getValue(personObject.getColumnmaps(), DBConstants.KEY.VILLAGE_TOWN, false));
        memberObject.setPrimaryCareGiver(
                Utils.getValue(
                        personObject.getColumnmaps(), DBConstants.KEY.PRIMARY_CARE_GIVER, false));
        memberObject.setFamilyHead(
                Utils.getValue(personObject.getColumnmaps(), DBConstants.KEY.FAMILY_HEAD, false));
        memberObject.setPhoneNumber(
                Utils.getValue(personObject.getColumnmaps(), DBConstants.KEY.PHONE_NUMBER, false));
        return memberObject;
    }

    private MemberObject getSecondaryEnrollmentMember(String baseEntityId) {
        MemberObject memberObject =
                getSecondaryEnrollmentMember(
                        baseEntityId, Constants.TABLES.MOTHERMENTOR_ENROLL_IIT);
        if (memberObject != null) {
            return memberObject;
        }

        memberObject =
                getSecondaryEnrollmentMember(
                        baseEntityId, Constants.TABLES.MOTHERMENTOR_ENROLL_PARTNER);
        if (memberObject != null) {
            return memberObject;
        }

        return getSecondaryEnrollmentMember(
                baseEntityId, Constants.TABLES.MOTHERMENTOR_ENROLL_CHILD_EID);
    }

    private MemberObject getSecondaryEnrollmentMember(String baseEntityId, String tableName) {
        if (TextUtils.isEmpty(baseEntityId)) {
            return null;
        }

        String sql =
                "select m."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + ", m."
                        + DBConstants.KEY.UNIQUE_ID
                        + ", m."
                        + DBConstants.KEY.RELATIONAL_ID
                        + ", m."
                        + DBConstants.KEY.DOB
                        + ", m."
                        + DBConstants.KEY.FIRST_NAME
                        + ", m."
                        + DBConstants.KEY.MIDDLE_NAME
                        + ", m."
                        + DBConstants.KEY.LAST_NAME
                        + ", m."
                        + DBConstants.KEY.GENDER
                        + ", m."
                        + DBConstants.KEY.MARITAL_STATUS
                        + ", m."
                        + DBConstants.KEY.PHONE_NUMBER
                        + ", f."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " as "
                        + DBConstants.KEY.FAMILY_BASE_ENTITY_ID
                        + ", f."
                        + DBConstants.KEY.FIRST_NAME
                        + " as "
                        + DBConstants.KEY.FAMILY_NAME
                        + ", f."
                        + DBConstants.KEY.PRIMARY_CARE_GIVER
                        + ", f."
                        + DBConstants.KEY.FAMILY_HEAD
                        + ", f."
                        + DBConstants.KEY.VILLAGE_TOWN
                        + ", fh."
                        + DBConstants.KEY.FIRST_NAME
                        + " as "
                        + DBConstants.KEY.FAMILY_HEAD_FIRST_NAME
                        + ", fh."
                        + DBConstants.KEY.MIDDLE_NAME
                        + " as "
                        + DBConstants.KEY.FAMILY_HEAD_MIDDLE_NAME
                        + ", fh."
                        + DBConstants.KEY.LAST_NAME
                        + " as "
                        + DBConstants.KEY.FAMILY_HEAD_LAST_NAME
                        + ", fh."
                        + DBConstants.KEY.PHONE_NUMBER
                        + " as "
                        + DBConstants.KEY.FAMILY_HEAD_PHONE_NUMBER
                        + ", pcg."
                        + DBConstants.KEY.FIRST_NAME
                        + " as "
                        + DBConstants.KEY.PCG_FIRST_NAME
                        + ", pcg."
                        + DBConstants.KEY.MIDDLE_NAME
                        + " as "
                        + DBConstants.KEY.PCG_MIDDLE_NAME
                        + ", pcg."
                        + DBConstants.KEY.LAST_NAME
                        + " as "
                        + DBConstants.KEY.PCG_LAST_NAME
                        + ", pcg."
                        + DBConstants.KEY.PHONE_NUMBER
                        + " as "
                        + DBConstants.KEY.PCG_PHONE_NUMBER
                        + " from ec_family_member m inner join ec_family f on m."
                        + DBConstants.KEY.RELATIONAL_ID
                        + " = f."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " inner join "
                        + tableName
                        + " mr on mr."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " = m."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " left join ec_family_member fh on fh."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " = f."
                        + DBConstants.KEY.FAMILY_HEAD
                        + " left join ec_family_member pcg on pcg."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " = f."
                        + DBConstants.KEY.PRIMARY_CARE_GIVER
                        + " where mr."
                        + DBConstants.KEY.IS_CLOSED
                        + " = 0 AND m."
                        + DBConstants.KEY.IS_CLOSED
                        + " = 0 AND f."
                        + DBConstants.KEY.IS_CLOSED
                        + " = 0 AND m."
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " = ? ORDER BY mr."
                        + DBConstants.KEY.LAST_INTERACTED_WITH
                        + " DESC LIMIT 1";

        try {
            SQLiteDatabase db = ChwApplication.getInstance().getRepository().getReadableDatabase();
            try (Cursor cursor = db.rawQuery(sql, new String[] {baseEntityId})) {
                if (cursor.moveToFirst()) {
                    return cursorToSecondaryEnrollmentMember(cursor);
                }
            }
        } catch (Exception e) {
            Timber.e(
                    e,
                    "Unable to load Mother Mentor secondary enrollment profile from %s",
                    tableName);
        }
        return null;
    }

    private MemberObject cursorToSecondaryEnrollmentMember(Cursor cursor) {
        MemberObject memberObject = new MemberObject();
        memberObject.setFirstName(getCursorValue(cursor, DBConstants.KEY.FIRST_NAME));
        memberObject.setMiddleName(getCursorValue(cursor, DBConstants.KEY.MIDDLE_NAME));
        memberObject.setLastName(getCursorValue(cursor, DBConstants.KEY.LAST_NAME));
        memberObject.setAddress(getCursorValue(cursor, DBConstants.KEY.VILLAGE_TOWN));
        memberObject.setGender(getCursorValue(cursor, DBConstants.KEY.GENDER));
        memberObject.setMartialStatus(getCursorValue(cursor, DBConstants.KEY.MARITAL_STATUS));
        memberObject.setUniqueId(getCursorValue(cursor, DBConstants.KEY.UNIQUE_ID));
        memberObject.setDob(getCursorValue(cursor, DBConstants.KEY.DOB));
        memberObject.setFamilyBaseEntityId(
                getCursorValue(cursor, DBConstants.KEY.FAMILY_BASE_ENTITY_ID));
        memberObject.setRelationalId(getCursorValue(cursor, DBConstants.KEY.RELATIONAL_ID));
        memberObject.setPrimaryCareGiver(
                getCursorValue(cursor, DBConstants.KEY.PRIMARY_CARE_GIVER));
        memberObject.setFamilyName(getCursorValue(cursor, DBConstants.KEY.FAMILY_NAME));
        memberObject.setPhoneNumber(getCursorValue(cursor, DBConstants.KEY.PHONE_NUMBER));
        memberObject.setBaseEntityId(getCursorValue(cursor, DBConstants.KEY.BASE_ENTITY_ID));
        memberObject.setFamilyHead(getCursorValue(cursor, DBConstants.KEY.FAMILY_HEAD));
        memberObject.setFamilyHeadPhoneNumber(
                getCursorValue(cursor, DBConstants.KEY.FAMILY_HEAD_PHONE_NUMBER));

        String familyHeadName =
                (getCursorValue(cursor, DBConstants.KEY.FAMILY_HEAD_FIRST_NAME)
                                + " "
                                + getCursorValue(cursor, DBConstants.KEY.FAMILY_HEAD_MIDDLE_NAME))
                        .trim();
        memberObject.setFamilyHeadName(
                (familyHeadName
                                + " "
                                + getCursorValue(cursor, DBConstants.KEY.FAMILY_HEAD_LAST_NAME))
                        .trim());

        String primaryCareGiverName =
                (getCursorValue(cursor, DBConstants.KEY.PCG_FIRST_NAME)
                                + " "
                                + getCursorValue(cursor, DBConstants.KEY.PCG_MIDDLE_NAME))
                        .trim();
        memberObject.setPrimaryCareGiverName(
                (primaryCareGiverName + " " + getCursorValue(cursor, DBConstants.KEY.PCG_LAST_NAME))
                        .trim());

        return memberObject;
    }

    private String getCursorValue(Cursor cursor, String columnName) {
        int columnIndex = cursor.getColumnIndex(columnName);
        if (columnIndex == -1 || cursor.isNull(columnIndex)) {
            return "";
        }
        return cursor.getString(columnIndex);
    }

    @Override
    public void initializeFloatingMenu() {
        super.initializeFloatingMenu();
        if (baseMotherMentorFloatingMenu != null) {
            baseMotherMentorFloatingMenu.setReferralClickListener(
                    !getReferralTypeModels().isEmpty()
                            ? view -> openClientReferrals()
                            : null);
        }
    }

    private void openClientReferrals() {
        if (memberObject == null || TextUtils.isEmpty(memberObject.getBaseEntityId())) {
            return;
        }
        List<ReferralTypeModel> referralTypes = getReferralTypeModels();
        if (referralTypes.isEmpty()) {
            return;
        }
        org.smartregister.chw.util.Utils.launchClientReferralActivity(
                this, referralTypes, memberObject.getBaseEntityId());
    }

    public List<ReferralTypeModel> getReferralTypeModels() {
        List<ReferralTypeModel> referralTypes = new ArrayList<>();
        if (!ChwApplication.getApplicationFlavor().hasReferrals()) {
            return referralTypes;
        }
        if (isFollowUpProfile() && getFollowUpType() == MotherMentorFollowUpType.CHILD_EID) {
            referralTypes.add(
                    new ReferralTypeModel(
                            getString(R.string.sick_child),
                            BuildConfig.USE_UNIFIED_REFERRAL_APPROACH
                                    ? CoreConstants.JSON_FORM.getChildUnifiedReferralForm()
                                    : CoreConstants.JSON_FORM.getChildReferralForm(),
                            CoreConstants.TASKS_FOCUS.SICK_CHILD));
            if (BuildConfig.USE_UNIFIED_REFERRAL_APPROACH) {
                referralTypes.add(
                        new ReferralTypeModel(
                                getString(R.string.child_gbv_referral),
                                CoreConstants.JSON_FORM.getChildGbvReferralForm(),
                                CoreConstants.TASKS_FOCUS.SUSPECTED_CHILD_GBV));
            }
        } else if (BuildConfig.USE_UNIFIED_REFERRAL_APPROACH
                && isFollowUpProfile()
                && getFollowUpType() == MotherMentorFollowUpType.PARTNER) {
            referralTypes.add(
                    new ReferralTypeModel(
                            getString(R.string.hiv_referral),
                            CoreConstants.JSON_FORM.getHivReferralForm(),
                            CoreConstants.TASKS_FOCUS.SICK_HIV));
            referralTypes.add(
                    new ReferralTypeModel(
                            getString(R.string.hts_referral),
                            CoreConstants.JSON_FORM.getHtsReferralForm(),
                            CoreConstants.TASKS_FOCUS.CONVENTIONAL_HIV_TEST));
            referralTypes.add(
                    new ReferralTypeModel(
                            getString(R.string.tb_leprosy_referral),
                            CoreConstants.JSON_FORM.getTbLeprosyReferralForm(),
                            CoreConstants.TASKS_FOCUS.TBLEPROSY));
            referralTypes.add(
                    new ReferralTypeModel(
                            getString(R.string.gbv_referral),
                            CoreConstants.JSON_FORM.getGbvReferralForm(),
                            CoreConstants.TASKS_FOCUS.SUSPECTED_GBV));
        } else if (BuildConfig.USE_UNIFIED_REFERRAL_APPROACH) {
            referralTypes.add(
                    new ReferralTypeModel(
                            getString(R.string.pmtct_referral),
                            CoreConstants.JSON_FORM.getPmtctReferralForm(),
                            CoreConstants.TASKS_FOCUS.PMTCT));
        }
        return referralTypes;
    }

    @Override
    protected void setupViews() {
        super.setupViews();
        TextView toolbarTitle = findViewById(org.smartregister.chw.mothermentor.R.id.toolbar_title);
        if (toolbarTitle != null) {
            if (isChildEidProfile()) {
                toolbarTitle.setText(org.smartregister.chw.mothermentor.R.string.mothermentor_eid_title);
                Toolbar toolbar = findViewById(org.smartregister.chw.mothermentor.R.id.collapsing_toolbar);
                if (toolbar != null) {
                    toolbar.setNavigationContentDescription(R.string.mothermentor_back_to_follow_up_clients);
                }
            } else {
                toolbarTitle.setText(isFollowUpProfile() ? R.string.mothermentor_back_to_follow_up_clients
                        : org.smartregister.chw.mothermentor.R.string.return_to_mothermentor_clients);
            }
        }
        updateFollowUpRole();
        if (isChildEidProfile()) childProfileUi.positionHeader(this, followUpRoleView);
        refreshChildEidDetails();
        updateIitHighRiskTag();
        updatePregnancyWeek();
        applyMotherMentorDeceasedHandling();
    }

    private void updateFollowUpRole() {
        LinearLayout profile =
                findViewById(org.smartregister.chw.mothermentor.R.id.profile_name_layout);
        if (profile == null) return;
        if (followUpRoleView == null) {
            followUpRoleView = new TextView(this);
            followUpRoleView.setTextSize(14);
            followUpRoleView.setTypeface(Typeface.DEFAULT_BOLD);
            followUpRoleView.setTextColor(getResources().getColor(R.color.customAppThemeBlue));
            followUpRoleView.setGravity(android.view.Gravity.CENTER);
            profile.addView(followUpRoleView);
        }
        boolean showSecondaryRole =
                isFollowUpProfile() && getFollowUpType() != MotherMentorFollowUpType.MOTHER_IIT;
        followUpRoleView.setVisibility(showSecondaryRole ? View.VISIBLE : View.GONE);
        if (showSecondaryRole) {
            followUpRoleView.setText(
                    getFollowUpType() == MotherMentorFollowUpType.CHILD_EID
                            ? R.string.mothermentor_child_eid
                            : R.string.mothermentor_partner);
        }
    }

    private boolean isIitProfile() {
        return isFollowUpProfile() && getFollowUpType() == MotherMentorFollowUpType.MOTHER_IIT;
    }

    private boolean isChildEidProfile() {
        return isFollowUpProfile() && getFollowUpType() == MotherMentorFollowUpType.CHILD_EID;
    }

    protected MotherMentorChildEidRepository.State loadChildEidState(String childId) {
        return MotherMentorChildEidRepository.getState(
                ChwApplication.getInstance().getRepository().getReadableDatabase(), childId, null);
    }

    protected Map<String, String> loadChildEidCardValues(String childId) {
        return MotherMentorChildEidDao.cardValues(
                ChwApplication.getInstance().getRepository().getReadableDatabase(), childId);
    }

    protected void refreshChildEidDetails() {
        if (!isChildEidProfile() || memberObject == null
                || findViewById(org.smartregister.chw.mothermentor.R.id.profile_name_layout) == null) {
            childProfileUi.hide();
            showChildEidResultAction(false);
            return;
        }
        final String childId = memberObject.getBaseEntityId();
        final int request = ++childProfileLoadVersion;
        childProfileExecutors.diskIO().execute(() -> {
            if (request != childProfileLoadVersion) return;
            try {
                MotherMentorChildEidRepository.State child = loadChildEidState(childId);
                Map<String, String> identity = loadChildEidCardValues(childId);
                boolean pending = child.getPendingSample() != null && !MotherMentorDao.isClientDeceased(childId);
                childProfileExecutors.mainThread().execute(() -> {
                    if (request != childProfileLoadVersion || isFinishing() || isDestroyed()
                            || !isChildEidProfile() || memberObject == null
                            || !childId.equals(memberObject.getBaseEntityId())) return;
                    childProfileUi.bind(this, child, identity,
                            new org.joda.time.LocalDate(getVisitAvailabilityDate()), followUpRoleView);
                    if (pending && textViewRecordMotherMentor != null) {
                        textViewRecordMotherMentor.setVisibility(View.GONE);
                    }
                    showChildEidResultAction(pending);
                });
            } catch (Exception e) {
                Timber.e(e, "Unable to load child EID tracing details");
            }
        });
    }

    private TextView childEidResultButton() {
        return findViewById(org.smartregister.chw.mothermentor.R.id.textview_record_child_eid_result);
    }

    private void showChildEidResultAction(boolean available) {
        TextView action = childEidResultButton();
        if (action == null) return;
        action.setVisibility(available ? View.VISIBLE : View.GONE);
        action.setEnabled(!childEidResultBusy && childEidResultSource == null);
        action.setOnClickListener(view -> openChildEidResultForm());
    }

    protected PendingSample pendingChildEidResult(String childId) {
        return MotherMentorChildEidResultEvent.pending(
                ChwApplication.getInstance().getRepository().getReadableDatabase(), childId);
    }

    private void openChildEidResultForm() {
        if (memberObject == null || childEidResultBusy || childEidResultSource != null) return;
        setChildEidResultBusy(true);
        String childId = memberObject.getBaseEntityId();
        childProfileExecutors.diskIO().execute(() -> {
            try {
                PendingSample sample = pendingChildEidResult(childId);
                childProfileExecutors.mainThread().execute(() -> openChildEidResultForm(sample));
            } catch (Exception error) {
                childEidResultFailed(error);
            }
        });
    }

    private void openChildEidResultForm(PendingSample sample) {
        if (isFinishing() || isDestroyed()) return;
        if (sample == null || !matchesChildEidProfile(sample.getChildId())) {
            handleChildEidResultError(org.smartregister.chw.mothermentor.R.string.mothermentor_eid_result_unavailable);
            return;
        }
        try {
            JSONObject form = FormUtils.getFormUtils().getFormJson(MotherMentorChildEidResultForm.FORM_NAME);
            form.put(org.smartregister.util.JsonFormUtils.ENTITY_ID, sample.getChildId());
            MotherMentorChildEidResultForm.prepare(form, this, sample.getStage().getCode(),
                    sample.getSampleDate(), sample.getState(), sample.getConfirmationSampleDate());
            MotherMentorChildArt.prepareResult(form, this, sample.isDirectEnrollment(),
                    sample.getPriorArtAnswer(), sample.getState(), "");
            launchChildEidResultForm(form, childEidResultSource(sample));
        } catch (Exception error) {
            childEidResultFailed(error);
        }
    }

    private static String[] childEidResultSource(PendingSample sample) {
        LocalDate confirmationDate = sample.getConfirmationSampleDate();
        return new String[] {sample.getChildId(), sample.getEnrollmentId(), sample.getParentSubmissionId(),
                sample.getSampleSubmissionId(), sample.getStage().getCode(), sample.getSampleDate().toString(),
                sample.getState(), confirmationDate == null ? "" : confirmationDate.toString()};
    }

    private boolean matchesChildEidProfile(String childId) {
        return isChildEidProfile() && memberObject != null && childId.equals(memberObject.getBaseEntityId());
    }

    private void launchChildEidResultForm(JSONObject form, String[] source) {
        childEidResultSource = source;
        setChildEidResultBusy(false);
        startActivityForResult(MotherMentorFormWizardUtils.getFormIntent(this, form), REQUEST_CHILD_EID_RESULT);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_CHILD_EID_RESULT) {
            if (requestCode == JsonFormUtils.REQUEST_CODE_GET_JSON && resultCode == RESULT_OK
                    && data != null && confirmLegacyFollowUpDeath(requestCode, resultCode, data)) return;
            super.onActivityResult(requestCode, resultCode, data);
            return;
        }
        String[] source = childEidResultSource;
        childEidResultSource = null;
        if (resultCode != RESULT_OK || data == null || source == null) {
            setChildEidResultBusy(false);
            return;
        }
        setChildEidResultBusy(true);
        String payload = data.getStringExtra(Constants.JSON_FORM_EXTRA.JSON);
        childProfileExecutors.diskIO().execute(() -> validateChildEidResult(source, payload));
    }

    private boolean confirmLegacyFollowUpDeath(int requestCode, int resultCode, Intent data) {
        String payload = data.getStringExtra(Constants.JSON_FORM_EXTRA.JSON);
        if (TextUtils.isEmpty(payload)) return false;
        try {
            JSONObject form = new JSONObject(payload);
            if (!Constants.EVENT_TYPE.MOTHER_MENTOR_FOLLOW_UP_VISIT.equals(form.optString("encounter_type"))
                    || MotherMentorMotherChildUtils.field(form, DBConstants.KEY.FOLLOW_UP_OUTCOME) == null) return false;
            if (!"client_deceased".equals(org.smartregister.chw.mothermentor.util.JsonFormUtils.getValue(
                    form, DBConstants.KEY.FOLLOW_UP_OUTCOME))) {
                MotherMentorMotherChildUtils.put(form, DBConstants.KEY.MOTHERMENTOR_DEATH_DATE, "");
                data.putExtra(Constants.JSON_FORM_EXTRA.JSON, form.toString());
                return false;
            }
            LocalDate today = LocalDate.now();
            LocalDate earliest = MotherMentorDeceasedVisitUtils.earliestDeathDate(
                    memberObject.getBaseEntityId(), memberObject.getDob(), null, today);
            String answer = org.smartregister.chw.mothermentor.util.JsonFormUtils.getValue(
                    form, DBConstants.KEY.MOTHERMENTOR_DEATH_DATE);
            if (!MotherMentorDeceasedVisitUtils.validDeathDate(answer, earliest, today)) {
                displayToast(R.string.mothermentor_death_date_invalid);
                return true;
            }
            showDeathConfirmation(MotherMentorDeceasedVisitUtils.deathDay(answer),
                    () -> super.onActivityResult(requestCode, resultCode, data));
            return true;
        } catch (Exception e) {
            Timber.w(e, "Unable to read the Mother Mentor follow-up form");
            displayToast(R.string.mothermentor_death_date_invalid);
            return true;
        }
    }

    private void validateChildEidResult(String[] source, String payload) {
        try {
            JSONObject form = new JSONObject(payload);
            String childId = form.optString(org.smartregister.util.JsonFormUtils.ENTITY_ID);
            SQLiteDatabase db = ChwApplication.getInstance().getRepository().getReadableDatabase();
            PendingSample sample = MotherMentorChildEidResultEvent.pending(db, childId);
            if (!MotherMentorChildEidResultEvent.EVENT_TYPE.equals(form.optString("encounter_type"))
                    || sample == null || !Arrays.equals(source, childEidResultSource(sample))) {
                childProfileExecutors.mainThread().execute(() -> handleChildEidResultError(
                        org.smartregister.chw.mothermentor.R.string.mothermentor_eid_result_unavailable));
                return;
            }
            Map<String, String> answers = MotherMentorMotherChildUtils.values(form);
            int dateError = MotherMentorChildEidResultForm.receiptDateError(
                    answers, sample.getSampleDate(), sample.getConfirmationSampleDate());
            if (dateError != 0) {
                MotherMentorMotherChildUtils.put(form, DBConstants.KEY.MTOTO_RESULT_RECEIVED_DATE, "");
                childProfileExecutors.mainThread().execute(() -> retryChildEidResult(form, source, dateError));
                return;
            }
            LocalDate day = LocalDate.now();
            if (!MotherMentorChildEidResultEvent.validate(db, sample, answers, day)) {
                childProfileExecutors.mainThread().execute(() -> retryChildEidResult(form, source,
                        org.smartregister.chw.mothermentor.R.string.mothermentor_eid_result_required));
                return;
            }
            MotherMentorChildEidExit exit = MotherMentorChildEidResultEvent.preview(db, sample, answers, day);
            MotherMentorChildEidRepository.State child = exit != null && exit.needsConfirmation()
                    ? MotherMentorChildEidRepository.getState(db, childId, null) : null;
            boolean directEnrollment = child != null && child.isDirectEnrollment();
            boolean motherContinues = child != null
                    && MotherMentorMotherClosureRepository.hasOpenSibling(db, child.getMotherId(), childId);
            childProfileExecutors.mainThread().execute(() -> {
                if (isFinishing() || isDestroyed() || !matchesChildEidProfile(childId)) return;
                Runnable save = () -> saveChildEidResult(sample, answers, day, exit);
                if (exit != null && exit.needsConfirmation()) {
                    MotherMentorChildEidClosureDialog.show(this, exit, directEnrollment, motherContinues, save,
                            () -> retryChildEidResult(form, source, 0));
                } else {
                    save.run();
                }
            });
        } catch (Exception error) {
            childEidResultFailed(error);
        }
    }

    private void retryChildEidResult(JSONObject form, String[] source, int message) {
        if (isFinishing() || isDestroyed()) return;
        try {
            if (message != 0) displayToast(message);
            launchChildEidResultForm(form, source);
        } catch (Exception error) {
            childEidResultFailed(error);
        }
    }

    private void saveChildEidResult(PendingSample sample, Map<String, String> answers,
            LocalDate day, MotherMentorChildEidExit exit) {
        childProfileExecutors.diskIO().execute(() -> {
            try {
                boolean saved = MotherMentorChildEidResultEvent.save(
                        ChwApplication.getInstance().getRepository().getWritableDatabase(), sample, answers, day);
                childProfileExecutors.mainThread().execute(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (!saved) {
                        handleChildEidResultError(org.smartregister.chw.mothermentor.R.string.mothermentor_eid_result_unavailable);
                        return;
                    }
                    setChildEidResultBusy(false);
                    if (exit != null && exit.isSuccess()) displayToast(
                            org.smartregister.chw.mothermentor.R.string.mothermentor_eid_exit_success_toast);
                    setupButtons();
                });
            } catch (Exception error) {
                childEidResultFailed(error);
            }
        });
    }

    private void setChildEidResultBusy(boolean busy) {
        childEidResultBusy = busy;
        TextView action = childEidResultButton();
        if (action != null) action.setEnabled(!busy && childEidResultSource == null);
    }

    private void childEidResultFailed(Exception error) {
        Timber.e(error, "Unable to record the Child EID result");
        childProfileExecutors.mainThread().execute(() -> handleChildEidResultError(
                org.smartregister.chw.mothermentor.R.string.mothermentor_eid_result_save_failed));
    }

    private void handleChildEidResultError(int message) {
        if (isFinishing() || isDestroyed()) return;
        childEidResultSource = null;
        setChildEidResultBusy(false);
        displayToast(message);
        setupButtons();
    }

    @Override
    protected void onDestroy() {
        childProfileLoadVersion++;
        super.onDestroy();
    }

    private static String childValue(Map<String, String> values, String key) {
        String value = values.get(key);
        return value == null ? "" : value.trim();
    }

    private void updatePregnancyWeek() {
        if (isFollowUpProfile() && getFollowUpType() != MotherMentorFollowUpType.MOTHER_IIT) {
            if (pregnancyWeekView != null) pregnancyWeekView.setVisibility(View.GONE);
            return;
        }
        Integer week =
                getPregnancyWeek(memberObject == null ? null : memberObject.getBaseEntityId());
        LinearLayout profile =
                findViewById(org.smartregister.chw.mothermentor.R.id.profile_name_layout);
        if (profile == null) return;
        if (pregnancyWeekView == null) {
            pregnancyWeekView = new TextView(this);
            pregnancyWeekView.setTextSize(14);
            pregnancyWeekView.setTextColor(getResources().getColor(android.R.color.darker_gray));
            pregnancyWeekView.setGravity(android.view.Gravity.CENTER);
            profile.addView(pregnancyWeekView);
        }
        pregnancyWeekView.setVisibility(week == null ? View.GONE : View.VISIBLE);
        if (week != null)
            pregnancyWeekView.setText(getString(R.string.mothermentor_pregnancy_week, week));
    }

    private Integer getPregnancyWeek(String baseEntityId) {
        if (TextUtils.isEmpty(baseEntityId)) return null;
        try {
            SQLiteDatabase db = ChwApplication.getInstance().getRepository().getReadableDatabase();
            try (Cursor cursor =
                    db.rawQuery(
                            "SELECT edd FROM ec_anc_register WHERE "
                                    + DBConstants.KEY.BASE_ENTITY_ID
                                    + " = ? AND "
                                    + DBConstants.KEY.IS_CLOSED
                                    + " = 0 ORDER BY "
                                    + DBConstants.KEY.LAST_INTERACTED_WITH
                                    + " DESC LIMIT 1",
                            new String[] {baseEntityId})) {
                if (!cursor.moveToFirst()) return null;
                String edd = getCursorValue(cursor, "edd");
                if (TextUtils.isEmpty(edd)) return null;
                int remaining =
                        org.joda.time.Weeks.weeksBetween(
                                        new org.joda.time.DateTime().withTimeAtStartOfDay(),
                                        new org.joda.time.DateTime(edd).withTimeAtStartOfDay())
                                .getWeeks();
                return Math.max(0, Math.min(42, 40 - remaining));
            }
        } catch (Exception e) {
            Timber.e(e, "Unable to load pregnancy week for Mother Mentor profile");
            return null;
        }
    }

    private void updateIitHighRiskTag() {
        if (isIitProfile()) return;
        if (isFollowUpProfile()) {
            hideIitRiskTag();
            return;
        }
        if (memberObject == null || isFinishing()) {
            return;
        }

        Integer weeksLost = getLatestIitWeeksLost(memberObject.getBaseEntityId());
        if (weeksLost == null) {
            hideIitRiskTag();
        } else if (weeksLost >= HIGH_RISK_WEEK_THRESHOLD) {
            showIitRiskTag(
                    getString(R.string.mothermentor_risk_high),
                    getResources().getColor(R.color.mothermentor_risk_high));
        } else {
            showIitRiskTag(
                    getString(R.string.mothermentor_risk_low),
                    getResources().getColor(R.color.mothermentor_risk_low));
        }
    }

    private void hideIitRiskTag() {
        if (iitRiskTag != null) {
            iitRiskTag.setVisibility(View.GONE);
        }
    }

    private void showIitRiskTag(String label, int backgroundColor) {
        LinearLayout profileNameLayout =
                findViewById(org.smartregister.chw.mothermentor.R.id.profile_name_layout);
        if (profileNameLayout == null || imageView == null) {
            return;
        }

        ensureProfileImageTagRow();

        if (iitRiskTag == null) {
            iitRiskTag = new TextView(this);
            iitRiskTag.setTextColor(Color.WHITE);
            iitRiskTag.setTextSize(12);
            iitRiskTag.setTypeface(Typeface.DEFAULT_BOLD);
            iitRiskTag.setAllCaps(!isIitProfile());
            iitRiskTag.setPadding(dpToPx(12), dpToPx(4), dpToPx(12), dpToPx(4));

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            params.leftMargin = dpToPx(8);
            params.gravity = android.view.Gravity.CENTER_VERTICAL;
            iitProfileImageRow.addView(iitRiskTag, params);
        }
        iitRiskTag.setText(label);
        iitRiskTag.setBackground(createRiskTagBackground(backgroundColor));
        iitRiskTag.setVisibility(View.VISIBLE);
    }

    private GradientDrawable createRiskTagBackground(int backgroundColor) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(backgroundColor);
        background.setCornerRadius(dpToPx(12));
        return background;
    }

    private void ensureProfileImageTagRow() {
        if (iitProfileImageRow != null) {
            return;
        }

        ViewGroup currentParent = (ViewGroup) imageView.getParent();
        int imageIndex = currentParent.indexOfChild(imageView);
        ViewGroup.LayoutParams imageParams = imageView.getLayoutParams();
        currentParent.removeView(imageView);

        iitProfileImageRow = new LinearLayout(this);
        iitProfileImageRow.setGravity(android.view.Gravity.CENTER);
        iitProfileImageRow.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout.LayoutParams rowParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowParams.gravity = android.view.Gravity.CENTER_HORIZONTAL;

        currentParent.addView(iitProfileImageRow, imageIndex, rowParams);
        iitProfileImageRow.addView(imageView, imageParams);
    }

    private Integer getLatestIitWeeksLost(String baseEntityId) {
        if (TextUtils.isEmpty(baseEntityId)) {
            return null;
        }

        String sql =
                "SELECT "
                        + DBConstants.KEY.WEEKS_LOST
                        + ", "
                        + DBConstants.KEY.EXPECTED_RETURN_DATE
                        + " FROM "
                        + Constants.TABLES.MOTHERMENTOR_ENROLL_IIT
                        + " WHERE "
                        + DBConstants.KEY.IS_CLOSED
                        + " = 0 AND "
                        + DBConstants.KEY.BASE_ENTITY_ID
                        + " = ? ORDER BY "
                        + DBConstants.KEY.LAST_INTERACTED_WITH
                        + " DESC LIMIT 1";
        try {
            SQLiteDatabase db = ChwApplication.getInstance().getRepository().getReadableDatabase();
            try (Cursor cursor = db.rawQuery(sql, new String[] {baseEntityId})) {
                if (!cursor.moveToFirst()) {
                    return null;
                }

                int weeksLost = parseWeeksLost(getCursorValue(cursor, DBConstants.KEY.WEEKS_LOST));
                if (weeksLost > 0) {
                    return weeksLost;
                }

                return calculateWeeksLost(
                        getCursorValue(cursor, DBConstants.KEY.EXPECTED_RETURN_DATE));
            }
        } catch (Exception e) {
            Timber.e(e, "Unable to load Mother Mentor IIT weeks lost");
            return null;
        }
    }

    private int parseWeeksLost(String weeksLost) {
        if (TextUtils.isEmpty(weeksLost)) {
            return 0;
        }

        try {
            return (int) Double.parseDouble(weeksLost);
        } catch (NumberFormatException e) {
            Timber.e(e, "Unable to parse Mother Mentor IIT weeks lost: %s", weeksLost);
            return 0;
        }
    }

    private int calculateWeeksLost(String expectedReturnDate) {
        Date returnDate = parseIitDate(expectedReturnDate);
        if (returnDate == null) {
            return 0;
        }

        long daysLost = TimeUnit.MILLISECONDS.toDays(new Date().getTime() - returnDate.getTime());
        if (daysLost <= 0) {
            return 0;
        }
        return (int) (daysLost / 7);
    }

    private Date parseIitDate(String dateValue) {
        if (TextUtils.isEmpty(dateValue)) {
            return null;
        }

        for (String dateFormat : IIT_DATE_FORMATS) {
            try {
                SimpleDateFormat simpleDateFormat = new SimpleDateFormat(dateFormat, Locale.US);
                simpleDateFormat.setLenient(false);
                return simpleDateFormat.parse(dateValue);
            } catch (ParseException e) {
                // Try the next supported date format.
            }
        }
        Timber.w("Unable to parse Mother Mentor IIT expected return date: %s", dateValue);
        return null;
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        boolean result = super.onCreateOptionsMenu(menu);
        if (!isFollowUpProfile() && !isClientDeceased() && !isServiceCardClosed()) {
            menu.add(
                            Menu.NONE,
                            R.id.action_mothermentor_enroll_iit,
                            Menu.NONE,
                            R.string.mothermentor_enroll_iit)
                    .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        }
        menu.add(
                        Menu.NONE,
                        R.id.action_mothermentor_enroll_partner,
                        Menu.NONE,
                        R.string.mothermentor_link_partner)
                .setVisible(canLinkMotherMentorClient())
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        menu.add(
                        Menu.NONE,
                        R.id.action_mothermentor_enroll_child_eid,
                        Menu.NONE,
                        R.string.mothermentor_link_child_eid)
                .setVisible(canLinkMotherMentorClient())
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        updateDeceasedMenuItems(menu);
        return result;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        boolean result = super.onPrepareOptionsMenu(menu);
        updateDeceasedMenuItems(menu);
        return result;
    }

    private void updateDeceasedMenuItems(Menu menu) {
        boolean unavailable = isClientDeceased() || isServiceCardClosed();
        MenuItem iit = menu.findItem(R.id.action_mothermentor_enroll_iit);
        if (iit != null) iit.setVisible(!unavailable && canEnrollInMotherMentorIit());
        for (int itemId : new int[] {R.id.action_mothermentor_enroll_partner,
                R.id.action_mothermentor_enroll_child_eid}) {
            MenuItem item = menu.findItem(itemId);
            if (item != null && unavailable) item.setVisible(false);
        }
        MenuItem remove = menu.findItem(R.id.action_remove_member);
        if (remove != null) {
            boolean editing = canEditMenuDeath();
            remove.setTitle(editing ? R.string.mothermentor_edit_death_date : R.string.mothermentor_record_death);
            remove.setVisible(memberObject != null
                    && !TextUtils.equals(memberObject.getBaseEntityId(), memberObject.getFamilyBaseEntityId())
                    && (editing || !hasRecordedDeath() && !isServiceCardClosed()));
        }
    }

    private boolean canEnrollInMotherMentorIit() {
        return memberObject != null
                && !MotherMentorDao.isRegisteredForMotherMentorIit(memberObject.getBaseEntityId());
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_remove_member) {
            if (canEditMenuDeath() || !hasRecordedDeath() && !isServiceCardClosed()) openDeathDate();
            return true;
        }
        if ((itemId == R.id.action_mothermentor_enroll_iit
                || itemId == R.id.action_mothermentor_enroll_partner
                || itemId == R.id.action_mothermentor_enroll_child_eid)
                && (isClientDeceased() || isServiceCardClosed())) {
            return true;
        }
        if (itemId == R.id.action_mothermentor_enroll_iit) {
            if (!isFollowUpProfile() && canEnrollInMotherMentorIit()) {
                startSecondaryEnrollment(FORM_MOTHERMENTOR_ENROLL_IIT);
            }
            return true;
        } else if (itemId == R.id.action_mothermentor_enroll_partner) {
            if (canLinkMotherMentorClient()) {
                Intent intent = new Intent(this, MotherMentorPartnerRegisterActivity.class);
                intent.putExtra(
                        MotherMentorPartnerRegisterActivity.MOTHER_ID,
                        memberObject.getBaseEntityId());
                startActivity(intent);
            }
            return true;
        } else if (itemId == R.id.action_mothermentor_enroll_child_eid) {
            if (canLinkMotherMentorClient()) {
                Intent intent = new Intent(this, MotherMentorChildEidRegisterActivity.class);
                intent.putExtra(
                        MotherMentorChildEidRegisterActivity.MOTHER_ID,
                        memberObject.getBaseEntityId());
                startActivity(intent);
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private boolean canLinkMotherMentorClient() {
        if (memberObject == null || TextUtils.isEmpty(memberObject.getBaseEntityId())
                || isClientDeceased() || isServiceCardClosed()) return false;
        try {
            return new org.smartregister.chw.repository.MotherMentorPartnerRepository(
                                    ChwApplication.getInstance()
                                            .getRepository()
                                            .getReadableDatabase())
                            .findMother(memberObject.getBaseEntityId())
                    != null;
        } catch (Exception e) {
            Timber.e(e, "Unable to check Mother Mentor client linking eligibility");
            return false;
        }
    }

    @Override
    protected void setupButtons() {
        if (isFinishing()) return;
        super.setupButtons();
        refreshChildEidDetails();
        MotherMentorPartnerClosure closure = loadPartnerClosure();
        updatePartnerClosureBanner(closure);
        updateIitCard();
        boolean deceased = isClientDeceased();
        updateDeceasedClientStatusTag(deceased);
        updateMotherClosureBanner();
        motherResults.refresh();
        if (isServiceCardClosed()) {
            if (isIitProfile() && textViewRecordMotherMentor != null) {
                textViewRecordMotherMentor.setText(R.string.mothermentor_record_follow_up);
            }
            hideDeceasedClientActionViews();
            refreshMedicalHistory(true);
            return;
        }
        if (deceased) {
            hideDeceasedClientActionViews();
            refreshMedicalHistory(true);
            return;
        }
        if (textViewRecordMotherMentor != null) {
            textViewRecordMotherMentor.setVisibility(View.VISIBLE);
            boolean canStartVisit =
                    !closure.isClosed() && (isFollowUpProfile()
                            ? !hasCompletedFollowUpVisitToday()
                            : !hasCompletedServiceVisitToday());
            textViewRecordMotherMentor.setEnabled(canStartVisit);
            textViewRecordMotherMentor.setAlpha(canStartVisit ? 1f : 0.5f);
            if (isFollowUpProfile()) {
                textViewRecordMotherMentor.setText(R.string.mothermentor_record_follow_up);
            } else if (memberObject != null
                    && TextUtils.equals(
                            memberObject.getBaseEntityId(), memberObject.getFamilyBaseEntityId())) {
                textViewRecordMotherMentor.setText(R.string.mothermentor_household_record);
            } else {
                textViewRecordMotherMentor.setText(
                        org.smartregister.chw.mothermentor.R.string.record_mothermentor);
            }
        }
        enforceProcessVisitVisibility(closure.isClosed());
        refreshMedicalHistory(true);
    }

    String motherResultId() {
        return memberObject == null || isFollowUpProfile() || isClientDeceased()
                ? "" : memberObject.getBaseEntityId();
    }

    void showMotherClosureEditNotice(int notice) {
        if (motherClosureEditNotice != null) motherClosureEditNotice.setVisibility(View.GONE);
        if (notice == 0 || motherClosureBanner == null
                || !(motherClosureBanner.getParent() instanceof ViewGroup)) return;
        ViewGroup profile = (ViewGroup) motherClosureBanner.getParent();
        if (motherClosureEditNotice == null) {
            motherClosureEditNotice = new TextView(this);
            motherClosureEditNotice.setGravity(android.view.Gravity.CENTER);
            motherClosureEditNotice.setPadding(dpToPx(16), dpToPx(6), dpToPx(16), dpToPx(6));
            profile.addView(motherClosureEditNotice, profile.indexOfChild(motherClosureBanner) + 1);
        }
        motherClosureEditNotice.setText(notice);
        motherClosureEditNotice.setVisibility(View.VISIBLE);
    }

    protected boolean isMotherCardClosed() {
        if (isFollowUpProfile() || memberObject == null
                || TextUtils.isEmpty(memberObject.getBaseEntityId())) return false;
        try {
            return MotherMentorMotherClosureRepository.isClosed(
                    ChwApplication.getInstance().getRepository().getReadableDatabase(),
                    memberObject.getBaseEntityId());
        } catch (Exception e) {
            Timber.e(e, "Unable to check the mother card closure state");
            return false;
        }
    }

    protected boolean isLinkedFollowUpCardClosed() {
        if (!isFollowUpProfile() || memberObject == null
                || TextUtils.isEmpty(memberObject.getBaseEntityId())) return false;
        if (isIitProfile()) return loadIitState(null).isClosed();
        return MotherMentorMotherClosureRepository.isFollowUpEnrollmentClosed(
                ChwApplication.getInstance().getRepository().getReadableDatabase(),
                memberObject.getBaseEntityId(), getFollowUpType());
    }

    private boolean isServiceCardClosed() {
        return isMotherCardClosed() || isLinkedFollowUpCardClosed();
    }

    protected MotherMentorMotherClosure getMotherClosureState() {
        return MotherMentorMotherClosureRepository.getState(
                ChwApplication.getInstance().getRepository().getReadableDatabase(),
                memberObject.getBaseEntityId(), null);
    }

    void updateMotherClosureBanner() {
        if (isChildEidProfile() || isIitProfile()) {
            if (motherClosureBanner != null) motherClosureBanner.setVisibility(View.GONE);
            return;
        }
        ViewGroup profile = textViewRecordMotherMentor != null
                        && textViewRecordMotherMentor.getParent() instanceof LinearLayout
                ? (ViewGroup) textViewRecordMotherMentor.getParent()
                : findViewById(org.smartregister.chw.mothermentor.R.id.profile_name_layout);
        if (profile == null) return;
        if (motherClosureBanner == null) {
            motherClosureBanner = new TextView(this);
            motherClosureBanner.setTextSize(14);
            motherClosureBanner.setTypeface(Typeface.DEFAULT_BOLD);
            motherClosureBanner.setTextColor(getResources().getColor(R.color.alert_urgent_red));
            motherClosureBanner.setGravity(android.view.Gravity.CENTER);
            int afterButton = profile.indexOfChild(textViewRecordMotherMentor) + 1;
            profile.addView(motherClosureBanner, afterButton);
        }
        boolean closed = isServiceCardClosed();
        motherClosureBanner.setVisibility(closed ? View.VISIBLE : View.GONE);
        if (!closed) return;
        MotherMentorMotherClosure state = getMotherClosureState();
        String closedDate = displayDate(parseDate(state.getClosedDate()));
        if (closedDate.isEmpty()) {
            motherClosureBanner.setText(org.smartregister.chw.mothermentor.R.string
                    .mothermentor_mother_closed_message);
            return;
        }
        String summary = getString(
                org.smartregister.chw.mothermentor.R.string.mothermentor_mother_closed_banner,
                MotherMentorMotherClosureLabels.label(this, state.isClosed() ? state.getStatus() : null),
                closedDate);
        if (MotherMentorMotherClosure.CHILD_DECEASED.equals(state.getStatus())) {
            SQLiteDatabase db = ChwApplication.getInstance().getRepository().getReadableDatabase();
            LocalDate today = LocalDate.fromDateFields(getVisitAvailabilityDate());
            for (MotherMentorMotherChildRepository.State child : MotherMentorMotherChildRepository
                    .getStates(db, memberObject.getBaseEntityId(), null, today)) {
                if (child.getChildDeathDate() == null) continue;
                summary += "\n" + MotherMentorDeliveryChildren.label(this, child.getNumber(), child.getSex())
                        + " · " + getString(R.string.mothermentor_death_date_value, displayDate(child.getChildDeathDate()));
            }
        }
        motherClosureBanner.setText(summary);
    }

    protected MotherMentorIitState loadIitState(String excludedVisitId) {
        if (memberObject == null) return MotherMentorIitState.active();
        try {
            return MotherMentorIitRepository.getState(
                    ChwApplication.getInstance().getRepository().getReadableDatabase(),
                    memberObject.getBaseEntityId(), excludedVisitId);
        } catch (Exception e) {
            Timber.e(e, "Unable to load the IIT card state");
            return MotherMentorIitState.active();
        }
    }

    private void updateIitCard() {
        if (!isIitProfile() || memberObject == null) return;
        LinearLayout profile = findViewById(org.smartregister.chw.mothermentor.R.id.profile_name_layout);
        if (profile == null) return;
        MotherMentorIitState state = loadIitState(null);
        updateIitStatusPill(state);
        updateIitSummary(profile, state);
    }

    private void updateIitStatusPill(MotherMentorIitState state) {
        int label = org.smartregister.chw.mothermentor.R.string.mothermentor_iit_badge;
        int color = R.color.mothermentor_risk_high;
        if (state.isClosed()) {
            label = org.smartregister.chw.mothermentor.R.string.mothermentor_iit_closed;
        } else if (MotherMentorIitState.REFERRED.equals(state.getReturnState())) {
            label = org.smartregister.chw.mothermentor.R.string.mothermentor_iit_agreed;
            color = org.smartregister.chw.mothermentor.R.color.mothermentor_iit_amber;
        }
        showIitRiskTag(getString(label), getResources().getColor(color));
    }

    private void updateIitSummary(LinearLayout profile, MotherMentorIitState state) {
        if (iitSummary == null) {
            iitSummary = getLayoutInflater().inflate(R.layout.mothermentor_iit_summary, profile, false);
            View actionBar = (View) textViewRecordMotherMentor.getParent();
            ViewGroup.MarginLayoutParams actionParams =
                    (ViewGroup.MarginLayoutParams) textViewRecordMotherMentor.getLayoutParams();
            LinearLayout.LayoutParams summaryParams =
                    (LinearLayout.LayoutParams) iitSummary.getLayoutParams();
            summaryParams.leftMargin = actionBar.getPaddingLeft() + actionParams.leftMargin
                    - profile.getPaddingLeft();
            summaryParams.rightMargin = actionBar.getPaddingRight() + actionParams.rightMargin
                    - profile.getPaddingRight();
            profile.addView(iitSummary, summaryParams);
        }

        TextView missedValue = iitSummary.findViewById(R.id.iit_summary_missed_value);
        LocalDate missedDate = parseDate(state.getMissedAppointmentDate());
        if (missedDate == null) {
            missedValue.setText(R.string.mothermentor_iit_summary_date_unavailable);
        } else {
            int elapsedDays = Math.max(0, Days.daysBetween(missedDate,
                    new LocalDate(getVisitAvailabilityDate())).getDays());
            missedValue.setText(getResources().getQuantityString(
                    R.plurals.mothermentor_iit_summary_missed_value, elapsedDays,
                    displayDate(missedDate), elapsedDays));
        }

        View closure = iitSummary.findViewById(R.id.iit_summary_closure);
        closure.setVisibility(state.isClosed() ? View.VISIBLE : View.GONE);
        if (!state.isClosed()) return;
        TextView closureValue = closure.findViewById(R.id.iit_summary_closure_value);
        String reason = MotherMentorIitText.reason(this, state.getStatus());
        String closedDate = displayDate(parseDate(state.getClosedDate()));
        String summary = closedDate.isEmpty() ? reason
                : getString(org.smartregister.chw.mothermentor.R.string.mothermentor_iit_closed_banner,
                        reason, closedDate);
        closureValue.setText(MotherMentorFollowUpArea.appendTo(this, summary, state.getMovedArea()));
    }

    protected MotherMentorPartnerClosure loadPartnerClosure() {
        if (!isFollowUpProfile() || getFollowUpType() != MotherMentorFollowUpType.PARTNER
                || memberObject == null) return MotherMentorPartnerClosure.active();
        return MotherMentorPartnerClosureRepository.getState(
                ChwApplication.getInstance().getRepository().getReadableDatabase(),
                memberObject.getBaseEntityId(), null);
    }

    private boolean isPartnerFollowUpClosed() {
        if (isFinishing()) return true;
        if (!loadPartnerClosure().isClosed()) return false;
        setupButtons();
        return true;
    }

    private void updatePartnerClosureBanner(MotherMentorPartnerClosure closure) {
        if (!closure.isClosed()) {
            if (partnerClosureBanner != null) partnerClosureBanner.setVisibility(View.GONE);
            return;
        }
        if (partnerClosureBanner == null && textViewRecordMotherMentor != null
                && textViewRecordMotherMentor.getParent() instanceof LinearLayout) {
            partnerClosureBanner = new TextView(this);
            int padding = (int) (16 * getResources().getDisplayMetrics().density);
            partnerClosureBanner.setPadding(padding, padding / 2, padding, padding / 2);
            partnerClosureBanner.setTextSize(14);
            LinearLayout bar = (LinearLayout) textViewRecordMotherMentor.getParent();
            bar.addView(partnerClosureBanner, bar.indexOfChild(textViewRecordMotherMentor) + 1,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        if (partnerClosureBanner != null) {
            partnerClosureBanner.setVisibility(View.VISIBLE);
            String summary = getString(
                    org.smartregister.chw.mothermentor.R.string.mothermentor_partner_closed_banner,
                    MotherMentorPartnerClosureText.reason(this, closure.getClosureReason()),
                    displayDate(parseDate(closure.getClosedDate())));
            partnerClosureBanner.setText(MotherMentorFollowUpArea.appendTo(this, summary, closure.getMovedArea()));
        }
    }

    protected boolean isClientDeceased() {
        if (memberObject == null || TextUtils.isEmpty(memberObject.getBaseEntityId())) return false;
        try {
            return MotherMentorDao.isClientDeceased(memberObject.getBaseEntityId());
        } catch (Exception e) {
            Timber.e(e, "Unable to check Mother Mentor death status");
            return false;
        }
    }

    private boolean hasRecordedDeath() {
        if (memberObject == null || TextUtils.isEmpty(memberObject.getBaseEntityId())) return false;
        try {
            return MotherMentorDao.hasRecordedDeath(memberObject.getBaseEntityId());
        } catch (Exception e) {
            Timber.e(e, "Unable to check shared death record");
            return false;
        }
    }

    void updateDeceasedClientStatusTag(boolean deceased) {
        TextView status = findViewById(org.smartregister.chw.mothermentor.R.id.family_mothermentor_head);
        if (status == null) return;
        if (deceased) {
            String label = getString(org.smartregister.chw.mothermentor.R.string.mothermentor_status_deceased);
            Date deathDate = memberObject == null ? null
                    : MotherMentorDao.getClientDeathDate(memberObject.getBaseEntityId());
            if (deathDate != null) {
                label += "\n" + getString(R.string.mothermentor_death_date_value,
                        displayDate(LocalDate.fromDateFields(deathDate)));
                LocalDate closed = MotherMentorDao.getDeathRecordedOn(memberObject.getBaseEntityId());
                if (closed != null) {
                    label += "\n" + getString(R.string.mothermentor_death_closed_on, displayDate(closed));
                }
            }
            status.setText(label);
        }
        status.setVisibility(deceased ? View.VISIBLE : View.GONE);
    }

    private void hideDeceasedClientActionViews() {
        showChildEidResultAction(false);
        if (textViewRecordMotherMentor != null) {
            boolean showDisabled = !isChildEidProfile() && isServiceCardClosed();
            textViewRecordMotherMentor.setVisibility(showDisabled ? View.VISIBLE : View.GONE);
            if (showDisabled) {
                textViewRecordMotherMentor.setEnabled(false);
                textViewRecordMotherMentor.setAlpha(0.5f);
            }
        }
        if (manualProcessVisit != null) manualProcessVisit.setVisibility(View.GONE);
        if (mothermentorServiceInProgress != null) mothermentorServiceInProgress.setVisibility(View.GONE);
        if (visitInProgress != null) visitInProgress.setVisibility(View.GONE);
        if (textViewVisitDoneEdit != null) textViewVisitDoneEdit.setVisibility(View.GONE);
    }

    void applyMotherMentorDeceasedHandling() {
        if (!isClientDeceased()) return;
        updateDeceasedClientStatusTag(true);
        hideDeceasedClientActionViews();
        if (deathRecordInProgress || !isDeathRecordSessionActive()) return;
        final String providerId = getDeathRecordProviderId();
        if (TextUtils.isEmpty(providerId)) return;
        final MemberObject client = memberObject;
        final boolean childEid = isFollowUpProfile()
                && getFollowUpType() == MotherMentorFollowUpType.CHILD_EID;
        deathRecordInProgress = true;
        deathRecordExecutors.diskIO().execute(() -> {
            try {
                synchronized (DEATH_RECORD_LOCK) {
                    if (!isDeathRecordSessionActive()
                            || !TextUtils.equals(providerId, getDeathRecordProviderId())) return;
                    if (!MotherMentorDao.hasRecordedDeath(client.getBaseEntityId())) {
                        Date date = MotherMentorDao.getClientDeathDate(client.getBaseEntityId());
                        if (date == null) {
                            throw new IllegalStateException("Recorded death/service date is unavailable");
                        }
                        String deathDate =
                                new SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).format(date);
                        if (childEid) {
                            MarkClientAsDeceasedHelper.markChildAsDeceased(this,
                                    client.getBaseEntityId(), client.getFirstName(),
                                    client.getMiddleName(), client.getLastName(),
                                    client.getGender(), deathDate);
                        } else {
                            MarkClientAsDeceasedHelper.markAsDeceased(this,
                                    client.getBaseEntityId(), client.getFirstName(),
                                    client.getMiddleName(), client.getLastName(),
                                    client.getGender(), deathDate);
                        }
                    }
                    // Repairs enrollments left open by an older app after a shared death record.
                    MotherMentorDao.closeDeceasedClientEnrollments(client.getBaseEntityId());
                }
            } catch (Exception e) {
                Timber.e(e, "Unable to record Mother Mentor client death");
                deathRecordExecutors.mainThread().execute(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        displayToast(org.smartregister.chw.mothermentor.R.string.mothermentor_death_record_failed);
                    }
                });
            } finally {
                deathRecordExecutors.mainThread().execute(() -> {
                    deathRecordInProgress = false;
                    if (!isFinishing() && !isDestroyed()) invalidateOptionsMenu();
                });
            }
        });
    }

    protected boolean isDeathRecordSessionActive() {
        return !context().IsUserLoggedOut();
    }

    protected String getDeathRecordProviderId() {
        return context().allSharedPreferences().fetchRegisteredANM();
    }

    private boolean canEditMenuDeath() {
        if (memberObject == null) return false;
        String id = memberObject.getBaseEntityId();
        Event death = MotherMentorDeathPropagation.menuDeath(id);
        if (death == null && hasRecordedDeath()) death = MotherMentorDeathPropagation.legacyFollowUpDeath(id);
        return MotherMentorDeathPropagation.isMenuDeathEditable(death, LocalDate.now());
    }

    private void openDeathDate() {
        if (memberObject == null || TextUtils.isEmpty(memberObject.getBaseEntityId())
                || TextUtils.equals(memberObject.getBaseEntityId(), memberObject.getFamilyBaseEntityId())
                || deathRecordInProgress) return;
        String personId = memberObject.getBaseEntityId();
        LocalDate today = LocalDate.now();
        LocalDate earliest = MotherMentorDeceasedVisitUtils.earliestDeathDate(personId, memberObject.getDob(),
                isFollowUpProfile() ? getFollowUpType() : null, today);
        if (earliest != null && earliest.isAfter(today)) {
            displayToast(R.string.mothermentor_death_date_invalid);
            return;
        }
        Date existing = MotherMentorDao.getClientDeathDate(personId);
        LocalDate initial = existing == null ? today : LocalDate.fromDateFields(existing);
        if (initial.isAfter(today) || earliest != null && initial.isBefore(earliest)) initial = today;
        boolean child = isChildEidProfile();
        DatePickerDialog picker = new DatePickerDialog(this, (view, year, month, day) -> {
            LocalDate selection = new LocalDate(year, month + 1, day);
            if (!MotherMentorDeceasedVisitUtils.validDeathDate(selection.toString(), earliest, LocalDate.now())) {
                displayToast(R.string.mothermentor_death_date_invalid);
                return;
            }
            showDeathConfirmation(selection, () -> saveMenuDeath(personId, selection, child));
        }, initial.getYear(), initial.getMonthOfYear() - 1, initial.getDayOfMonth());
        picker.setTitle(R.string.mothermentor_date_of_death);
        if (earliest != null) picker.getDatePicker().setMinDate(earliest.toDate().getTime());
        picker.getDatePicker().setMaxDate(today.toDate().getTime());
        picker.show();
    }

    private void showDeathConfirmation(LocalDate date, Runnable save) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.mothermentor_record_death)
                .setMessage(getString(R.string.mothermentor_death_close_confirm, displayDate(date)))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(org.smartregister.chw.mothermentor.R.string.mothermentor_household_close_confirm,
                        (dialog, which) -> save.run())
                .show();
    }

    private void saveMenuDeath(String personId, LocalDate date, boolean child) {
        if (deathRecordInProgress || !isDeathRecordSessionActive()) return;
        deathRecordInProgress = true;
        String providerId = getDeathRecordProviderId();
        deathRecordExecutors.diskIO().execute(() -> {
            try {
                synchronized (DEATH_RECORD_LOCK) {
                    if (!isDeathRecordSessionActive()
                            || !TextUtils.equals(providerId, getDeathRecordProviderId())) return;
                    MotherMentorDeathPropagation.recordMenuDeath(this, personId, date, child);
                }
            } catch (Exception e) {
                Timber.e(e, "Unable to save the Mother Mentor menu death");
                deathRecordExecutors.mainThread().execute(() -> {
                    if (!isFinishing()) displayToast(
                            org.smartregister.chw.mothermentor.R.string.mothermentor_death_record_failed);
                });
            } finally {
                deathRecordExecutors.mainThread().execute(() -> {
                    deathRecordInProgress = false;
                    if (!isFinishing()) {
                        setupButtons();
                        invalidateOptionsMenu();
                    }
                });
            }
        });
    }

    private boolean hasCompletedServiceVisitToday() {
        return memberObject != null
                && MotherMentorDailyVisitUtils.hasCompletedServiceVisitToday(
                        currentMotherServiceVisits(), getVisitAvailabilityDate());
    }

    private List<Visit> currentMotherServiceVisits() {
        List<Visit> visits = VisitUtils.getVisitsOnly(
                memberObject.getBaseEntityId(), Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        if (!visits.isEmpty()) {
            MotherMentorMotherVisitDao.Context enrollment = motherServiceContext();
            visits.removeIf(visit -> isEarlierMotherServiceVisit(visit, enrollment));
        }
        return visits;
    }

    private MotherMentorMotherVisitDao.Context motherServiceContext() {
        return MotherMentorMotherVisitDao.getContext(
                ChwApplication.getInstance().getRepository().getReadableDatabase(),
                memberObject.getBaseEntityId());
    }

    private static boolean isEarlierMotherServiceVisit(
            Visit visit, MotherMentorMotherVisitDao.Context enrollment) {
        if (visit == null || enrollment.getEnrollmentId().isEmpty()) return false;
        String event = TextUtils.isEmpty(visit.getJson()) ? visit.getPreProcessedJson() : visit.getJson();
        return !MotherMentorMotherVisitDao.belongsToEnrollment(enrollment, event);
    }

    private boolean hasCompletedFollowUpVisitToday() {
        if (memberObject == null) return false;
        if (getFollowUpType() == MotherMentorFollowUpType.PARTNER) {
            return MotherMentorDao.hasCompletedPartnerFollowUpVisitToday(
                    memberObject.getBaseEntityId(), getVisitAvailabilityDate());
        }
        if (isIitProfile()) {
            return MotherMentorFollowUpVisitUtils.hasCompletedIitVisitToday(
                    memberObject.getBaseEntityId(), getVisitAvailabilityDate());
        }
        return getFollowUpType() == MotherMentorFollowUpType.CHILD_EID
                && MotherMentorDao.hasCompletedChildEidFollowUpVisitToday(
                        memberObject.getBaseEntityId(), getVisitAvailabilityDate());
    }

    boolean isFollowUpProfile() {
        return getIntent() != null && getIntent().getBooleanExtra(EXTRA_FOLLOW_UP_PROFILE, false);
    }

    MotherMentorFollowUpType getFollowUpType() {
        return MotherMentorFollowUpType.fromValue(
                getIntent() == null
                        ? null
                        : getIntent()
                                .getStringExtra(MotherMentorFollowUpType.EXTRA_FOLLOW_UP_TYPE));
    }

    @Override
    protected Visit getServiceVisit() {
        if (isFollowUpProfile() && memberObject != null) {
            // Legacy sectioned follow-ups were stored as MotherMentor Services. Keep them in
            // history, but do not resume them with a different category schema.
            Visit latest = MotherMentorLibrary.getInstance()
                    .visitRepository()
                    .getLatestVisit(
                            memberObject.getBaseEntityId(), getFollowUpType().getEventType());
            return isEarlierIitVisit(latest) ? null : latest;
        }
        Visit latest = super.getServiceVisit();
        if (latest == null || !isEarlierMotherServiceVisit(latest, motherServiceContext())) {
            return latest;
        }
        return currentMotherServiceVisits().stream()
                .max(Comparator.comparing(Visit::getDate, Comparator.nullsFirst(Comparator.naturalOrder())))
                .orElse(null);
    }

    private boolean isEarlierIitVisit(Visit visit) {
        return isIitProfile() && visit != null && !MotherMentorIitRepository.belongsToCurrentEnrollment(
                ChwApplication.getInstance().getRepository().getReadableDatabase(),
                visit.getBaseEntityId(), visit.getJson());
    }

    @Override
    public void onClick(View view) {
        if (view.getId() == org.smartregister.chw.mothermentor.R.id.textview_record_mothermentor) {
            if (memberObject == null || TextUtils.isEmpty(memberObject.getBaseEntityId())) {
                Timber.w("Unable to start Mother Mentor follow-up: client identity is missing");
                Toast.makeText(
                                this,
                                org.smartregister.chw.mothermentor.R.string
                                        .error_unable_to_open_profile,
                                Toast.LENGTH_SHORT)
                        .show();
                return;
            }
            openRecordClientVisit();
            return;
        }
        super.onClick(view);
    }

    private void enforceProcessVisitVisibility(boolean partnerClosed) {
        if (partnerClosed) {
            manualProcessVisit.setVisibility(View.GONE);
            mothermentorServiceInProgress.setVisibility(View.GONE);
            if (visitInProgress != null) visitInProgress.setVisibility(View.GONE);
            if (textViewVisitDoneEdit != null) textViewVisitDoneEdit.setVisibility(View.GONE);
            return;
        }
        Visit latestVisit = getServiceVisit();
        if (latestVisit == null) {
            manualProcessVisit.setVisibility(View.GONE);
            mothermentorServiceInProgress.setVisibility(View.GONE);
            return;
        }

        if (isVisitOnProgress(latestVisit)) {
            textViewRecordMotherMentor.setVisibility(View.GONE);
            mothermentorServiceInProgress.setVisibility(View.VISIBLE);
        } else {
            mothermentorServiceInProgress.setVisibility(View.GONE);
        }

        boolean shouldShowProcessVisit =
                !Boolean.TRUE.equals(latestVisit.getProcessed())
                        && hasCompletedMotherMentorServiceSections(latestVisit);

        manualProcessVisit.setVisibility(shouldShowProcessVisit ? View.VISIBLE : View.GONE);
        if (shouldShowProcessVisit) {
            manualProcessVisit.setText(R.string.mothermentor_complete_visit);
            manualProcessVisit.setOnClickListener(view -> completeSavedMotherVisit(latestVisit));
        }
    }

    void completeSavedMotherVisit(Visit visit) {
        if (manualVisitCompletionInProgress || isPartnerFollowUpClosed() || isServiceCardClosed()
                || isEarlierIitVisit(visit)) return;
        if (!isFollowUpProfile() && memberObject != null
                && isEarlierMotherServiceVisit(visit, motherServiceContext())) return;
        manualVisitCompletionInProgress = true;
        if (manualProcessVisit != null) manualProcessVisit.setEnabled(false);
        try {
            if (!isFollowUpProfile()) {
                MotherMentorMotherClosure preview = getSavedMotherClosurePreview(visit);
                Map<String, String> values = MotherMentorVisitCompletion.observationValues(
                        MotherMentorChildEidDao.json(visit).optJSONArray("obs"));
                boolean confirmedPositive = MotherMentorMotherClosureRepository.outcome(values)
                        == MotherMentorMotherClosure.VisitOutcome.CHILD_CONFIRMED_POSITIVE;
                if (preview.isClosed() && (!confirmedPositive
                        || MotherMentorMotherClosure.CHILD_CONFIRMED_POSITIVE.equals(preview.getStatus()))) {
                    MotherMentorMotherClosureDialog.show(this, preview,
                            () -> finalizeSavedMotherVisit(visit), this::resetManualVisitCompletion);
                    return;
                }
                if (confirmedPositive) {
                    MotherMentorChildEidClosureDialog.show(this, MotherMentorChildEidExit.E4, false, !preview.isClosed(),
                            () -> finalizeSavedMotherVisit(visit), this::resetManualVisitCompletion);
                    return;
                }
            } else if (getFollowUpType() == MotherMentorFollowUpType.MOTHER_IIT) {
                MotherMentorIitState preview = getSavedIitClosurePreview(visit);
                if (preview.requiresConfirmation()) {
                    MotherMentorIitClosureDialog.show(this, preview,
                            () -> finalizeSavedMotherVisit(visit), this::resetManualVisitCompletion);
                    return;
                }
            } else if (getFollowUpType() == MotherMentorFollowUpType.CHILD_EID) {
                MotherMentorChildEidExit exit = getSavedChildEidClosurePreview(visit);
                if (exit != null && exit.needsConfirmation()) {
                    String childId = memberObject.getBaseEntityId();
                    MotherMentorChildEidRepository.State child = loadChildEidState(childId);
                    boolean motherContinues = !TextUtils.isEmpty(child.getMotherId())
                            && MotherMentorMotherClosureRepository.hasOpenSibling(
                            ChwApplication.getInstance().getRepository().getReadableDatabase(), child.getMotherId(), childId);
                    MotherMentorChildEidClosureDialog.show(this, exit, child.isDirectEnrollment(), motherContinues,
                            () -> finalizeSavedMotherVisit(visit), this::resetManualVisitCompletion);
                    return;
                }
            }
            finalizeSavedMotherVisit(visit);
        } catch (Exception e) {
            resetManualVisitCompletion();
            Timber.e(e, "Unable to complete the saved mother visit");
        }
    }

    protected MotherMentorChildEidExit getSavedChildEidClosurePreview(Visit visit) throws Exception {
        SQLiteDatabase database = ChwApplication.getInstance().getRepository().getReadableDatabase();
        Map<String, String> values = MotherMentorChildEidResultEvent.isSplitVisit(visit)
                ? MotherMentorChildEidResultEvent.visitAnswers(database, visit)
                : MotherMentorVisitCompletion.observationValues(new JSONObject(visit.getJson()).optJSONArray("obs"));
        if (!MotherMentorChildEidStatusUtils.isSchema3(values)) return null;
        return MotherMentorChildEidRepository.previewExit(
                database, memberObject.getBaseEntityId(), visit.getVisitId(), values,
                MotherMentorMotherVisitDao.getServiceDate(visit));
    }

    protected MotherMentorMotherClosure getSavedMotherClosurePreview(Visit visit) throws Exception {
        Map<String, String> values = MotherMentorVisitCompletion.observationValues(
                new JSONObject(visit.getJson()).optJSONArray("obs"));
        return MotherMentorMotherClosureRepository.preview(
                ChwApplication.getInstance().getRepository().getReadableDatabase(),
                memberObject.getBaseEntityId(), visit.getVisitId(), values,
                MotherMentorMotherVisitDao.getServiceDate(visit));
    }

    protected MotherMentorIitState getSavedIitClosurePreview(Visit visit) throws Exception {
        Map<String, String> values = MotherMentorVisitCompletion.observationValues(
                new JSONObject(visit.getJson()).optJSONArray("obs"));
        return MotherMentorIitRepository.preview(
                ChwApplication.getInstance().getRepository().getReadableDatabase(),
                memberObject.getBaseEntityId(), visit.getVisitId(), values,
                MotherMentorMotherVisitDao.getServiceDate(visit));
    }

    protected void persistSavedMotherVisit(Visit visit) throws Exception {
        MotherMentorVisitsUtil.manualProcessVisit(visit);
    }

    private void finalizeSavedMotherVisit(Visit visit) {
        try {
            if (isPartnerFollowUpClosed() || isServiceCardClosed() || isEarlierIitVisit(visit)) return;
            persistSavedMotherVisit(visit);
            displayToast(org.smartregister.chw.mothermentor.R.string.mothermentor_visit_conducted);
            setupViews();
            refreshMedicalHistory(true);
        } catch (Exception e) {
            Timber.e(e, "Unable to complete the saved mother visit");
        } finally {
            resetManualVisitCompletion();
        }
    }

    private void resetManualVisitCompletion() {
        manualVisitCompletionInProgress = false;
        if (manualProcessVisit != null) manualProcessVisit.setEnabled(true);
    }

    private boolean hasCompletedMotherMentorServiceSections(Visit visit) {
        if (visit == null || TextUtils.isEmpty(visit.getJson())) {
            return false;
        }

        try {
            JSONArray obsArray = new JSONObject(visit.getJson()).optJSONArray("obs");
            if (obsArray == null) return false;
            if (!isFollowUpProfile()) return MotherMentorVisitCompletion.isComplete(obsArray);
            Map<String, String> values = getMotherMentorServiceValues(obsArray);
            if (getFollowUpType() == MotherMentorFollowUpType.PARTNER) {
                return MotherMentorPartnerFollowUpVisitUtils.isComplete(
                        values, MotherMentorFollowUpType.PARTNER.getEventType()
                                .equals(visit.getVisitType()));
            }
            if (getFollowUpType() == MotherMentorFollowUpType.CHILD_EID) {
                if (MotherMentorChildEidResultEvent.isSplitVisit(visit)) {
                    values = MotherMentorChildEidResultEvent.visitAnswers(
                            ChwApplication.getInstance().getRepository().getReadableDatabase(), visit);
                }
                if (MotherMentorChildEidStatusUtils.isSchema3(values)) {
                    MotherMentorMotherChildRepository.State clinical = getChildEidCompletionContext(visit);
                    return clinical != null && MotherMentorChildEidFollowUpVisitUtils.isComplete(values,
                            MotherMentorFollowUpType.CHILD_EID.getEventType().equals(visit.getVisitType()),
                            clinical.getChildDob(), MotherMentorMotherVisitDao.getServiceDate(visit),
                            clinical.getSamplingHistory());
                }
                return MotherMentorChildEidFollowUpVisitUtils.isComplete(
                        values, MotherMentorFollowUpType.CHILD_EID.getEventType()
                                .equals(visit.getVisitType()));
            }
            if (isIitProfile() && "2".equals(values.get(DBConstants.KEY.IIT_FOLLOW_UP_SCHEMA))) {
                return MotherMentorIitRepository.isComplete(values, loadIitState(visit.getVisitId()));
            }
            String status = values.get(FOLLOW_UP_STATUS);
            if (!TextUtils.isEmpty(status)) {
                if (!"found".equals(status)) return true;
                if (TextUtils.isEmpty(values.get(RETURNED_TO_FACILITY))) return false;
                if (TextUtils.isEmpty(values.get(SERVICE_INTERRUPTION_REASON))
                        || TextUtils.isEmpty(values.get(EXPECTED_FACILITY_VISIT_DATE))) return false;
                if (DBConstants.KEY.OTHER.equals(values.get(SERVICE_INTERRUPTION_REASON))
                        && TextUtils.isEmpty(values.get(SERVICE_INTERRUPTION_REASON_OTHER))) return false;
                return !"yes".equals(values.get(RETURNED_TO_FACILITY))
                        || !TextUtils.isEmpty(values.get(FACILITY_RETURN_DATE));
            }
            return getCompletedMotherMentorServiceFields(obsArray)
                    .containsAll(REQUIRED_MOTHER_MENTOR_SERVICE_FIELDS);
        } catch (Exception e) {
            Timber.e(e);
            return false;
        }
    }

    /** Clinical context ends before the saved visit, so later tests cannot complete an older visit. */
    protected MotherMentorMotherChildRepository.State getChildEidCompletionContext(Visit visit) {
        if (visit == null || memberObject == null
                || TextUtils.isEmpty(memberObject.getBaseEntityId())) return null;
        try {
            return MotherMentorChildEidRepository.getClinicalStateBeforeVisit(
                    ChwApplication.getInstance().getRepository().getReadableDatabase(),
                    memberObject.getBaseEntityId(), visit.getVisitId());
        } catch (Exception e) {
            Timber.e(e, "Unable to load Child EID clinical context for visit completion");
            return null;
        }
    }

    private Map<String, String> getMotherMentorServiceValues(JSONArray obsArray) {
        Map<String, String> valuesByField = new java.util.HashMap<>();
        for (int i = 0; i < obsArray.length(); i++) {
            JSONObject obs = obsArray.optJSONObject(i);
            if (obs == null) continue;
            JSONArray values = obs.optJSONArray("values");
            if (values != null && values.length() > 0) {
                valuesByField.put(
                        obs.optString("fieldCode").toLowerCase(Locale.US), values.optString(0));
            }
        }
        return valuesByField;
    }

    private Set<String> getCompletedMotherMentorServiceFields(JSONArray obsArray) {
        Set<String> completedFields = new HashSet<>();
        for (int i = 0; i < obsArray.length(); i++) {
            JSONObject obs = obsArray.optJSONObject(i);
            if (!hasRequiredFieldValue(obs)) {
                continue;
            }

            String fieldCode = obs.optString("fieldCode").toLowerCase(Locale.US);
            if (REQUIRED_MOTHER_MENTOR_SERVICE_FIELDS.contains(fieldCode)) {
                completedFields.add(fieldCode);
            }
        }
        return completedFields;
    }

    private boolean hasRequiredFieldValue(JSONObject obs) {
        if (obs == null) {
            return false;
        }

        JSONArray values = obs.optJSONArray("values");
        return values != null && values.length() > 0 && !TextUtils.isEmpty(values.optString(0));
    }

    @Override
    public void openFollowupVisit() {
        if (isServiceCardClosed()) return;
        if (isFollowUpProfile()) {
            openRecordClientVisit();
        } else {
            startForm(Constants.FORMS.MOTHERMENTOR_FOLLOWUP_VISIT);
        }
    }

    @Override
    public void openRecordTbContactVisit() {
        if (isPartnerFollowUpClosed() || isClientDeceased() || isServiceCardClosed()) return;
        MotherMentorVisitActivity.startMotherMentorVisitActivity(
                this, memberObject.getBaseEntityId(), false);
    }

    @Override
    public void openClientObservationResults() {
        openObservationResults();
    }

    @Override
    public void observationResults() {
        openObservationResults();
    }

    @Override
    public void openTbContactFollowUpVisit() {
        if (isServiceCardClosed()) return;
        startForm(Constants.FORMS.MOTHERMENTOR_FOLLOWUP_VISIT);
    }

    @Override
    public void openRecordClientVisit() {
        if (isPartnerFollowUpClosed() || isClientDeceased() || isServiceCardClosed()) return;
        if (isFollowUpProfile()) {
            // A stale profile must re-read the saved visits before opening another follow-up.
            if (hasCompletedFollowUpVisitToday()) {
                setupButtons();
                return;
            }
            if (getFollowUpType() == MotherMentorFollowUpType.PARTNER
                    || getFollowUpType() == MotherMentorFollowUpType.CHILD_EID) {
                if (isVisitOnProgress(getServiceVisit())) {
                    continueService();
                    return;
                }
            }
            if (isChildEidProfile() && pendingChildEidResult(memberObject.getBaseEntityId()) != null) {
                setupButtons();
                return;
            }
            MotherMentorVisitActivity.startMotherMentorFollowUpVisitActivity(
                    this, memberObject.getBaseEntityId(), false, getFollowUpType());
        } else {
            // Re-read persisted visits so a stale profile cannot start a second visit today.
            if (hasCompletedServiceVisitToday()) {
                setupButtons();
                return;
            }
            if (isVisitOnProgress(getServiceVisit())) {
                continueService();
                return;
            }
            MotherMentorVisitActivity.startMotherMentorVisitActivity(
                    this, memberObject.getBaseEntityId(), false);
        }
    }

    @Override
    public void refreshMedicalHistory(boolean hasHistory) {
        int visitCount = getMotherMentorVisitHistoryCount();
        if (visitCount > 0 || isIitProfile() && loadIitState(null).isClosed() || isClientDeceased()) {
            rlLastVisit.setVisibility(View.VISIBLE);
            view_last_visit_row.setVisibility(View.VISIBLE);
            findViewById(R.id.view_notification_and_referral_row).setVisibility(View.VISIBLE);
            TextView history = findViewById(org.smartregister.chw.mothermentor.R.id.ivViewHistoryArrow);
            history.setText(getString(R.string.mothermentor_view_visit_history, visitCount));
            if (isChildEidProfile()) {
                history.setTextColor(getResources().getColor(org.smartregister.chw.mothermentor.R.color.mama_kinara_text));
            }
            rlLastVisit.setOnClickListener(view -> openMedicalHistory());
            ivViewHistoryArrow.setOnClickListener(view -> openMedicalHistory());
        } else {
            rlLastVisit.setVisibility(View.GONE);
            view_last_visit_row.setVisibility(View.GONE);
        }
    }

    @Override
    public void openMedicalHistory() {
        MotherMentorMedicalHistoryActivity.startMe(
                this, memberObject, isFollowUpProfile() ? getFollowUpType() : null);
    }

    private int getMotherMentorVisitHistoryCount() {
        try {
            if (isFollowUpProfile()) {
                return MotherMentorFollowUpVisitUtils.getVisits(
                                memberObject.getBaseEntityId(), getFollowUpType())
                        .size();
            }
            return VisitUtils.getVisitsOnly(
                                    memberObject.getBaseEntityId(),
                                    Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES)
                            .size()
                    + VisitUtils.getVisitsOnly(
                                    memberObject.getBaseEntityId(),
                                    Constants.EVENT_TYPE.MOTHERMENTOR_CONTACT_VISIT)
                            .size();
        } catch (Exception e) {
            Timber.e(e);
            return 0;
        }
    }

    @Override
    public void startServiceForm() {
        openRecordClientVisit();
    }

    @Override
    public void continueService() {
        if (isPartnerFollowUpClosed() || isClientDeceased() || isServiceCardClosed()) return;
        if (isFollowUpProfile()) {
            if (isIitProfile() && getServiceVisit() == null) return;
            MotherMentorVisitActivity.startMotherMentorFollowUpVisitActivity(
                    this, memberObject.getBaseEntityId(), true, getFollowUpType());
        } else {
            MotherMentorVisitActivity.startMotherMentorVisitActivity(
                    this, memberObject.getBaseEntityId(), true);
        }
    }

    @Override
    public void continueContactVisit() {
        if (isPartnerFollowUpClosed() || isClientDeceased() || isServiceCardClosed()) return;
        MotherMentorVisitActivity.startMotherMentorVisitActivity(
                this, memberObject.getBaseEntityId(), true);
    }

    @Override
    public void openObservationResults() {
        startForm(Constants.FORMS.OBSERVATION_RESULTS);
    }

    @Override
    public void startFormActivity(JSONObject jsonForm) {
        startActivityForResult(
                MotherMentorFormWizardUtils.getFormIntent(this, jsonForm),
                JsonFormUtils.REQUEST_CODE_GET_JSON);
    }

    private void startForm(String formName) {
        if (isPartnerFollowUpClosed() || isClientDeceased()) return;
        try {
            JSONObject form = FormUtils.getFormUtils().getFormJson(formName);
            if (Constants.FORMS.MOTHERMENTOR_FOLLOWUP_VISIT.equals(formName)) {
                LocalDate today = LocalDate.now();
                MotherMentorDeceasedVisitUtils.setDateBounds(this, form, DBConstants.KEY.MOTHERMENTOR_DEATH_DATE,
                        MotherMentorDeceasedVisitUtils.earliestDeathDate(
                                memberObject.getBaseEntityId(), memberObject.getDob(), null, today), today);
            }
            form.put(
                    org.smartregister.util.JsonFormUtils.ENTITY_ID, memberObject.getBaseEntityId());
            startFormActivity(form);
        } catch (Exception e) {
            Timber.e(e);
        }
    }

    private void startSecondaryEnrollment(String formName) {
        if (isServiceCardClosed()) return;
        MotherMentorRegisterActivity.startRegistration(
                this,
                memberObject.getBaseEntityId(),
                memberObject.getFamilyBaseEntityId(),
                memberObject.getGender(),
                memberObject.getAge(),
                formName);
    }

    @Override
    public void startHivstRegistration() {
        // HIV self-test registration is not supported from the Mother Mentor profile.
    }
}
