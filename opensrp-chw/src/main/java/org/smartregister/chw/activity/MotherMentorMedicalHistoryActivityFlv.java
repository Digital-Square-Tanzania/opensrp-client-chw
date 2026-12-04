package org.smartregister.chw.activity;

import static org.smartregister.chw.mothermentor.util.MotherMentorHeiSchedule.parseDate;
import static org.smartregister.chw.mothermentor.util.MotherMentorMotherPregnancyUtils.displayDate;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.BulletSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.apache.commons.lang3.StringUtils;
import org.joda.time.DateTime;
import org.joda.time.Days;
import org.joda.time.LocalDate;
import org.smartregister.chw.R;
import org.smartregister.chw.anc.domain.Visit;
import org.smartregister.chw.application.ChwApplication;
import org.smartregister.chw.mothermentor.repository.MotherMentorPartnerClosureRepository;
import org.smartregister.chw.mothermentor.dao.MotherMentorPartnerFollowUpDao;
import org.smartregister.chw.mothermentor.util.MotherMentorVisitCompletion;
import org.json.JSONObject;
import org.json.JSONException;
import org.smartregister.chw.core.activity.DefaultAncMedicalHistoryActivityFlv;
import org.smartregister.chw.mothermentor.repository.MotherMentorChildEidRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorChildEidResultEvent;
import org.smartregister.chw.mothermentor.repository.MotherMentorHouseholdClosureRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorIitRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherChildRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherClosureRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherResultEvent;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherResultEvent.Entry;
import org.smartregister.chw.mothermentor.dao.MotherMentorChildEidDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorMotherVisitDao;
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.mothermentor.util.DBConstants;
import org.smartregister.chw.mothermentor.util.MotherMentorDeceasedVisitUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidLabels;
import org.smartregister.chw.mothermentor.util.MotherMentorIitState;
import org.smartregister.chw.mothermentor.util.MotherMentorIitText;
import org.smartregister.chw.util.MotherMentorHistoryMapper.Row;
import org.smartregister.chw.util.MotherMentorHistoryMapper;

import java.text.MessageFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

public class MotherMentorMedicalHistoryActivityFlv extends DefaultAncMedicalHistoryActivityFlv {
    private final StyleSpan boldSpan = new StyleSpan(Typeface.BOLD);
    private final MotherMentorFollowUpType followUpType;
    private final String baseEntityId;
    private boolean followUpClosed;
    private String childEidWeaningVisitId;

    public MotherMentorMedicalHistoryActivityFlv() {
        this(null);
    }

    public MotherMentorMedicalHistoryActivityFlv(MotherMentorFollowUpType followUpType) {
        this(followUpType, null);
    }

    public MotherMentorMedicalHistoryActivityFlv(MotherMentorFollowUpType followUpType,
            String baseEntityId) {
        this.followUpType = followUpType;
        this.baseEntityId = baseEntityId;
    }

    @Override
    protected void processAncCard(String hasCard, Context context) {
        linearLayoutAncCard.setVisibility(View.GONE);
    }

    @Override
    protected void processHealthFacilityVisit(
            List<Map<String, String>> hfVisits, Context context) {
        // Mother Mentor history is rendered from the visit action details below.
    }

