package org.smartregister.chw.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;

import android.app.Application;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.smartregister.chw.anc.domain.Visit;
import org.smartregister.chw.anc.domain.VisitDetail;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.util.MotherMentorHistoryMapper.Row;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorMoveDestinationHistoryTest {
    @Test
    @Config(qualifiers = "en")
    public void englishHistoryUsesDistinctMoveAndTransferRows() {
        assertHistory("Area moved to (specify)", "Facility transferred to");
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliHistoryUsesDistinctMoveAndTransferRows() {
        assertHistory("Eneo alilohamia (Taja)", "Kituo alichohamia");
    }

    private void assertHistory(String areaLabel, String facilityLabel) {
        assertHistory(MotherMentorFollowUpType.MOTHER_IIT, IIT_FOLLOW_UP_SCHEMA, "2",
                IIT_NOT_FOUND_REASON, "moved_area", "moved_facility", IIT_KITUO_KIPYA,
                areaLabel, facilityLabel, true);
        assertHistory(MotherMentorFollowUpType.CHILD_EID, CHILD_EID_FOLLOW_UP_SCHEMA, "3",
                MTOTO_NOT_FOUND_REASON, "moved_area", "moved_facility", MTOTO_NEW_FACILITY,
                areaLabel, facilityLabel, true);
        assertHistory(MotherMentorFollowUpType.PARTNER, PARTNER_FOLLOW_UP_SCHEMA, "3",
                PARTNER_NOT_FOUND_REASON, "moved", "transferred_facility", PARTNER_TRANSFERRED_FACILITY,
                areaLabel, facilityLabel, false);
    }

    private void assertHistory(MotherMentorFollowUpType type, String schemaKey, String schema,
            String reasonKey, String move, String transfer, String facility,
            String areaLabel, String facilityLabel, boolean hasLegacyFacility) {
        Visit visit = new Visit();
        visit.setVisitType(type.getEventType());
        visit.setVisitDetails(new LinkedHashMap<>());
        answer(visit, schemaKey, schema);
        answer(visit, FOLLOW_UP_STATUS, "not_found");
        answer(visit, reasonKey, move);
        answer(visit, FOLLOW_UP_MOVED_AREA, "Test ward");
        MotherMentorHistoryMapper mapper = new MotherMentorHistoryMapper(RuntimeEnvironment.getApplication());
        List<Row> rows = mapper.map(visit);
        assertRow(rows, FOLLOW_UP_MOVED_AREA, areaLabel, "Test ward");
        assertFalse(rows.stream().anyMatch(row -> facility.equals(row.getKey())));

        visit.getVisitDetails().remove(FOLLOW_UP_MOVED_AREA);
        answer(visit, facility, "Test facility");
        if (hasLegacyFacility) {
            rows = mapper.map(visit);
            assertRow(rows, facility, facilityLabel, "Test facility");
            assertFalse(rows.stream().anyMatch(row -> FOLLOW_UP_MOVED_AREA.equals(row.getKey())));
        }

        answer(visit, reasonKey, transfer);
        rows = mapper.map(visit);
        assertRow(rows, facility, facilityLabel, "Test facility");
        assertFalse(rows.stream().anyMatch(row -> FOLLOW_UP_MOVED_AREA.equals(row.getKey())));
    }

    private void answer(Visit visit, String key, String value) {
        VisitDetail detail = new VisitDetail();
        detail.setVisitKey(key);
        detail.setDetails(value);
        visit.getVisitDetails().put(key, Collections.singletonList(detail));
    }

    private void assertRow(List<Row> rows, String key, String label, String value) {
        Row row = rows.stream().filter(item -> key.equals(item.getKey())).findFirst()
                .orElseThrow(() -> new AssertionError("Missing History row for " + key));
        assertEquals(label, row.getLabel());
        assertEquals(Collections.singletonList(value), row.getValues());
    }
}
