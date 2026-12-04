package org.smartregister.chw.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.joda.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.R;
import org.smartregister.chw.core.application.CoreChwApplication;
import org.smartregister.chw.mothermentor.domain.MemberObject;
import org.smartregister.chw.mothermentor.domain.Visit;
import org.smartregister.chw.mothermentor.repository.MotherMentorChildEidResultEvent;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherResultEvent.Answers;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherResultEvent.Entry;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherResultEvent.PendingTest;
import org.smartregister.chw.mothermentor.util.MotherMentorHeiSchedule.Stage;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.mothermentor.util.VisitUtils;
import org.smartregister.repository.Repository;
import org.smartregister.util.LangUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "sw")
public class MotherMentorMamaResultsUiTest {
    @Test
    public void childProfileCountsStandaloneArtHistoryWhenThereAreNoFollowUps() {
        String child = "synthetic-child";
        MotherMentorFollowUpType type = MotherMentorFollowUpType.CHILD_EID;
        Intent intent = new Intent().putExtra(MotherMentorProfileActivity.EXTRA_FOLLOW_UP_PROFILE, true)
                .putExtra(MotherMentorFollowUpType.EXTRA_FOLLOW_UP_TYPE, type.getValue());
        MotherMentorProfileActivity profile = Robolectric.buildActivity(MotherMentorProfileActivity.class, intent).get();
        MemberObject member = mock(MemberObject.class);
        when(member.getBaseEntityId()).thenReturn(child);
        ReflectionHelpers.setField(profile, "memberObject", member);
        CoreChwApplication application = mock(CoreChwApplication.class);
        Repository repository = mock(Repository.class);
        net.zetetic.database.sqlcipher.SQLiteDatabase database = mock(net.zetetic.database.sqlcipher.SQLiteDatabase.class);
        when(application.getRepository()).thenReturn(repository);
        when(repository.getReadableDatabase()).thenReturn(database);
        try (MockedStatic<CoreChwApplication> applications = Mockito.mockStatic(CoreChwApplication.class);
                MockedStatic<VisitUtils> visits = Mockito.mockStatic(VisitUtils.class);
                MockedStatic<MotherMentorChildEidResultEvent> results =
                        Mockito.mockStatic(MotherMentorChildEidResultEvent.class)) {
            applications.when(CoreChwApplication::getInstance).thenReturn(application);
            visits.when(() -> VisitUtils.getVisitsOnly(child, type.getEventType())).thenReturn(Collections.emptyList());
            results.when(() -> MotherMentorChildEidResultEvent.unlinkedResultHistory(database, child, LocalDate.now()))
                    .thenReturn(Collections.emptyList(), Collections.singletonList(new Visit()));
            assertEquals(Integer.valueOf(0),
                    ReflectionHelpers.<Integer>callInstanceMethod(profile, "getMotherMentorVisitHistoryCount"));
            assertEquals(Integer.valueOf(1),
                    ReflectionHelpers.<Integer>callInstanceMethod(profile, "getMotherMentorVisitHistoryCount"));
        }
    }