    @Override
    public void processViewData(List<Visit> visits, Context context) {
        MotherMentorIitState closure = iitState();
        MotherMentorChildEidRepository.State childEid = childEidState();
        followUpClosed = closure.isClosed() || isChildEidClosed(childEid);
        Date deathDate = StringUtils.isBlank(baseEntityId) ? null
                : MotherMentorDao.getClientDeathDate(baseEntityId);
        if (deathDate != null) {
            String summary = context.getString(R.string.mothermentor_death_date_value,
                    displayDate(LocalDate.fromDateFields(deathDate)));
            LocalDate closed = MotherMentorDao.getDeathRecordedOn(baseEntityId);
            if (closed != null) summary += "\n" + context.getString(R.string.mothermentor_death_closed_on, displayDate(closed));
            showClosureSummary(context, summary);
        }
        childEidWeaningVisitId = childEid == null ? null
                : childEid.getClinicalState().getChildEidWeaningVisitId();
        if (visits == null || visits.isEmpty()) {
            processVisit(Collections.emptyList(), context, Collections.emptyList());
            showIitClosure(context, closure);
            showChildEidClosure(context, childEid);
            return;
        }

        int lastVisit = lastServiceVisit(visits);
        MotherMentorHistoryMapper mapper = new MotherMentorHistoryMapper(context);
        List<List<Row>> visitDetails = new ArrayList<>();
        int visitNumber = 0;
        for (Visit visit : visits) {
            List<Row> rows = new ArrayList<>(mapper.map(visit));
            if (!isStandaloneEidResult(visit)) {
                rows.add(new Row(DBConstants.KEY.VISIT_NUMBER,
                        context.getString(R.string.mothermentor_history_visit_number),
                        Collections.singletonList(String.valueOf(++visitNumber)), false));
                rows.add(new Row("visit_completion_state",
                        context.getString(R.string.mothermentor_history_visit_completion_state),
                        Collections.singletonList(context.getString(Boolean.TRUE.equals(visit.getProcessed())
                                ? R.string.mothermentor_history_completed : R.string.mothermentor_history_saved)), false));
            }
            visitDetails.add(rows);
        }
        if (lastVisit >= 0) {
            int days = Days.daysBetween(new DateTime(visits.get(lastVisit).getDate()), new DateTime()).getDays();
            processLastVisit(days, context);
        }
        processVisit(visitDetails, context, visits);
        showIitClosure(context, closure);
        showChildEidClosure(context, childEid);
    }

    private MotherMentorIitState iitState() {
        if (followUpType != MotherMentorFollowUpType.MOTHER_IIT || StringUtils.isBlank(baseEntityId)) {
            return MotherMentorIitState.active();
        }
        return MotherMentorIitRepository.getState(
                ChwApplication.getInstance().getRepository().getReadableDatabase(), baseEntityId, null);
    }

    private MotherMentorChildEidRepository.State childEidState() {
        if (followUpType != MotherMentorFollowUpType.CHILD_EID || StringUtils.isBlank(baseEntityId)) {
            return null;
        }
        return MotherMentorChildEidRepository.getState(
                ChwApplication.getInstance().getRepository().getReadableDatabase(), baseEntityId, null);
    }

    private boolean isChildEidClosed(MotherMentorChildEidRepository.State childEid) {
        return childEid != null && childEid.isClosed();
    }

    private void showIitClosure(Context context, MotherMentorIitState closure) {
        if (!closure.isClosed()) return;
        int reasonLabel = org.smartregister.chw.mothermentor.R.string.mothermentor_iit_closure_reason;
        int dateLabel = org.smartregister.chw.mothermentor.R.string.mothermentor_iit_closure_date;
        String summary = context.getString(reasonLabel) + "\n"
                + MotherMentorIitText.reason(context, closure.getStatus());
        String closedDate = displayDate(parseDate(closure.getClosedDate()));
        if (!closedDate.isEmpty()) {
            summary += "\n" + context.getString(dateLabel) + "\n" + closedDate;
        }
        if (StringUtils.isNotBlank(closure.getNewFacility())) {
            summary += "\n" + closure.getNewFacility();
        }
        showClosureSummary(context, summary);
    }

    private void showChildEidClosure(Context context, MotherMentorChildEidRepository.State childEid) {
        if (!isChildEidClosed(childEid)) return;
        String reason = MotherMentorChildEidLabels.closedReason(context, childEid.getClosedStatus());
        String closedDate = displayDate(parseDate(childEid.getClosedDate()));
        String summary = StringUtils.isBlank(closedDate) ? reason : context.getString(
                org.smartregister.chw.mothermentor.R.string.mothermentor_eid_closed_on, reason, closedDate);
        showClosureSummary(context, summary);
    }

    private void showClosureSummary(Context context, String summary) {
        TextView closureDetails = new TextView(context);
        closureDetails.setText(summary);
        linearLayoutHealthFacilityVisit.setVisibility(View.VISIBLE);
        linearLayoutHealthFacilityVisitDetails.addView(closureDetails, 0);
    }

