package org.smartregister.chw.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import android.app.Application;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.smartregister.chw.anc.domain.Visit;
import org.smartregister.chw.anc.domain.VisitDetail;
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.mothermentor.util.MotherMentorDeliveryChildren;
import org.smartregister.chw.util.MotherMentorHistoryMapper.Row;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MamaKadiChildFeedingHistoryTest {
    private static final String FEEDING_TYPE = "mama_child_feeding_type";
    private static final String FEEDS = "other_food_child_feeds";
    private static final String SPECIFY = "other_food_child_feeds_specify";

    @Test
    @Config(qualifiers = "en")
    public void englishHistoryShowsEachChildsSavedFeedingAnswers() {
        assertHistory("Child", "Breast milk only", "Other feeds", "Other feeds given",
                "Water", "Other", "Specify");
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliHistoryShowsEachChildsSavedFeedingAnswers() {
        assertHistory("Mtoto wa", "Maziwa ya mama pekee", "Mbadala mwingine",
                "Aina za vyakula au vinywaji vingine anavyopewa mtoto", "Maji", "Kitu kingine", "Taja");
    }

    private void assertHistory(String childLabel, String only, String otherFeeds, String feedsLabel,
            String water, String other, String specifyLabel) {
        Visit visit = new Visit();
        visit.setVisitType(Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES);
        visit.setVisitDetails(new LinkedHashMap<>());
        answer(visit, "attendance_type", "repeat");
        answer(visit, key(1, FEEDING_TYPE), "breast_milk_only");
        answer(visit, key(1, FEEDS), "");
        answer(visit, key(2, FEEDING_TYPE), "other_feeds");
        answer(visit, key(2, FEEDS), "[\"chk_plain_water\",\"chk_something_else\"]");
        answer(visit, key(2, SPECIFY), "Synthetic feed, example");

        List<Row> rows = new MotherMentorHistoryMapper(RuntimeEnvironment.getApplication()).map(visit);
        assertEquals(Collections.singletonList(only), row(rows, key(1, FEEDING_TYPE)).getValues());
        assertEquals(Collections.singletonList(otherFeeds), row(rows, key(2, FEEDING_TYPE)).getValues());
        assertFalse(rows.stream().anyMatch(row -> key(1, FEEDS).equals(row.getKey()) || FEEDS.equals(row.getKey())));
        assertEquals(childLabel + " 2 · " + feedsLabel, row(rows, key(2, FEEDS)).getLabel());
        assertEquals(Arrays.asList(water, other), row(rows, key(2, FEEDS)).getValues());
        assertEquals(childLabel + " 2 · " + specifyLabel, row(rows, key(2, SPECIFY)).getLabel());
        assertEquals(Collections.singletonList("Synthetic feed, example"), row(rows, key(2, SPECIFY)).getValues());
    }

    private static String key(int number, String field) {
        return MotherMentorDeliveryChildren.observationKey(number, field);
    }

    private static void answer(Visit visit, String key, String value) {
        VisitDetail answer = new VisitDetail();
        answer.setDetails(value);
        visit.getVisitDetails().put(key, Collections.singletonList(answer));
    }

    private static Row row(List<Row> rows, String key) {
        return rows.stream().filter(row -> key.equals(row.getKey())).findFirst().orElseThrow(AssertionError::new);
    }
}