    @Test
    public void profileAndResultListKeepOldPendingResultsActionableWithoutAWarning() {
        LangUtils.saveLanguage(RuntimeEnvironment.getApplication(), "sw");
        LocalDate today = LocalDate.now();
        Entry birth = entry(Stage.AT_BIRTH, today.minusDays(30), false);
        Entry routine = entry(Stage.SIX_WEEKS, today.minusDays(14), false);
        Entry savedBirth = entry(Stage.AT_BIRTH, today.minusDays(30), true);
        List<Entry> initial = Arrays.asList(birth, routine);
        List<Entry> afterSave = Arrays.asList(savedBirth, routine);

        MotherMentorProfileActivity profile = Robolectric.buildActivity(MotherMentorProfileActivity.class).get();
        MotherMentorMotherResultUi profileUi = new MotherMentorMotherResultUi(profile);
        LinearLayout profileRow = new LinearLayout(profile);
        TextView profileTitle = addLabel(profileRow,
                org.smartregister.chw.mothermentor.R.id.mothermentor_mother_test_results_title);
        TextView profileSubtitle = addLabel(profileRow,
                org.smartregister.chw.mothermentor.R.id.mothermentor_mother_test_results_subtitle);
        bind(profileUi, profileRow, initial);
        assertEquals("Majibu ya Vipimo", profileTitle.getText().toString());
        assertFalse(profileSubtitle.getText().toString().contains("Majibu yamechelewa"));
        assertFalse(profileSubtitle.getText().toString().contains("Wiki 6"));
        bind(profileUi, profileRow, afterSave);
        assertFalse(profileSubtitle.getText().toString().contains("Majibu yamechelewa"));
        bind(profileUi, profileRow, Collections.singletonList(routine));
        assertEquals("Majibu ya Kipimo", profileTitle.getText().toString());
        bind(profileUi, profileRow, Collections.emptyList());
        assertEquals(View.GONE, profileRow.getVisibility());

        Activity host = Robolectric.buildActivity(Activity.class).setup().get();
        View root = host.getLayoutInflater().inflate(R.layout.activity_mothermentor_test_results, null);
        MotherMentorTestResultsActivity results = spy(Robolectric.buildActivity(MotherMentorTestResultsActivity.class).get());
        doAnswer(call -> root.findViewById(call.getArgument(0))).when(results).findViewById(anyInt());
        LinearLayout content = root.findViewById(R.id.mama_results_content);
        ReflectionHelpers.setField(results, "content", content);
        render(results, initial);
        TextView heading = root.findViewById(R.id.mama_results_heading);
        assertEquals("Majibu ya Vipimo", heading.getText().toString());
        assertEquals(View.GONE, note(content, 0).getVisibility());
        TextView pending = content.getChildAt(0).findViewById(R.id.mama_results_summary);
        assertTrue(pending.getText().toString().contains(results.getString(R.string.mama_results_pending)));
        TextView action = content.getChildAt(0).findViewById(R.id.mama_results_action);
        assertEquals(results.getString(R.string.mama_results_record), action.getText().toString());
        assertTrue(action.hasOnClickListeners());
        assertEquals(View.GONE, note(content, 1).getVisibility());
        render(results, afterSave);
        assertEquals(results.getString(R.string.mama_results_edit_today), note(content, 0).getText().toString());
        assertEquals(View.GONE, note(content, 1).getVisibility());
        render(results, Collections.singletonList(routine));
        assertEquals("Majibu ya Kipimo", heading.getText().toString());
        render(results, Collections.emptyList());
        assertEquals(results.getString(R.string.mama_results_no_entries),
                ((TextView) content.getChildAt(0)).getText().toString());
    }

    private static Entry entry(Stage stage, LocalDate date, boolean recorded) {
        Entry entry = mock(Entry.class);
        PendingTest sample = mock(PendingTest.class);
        when(sample.getStage()).thenReturn(stage);
        when(sample.getTestDate()).thenReturn(date);
        when(entry.getSample()).thenReturn(sample);
        when(entry.isRecorded()).thenReturn(recorded);
        if (recorded) when(entry.getAnswers()).thenReturn(new Answers("negative", date, "", ""));
        return entry;
    }

    private static TextView addLabel(LinearLayout row, int id) {
        TextView label = new TextView(row.getContext());
        label.setId(id);
        row.addView(label);
        return label;
    }

    private static void bind(MotherMentorMotherResultUi ui, View row, List<Entry> entries) {
        ReflectionHelpers.callInstanceMethod(ui, "bind",
                ReflectionHelpers.ClassParameter.from(View.class, row),
                ReflectionHelpers.ClassParameter.from(String.class, "synthetic-mother"),
                ReflectionHelpers.ClassParameter.from(List.class, entries));
    }

    private static void render(MotherMentorTestResultsActivity activity, List<Entry> entries) {
        ReflectionHelpers.callInstanceMethod(activity, "renderList",
                ReflectionHelpers.ClassParameter.from(List.class, entries));
    }

    private static TextView note(LinearLayout content, int row) {
        return content.getChildAt(row).findViewById(R.id.mama_results_note);
    }
}