    private void processLastVisit(int days, Context context) {
        linearLayoutLastVisit.setVisibility(View.VISIBLE);
        if (days < 1) {
            customFontTextViewLastVisit.setText(
                    org.smartregister.chw.core.R.string.less_than_twenty_four);
        } else {
            customFontTextViewLastVisit.setText(StringUtils.capitalize(MessageFormat.format(
                    context.getString(org.smartregister.chw.core.R.string.days_ago),
                    String.valueOf(days))));
        }
    }

    private static boolean isStandaloneEidResult(Visit visit) {
        return MotherMentorChildEidResultEvent.EVENT_TYPE.equals(visit.getVisitType());
    }

    private static int lastServiceVisit(List<Visit> visits) {
        int index = visits.size() - 1;
        while (index >= 0 && isStandaloneEidResult(visits.get(index))) index--;
        return index;
    }

    protected void processVisit(List<List<Row>> history, Context context, List<Visit> visits) {
        List<Entry> results = new ArrayList<>(motherResultHistory());
        if (history.isEmpty() && results.isEmpty()) return;
        results.sort(Comparator.comparingLong(Entry::getRecordedAt));
        LocalDate today = LocalDate.now();
        SimpleDateFormat dateFormat =
                new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault());
        linearLayoutHealthFacilityVisit.setVisibility(View.VISIBLE);
        int nextResult = 0;
        int lastVisit = lastServiceVisit(visits);
        for (int i = 0; i < history.size(); i++) {
            List<Row> rows = history.get(i);
            Visit visit = visits.get(i);
            while (nextResult < results.size() && results.get(nextResult).getRecordedAt() <= visit.getDate().getTime()) {
                addResultHistoryRow(context, results.get(nextResult++), today);
            }
            View view = inflater.inflate(R.layout.medical_history_visit, null);
            view.findViewById(R.id.title).setVisibility(View.GONE);
            TextView service = view.findViewById(R.id.type_of_service);
            LinearLayout details = view.findViewById(R.id.visit_details_layout);
            TextView edit = view.findViewById(R.id.textview_edit);
            boolean legacyFollowUp = followUpType != null
                    && Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES.equals(visit.getVisitType());
            boolean closingMotherVisit = i == lastVisit && canEditClosingMotherVisit(visit);
            boolean closingDeathVisit = i == lastVisit && canEditDeathVisit(visit, today);
            boolean closingFollowUp = i == lastVisit && canEditClosingFollowUp(visit);
            boolean recordedWeaning = childEidWeaningVisitId != null
                    && childEidWeaningVisitId.equals(visit.getVisitId());
            if (isMotherVisit(visit)) edit.setText(R.string.mama_results_edit_visit);
            edit.setVisibility(
                    closingDeathVisit || (i == lastVisit || recordedWeaning)
                            && !isStandaloneEidResult(visit) && !legacyFollowUp
                            && !isReadOnlyLegacyHousehold(visit)
                            && !isHouseholdReadOnly(visit)
                            && (closingFollowUp || !isPartnerClosed(visit) && !followUpClosed)
                            && (closingMotherVisit || !isMotherCardClosed(visit))
                            && !isEarlierMotherEnrollment(visit) && !isEarlierSiblingClosingVisit(visit)
                            && !isEarlierIitEnrollment(visit)
                            ? View.VISIBLE : View.GONE);
            edit.setOnClickListener(ignored -> editVisit((Activity) context, visit));
            service.setText(String.format("%s - %s", getVisitType(context, visit.getVisitType()),
                    dateFormat.format(visit.getDate())));
            for (Row row : rows) {
                if (row.getValues().isEmpty()) continue;
                TextView text = new TextView(context);
                text.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
                int padding = (int) (10 * context.getResources().getDisplayMetrics().density + 0.5f);
                text.setPadding(padding, 0, 0, 0);
                text.setTag(row.getKey());
                SpannableStringBuilder content = new SpannableStringBuilder();
                content.append(row.getLabel(), boldSpan, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        .append("\n");
                for (String value : row.getValues()) {
                    if (row.isMultiValue()) {
                        content.append(value + "\n", new BulletSpan(10),
                                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                    } else {
                        content.append(value).append("\n");
                    }
                }
                text.setText(content);
                details.addView(text);
            }
            linearLayoutHealthFacilityVisitDetails.addView(view, 0);
        }
        while (nextResult < results.size()) {
            addResultHistoryRow(context, results.get(nextResult++), today);
        }
    }

    List<Entry> motherResultHistory() {
        if (followUpType != null || StringUtils.isBlank(baseEntityId)) return Collections.emptyList();
        return MotherMentorMotherResultEvent.history(
                ChwApplication.getInstance().getRepository().getReadableDatabase(), baseEntityId, LocalDate.now());
    }

    private void addResultHistoryRow(Context context, Entry entry, LocalDate today) {
        View view = inflater.inflate(R.layout.medical_history_visit, linearLayoutHealthFacilityVisitDetails, false);
        view.findViewById(R.id.title).setVisibility(View.GONE);
        TextView service = view.findViewById(R.id.type_of_service);
        service.setText(context.getString(R.string.mama_results_history_entry,
                MotherMentorTestResultsActivity.testLabel(context, entry.getSample()),
                MotherMentorTestResultsActivity.answerLabel(context, entry.getAnswers().getResult())));
        LinearLayout details = view.findViewById(R.id.visit_details_layout);
        TextView summary = new TextView(context);
        int padding = (int) (20 * context.getResources().getDisplayMetrics().density + 0.5f);
        summary.setPaddingRelative(padding, 0, padding, 0);
        String text = resultDate(context, R.string.mama_results_date, entry.getSample().getTestDate());
        if (entry.getAnswers().getReceivedDate() != null) {
            text += "\n" + resultDate(context, R.string.mama_results_received, entry.getAnswers().getReceivedDate());
        }
        String art = entry.getAnswers().getArtAnswer();
        if (!art.isEmpty()) {
            text += "\n" + context.getString(R.string.mama_results_field_value,
                    context.getString(org.smartregister.chw.mothermentor.R.string.mothermentor_child_art_started),
                    context.getString(org.smartregister.chw.mothermentor.util.MotherMentorChildArt.answerLabel(art)));
        }
        text += "\n" + resultDate(context, R.string.mama_results_recorded, entry.getRecordedDate());
        if (entry.isCorrected()) text += "\n" + context.getString(R.string.mama_results_edited);
        summary.setText(text);
        details.addView(summary);
        TextView edit = view.findViewById(R.id.textview_edit);
        if (today.equals(entry.getRecordedDate())) {
            edit.setText(R.string.mama_results_edit);
            edit.setVisibility(View.VISIBLE);
            edit.setOnClickListener(ignored -> MotherMentorTestResultsActivity.editFromHistory(
                    (Activity) context, baseEntityId, entry.getId()));
        }
        linearLayoutHealthFacilityVisitDetails.addView(view, 0);
    }

    private String resultDate(Context context, int label, LocalDate date) {
        return context.getString(R.string.mama_results_field_value, context.getString(label),
                MotherMentorTestResultsActivity.dateLabel(date));
    }

    private void editVisit(Activity activity, Visit visit) {
        boolean motherClosed = isMotherCardClosed(visit);
        boolean closingDeathVisit = canEditDeathVisit(visit, LocalDate.now());
        boolean closingFollowUp = canEditClosingFollowUp(visit);
        if (StringUtils.isBlank(visit.getBaseEntityId())
                || !closingDeathVisit && (isReadOnlyLegacyHousehold(visit)
                || isHouseholdReadOnly(visit)
                || (!closingFollowUp && (isPartnerClosed(visit) || iitState().isClosed()
                        || isChildEidClosed(childEidState())))
                || (motherClosed && !canEditClosingMotherVisit(visit))
                || isEarlierMotherEnrollment(visit) || isEarlierSiblingClosingVisit(visit)
                || isEarlierIitEnrollment(visit))) return;
        if (closingDeathVisit) {
            MotherMentorVisitActivity.editFromHistory(activity, visit.getBaseEntityId(), visit.getVisitId(), followUpType);
            return;
        }
        if (isMotherVisit(visit)) {
            if (!motherClosed) activity.finish();
            MotherMentorVisitActivity.editFromHistory(activity, visit.getBaseEntityId(), visit.getVisitId(), null);
            return;
        }
        activity.finish();
        if (MotherMentorFollowUpType.CHILD_EID.getEventType().equals(visit.getVisitType())) {
            MotherMentorVisitActivity.editFromHistory(activity, visit.getBaseEntityId(), visit.getVisitId(),
                    MotherMentorFollowUpType.CHILD_EID);
        } else if (MotherMentorHistoryMapper.isHouseholdVisit(visit)) {
            MotherMentorHouseholdVisitActivity.startMotherMentorHouseholdVisitActivity(
                    activity, visit.getBaseEntityId(), true);
        } else if (isFollowUpVisit(visit.getVisitType())) {
            MotherMentorFollowUpType type = MotherMentorFollowUpType.MOTHER_IIT;
            for (MotherMentorFollowUpType candidate : MotherMentorFollowUpType.values()) {
                if (candidate.getEventType().equals(visit.getVisitType())) type = candidate;
            }
            if (closingFollowUp && type != MotherMentorFollowUpType.PARTNER) {
                MotherMentorVisitActivity.editFromHistory(activity, visit.getBaseEntityId(), visit.getVisitId(), type);
            } else {
                MotherMentorVisitActivity.startMotherMentorFollowUpVisitActivity(
                        activity, visit.getBaseEntityId(), true, type);
            }
        } else {
            MotherMentorVisitActivity.startMotherMentorVisitActivity(
                    activity, visit.getBaseEntityId(), true);
        }
    }

    private boolean isReadOnlyLegacyHousehold(Visit visit) {
        return Boolean.TRUE.equals(visit.getProcessed())
                && MotherMentorHistoryMapper.isLegacyHouseholdVisit(visit);
    }

    private boolean isMotherVisit(Visit visit) {
        return followUpType == null && Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES.equals(visit.getVisitType())
                && !MotherMentorHistoryMapper.isHouseholdVisit(visit) && StringUtils.isNotBlank(visit.getBaseEntityId());
    }

    private boolean canEditDeathVisit(Visit visit, LocalDate today) {
        if (!Boolean.TRUE.equals(visit.getProcessed())) return false;
        net.zetetic.database.sqlcipher.SQLiteDatabase db =
                ChwApplication.getInstance().getRepository().getReadableDatabase();
        return MotherMentorDeceasedVisitUtils.isSameDayDeathVisit(
                MotherMentorChildEidDao.findVisit(db, visit.getVisitId()), today);
    }

    private boolean canEditClosingMotherVisit(Visit visit) {
        if (!isMotherVisit(visit)) return false;
        net.zetetic.database.sqlcipher.SQLiteDatabase db =
                ChwApplication.getInstance().getRepository().getReadableDatabase();
        return MotherMentorMotherClosureRepository.isSameDayClosingVisit(
                db, MotherMentorChildEidDao.findVisit(db, visit.getVisitId()), LocalDate.now());
    }

    private boolean isEarlierSiblingClosingVisit(Visit visit) {
        if (!isMotherVisit(visit)) return false;
        net.zetetic.database.sqlcipher.SQLiteDatabase db =
                ChwApplication.getInstance().getRepository().getReadableDatabase();
        return MotherMentorMotherChildRepository.isEarlierSiblingClosingVisit(
                db, MotherMentorChildEidDao.findVisit(db, visit.getVisitId()), LocalDate.now());
    }

    private boolean isMotherCardClosed(Visit visit) {
        return isMotherVisit(visit) && MotherMentorMotherClosureRepository.isClosed(
                        ChwApplication.getInstance().getRepository().getReadableDatabase(),
                        visit.getBaseEntityId());
    }

    private boolean isEarlierMotherEnrollment(Visit visit) {
        if (!isMotherVisit(visit) || StringUtils.isBlank(visit.getJson())) return false;
        net.zetetic.database.sqlcipher.SQLiteDatabase db =
                ChwApplication.getInstance().getRepository().getReadableDatabase();
        return !MotherMentorMotherVisitDao.belongsToCurrentEnrollment(
                db, visit.getBaseEntityId(), visit.getJson());
    }

    private boolean isEarlierIitEnrollment(Visit visit) {
        return followUpType == MotherMentorFollowUpType.MOTHER_IIT
                && StringUtils.isNotBlank(baseEntityId)
                && !MotherMentorIitRepository.belongsToCurrentEnrollment(
                        ChwApplication.getInstance().getRepository().getReadableDatabase(),
                        baseEntityId, visit.getJson());
    }

    private boolean canEditClosingFollowUp(Visit visit) {
        if (followUpType == null || !followUpType.getEventType().equals(visit.getVisitType())) return false;
        net.zetetic.database.sqlcipher.SQLiteDatabase db =
                ChwApplication.getInstance().getRepository().getReadableDatabase();
        return MotherMentorVisitActivity.canEditClosingFollowUp(
                db, MotherMentorChildEidDao.findVisit(db, visit.getVisitId()), followUpType);
    }

    private boolean isHouseholdReadOnly(Visit visit) {
        if (!MotherMentorHistoryMapper.isHouseholdVisit(visit)) return false;
        net.zetetic.database.sqlcipher.SQLiteDatabase database =
                ChwApplication.getInstance().getRepository().getReadableDatabase();
        if (!MotherMentorHouseholdClosureRepository.belongsToCurrentEnrollment(
                database, visit.getBaseEntityId(), visit.getJson())) return true;
        return MotherMentorHouseholdClosureRepository.getState(database, visit.getBaseEntityId(), null).isClosed()
                && !MotherMentorHouseholdClosureRepository.isSameDayStrikeClosingVisit(
                        database, MotherMentorChildEidDao.findVisit(database, visit.getVisitId()), LocalDate.now());
    }

    private boolean isPartnerClosed(Visit visit) {
        boolean partner = MotherMentorFollowUpType.PARTNER.getEventType().equals(visit.getVisitType())
                || (followUpType == MotherMentorFollowUpType.PARTNER
                        && Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES.equals(visit.getVisitType()));
        if (!partner || StringUtils.isBlank(visit.getBaseEntityId())) return false;
        if (MotherMentorPartnerClosureRepository.getState(
                ChwApplication.getInstance().getRepository().getReadableDatabase(),
                visit.getBaseEntityId(), null).isClosed()) return true;
        String linkage = "legacy:" + visit.getBaseEntityId();
        try {
            String recorded = MotherMentorVisitCompletion.observationValues(
                    new JSONObject(StringUtils.defaultIfBlank(visit.getJson(), "{}"))
                            .optJSONArray("obs")).get(DBConstants.KEY.PARTNER_LINKAGE_ID);
            if (StringUtils.isNotBlank(recorded)) linkage = recorded;
        } catch (JSONException ignored) {
            // Legacy history can lack a raw event; retain its original legacy linkage.
        }
        MotherMentorPartnerFollowUpDao.Context current = MotherMentorPartnerFollowUpDao.getContext(
                visit.getBaseEntityId(), null, new Date());
        return current == null || !linkage.equals(current.getLinkageId());
    }

    private boolean isFollowUpVisit(String eventType) {
        for (MotherMentorFollowUpType type : MotherMentorFollowUpType.values()) {
            if (type.getEventType().equals(eventType)) return true;
        }
        return false;
    }

    private String getVisitType(Context context, String visitType) {
        if (MotherMentorChildEidResultEvent.EVENT_TYPE.equals(visitType)) {
            return context.getString(org.smartregister.chw.mothermentor.R.string.mothermentor_child_eid_hei_section);
        }
        if (MotherMentorFollowUpType.PARTNER.getEventType().equals(visitType)
                || (followUpType == MotherMentorFollowUpType.PARTNER
                        && Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES.equals(visitType))) {
            return context.getString(R.string.mothermentor_partner_visit_history_title);
        }
        if (Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES.equals(visitType)
                || Constants.EVENT_TYPE.MOTHERMENTOR_CONTACT_VISIT.equals(visitType)
                || isFollowUpVisit(visitType)) {
            return context.getString(R.string.mothermentor_visit_history_title);
        }
        return visitType;
    }
}
