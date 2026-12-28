package com.awarespan.guardian.service;

import com.awarespan.guardian.data.remote.dto.IncidentDto;
import org.junit.Test;
import java.util.List;
import java.util.Set;
import static org.junit.Assert.*;

public class IncidentSyncPolicyTest {
    @Test
    public void uniqueByIdDropsDuplicatesAndKeepsLatestPayload() {
        IncidentDto first = incident("same-id", "DETECTED", "old");
        IncidentDto update = incident("same-id", "PENDING_VERIFICATION", "new");
        IncidentDto other = incident("other-id", "DETECTED", "other");

        List<IncidentDto> unique = IncidentSyncPolicy.uniqueById(List.of(first, update, other));

        assertEquals(2, unique.size());
        assertSame(update, unique.get(0));
        assertSame(other, unique.get(1));
    }

    @Test
    public void onlyNewActionableIdsAreNotified() {
        IncidentDto detected = incident("new-id", "DETECTED", "");
        IncidentDto pending = incident("pending-id", "PENDING_VERIFICATION", "");
        IncidentDto verified = incident("verified-id", "VERIFIED", "");

        assertTrue(IncidentSyncPolicy.shouldNotify(detected, Set.of()));
        assertTrue(IncidentSyncPolicy.shouldNotify(pending, Set.of()));
        assertFalse(IncidentSyncPolicy.shouldNotify(detected, Set.of("new-id")));
        assertFalse(IncidentSyncPolicy.shouldNotify(verified, Set.of()));
        assertFalse(IncidentSyncPolicy.shouldNotify(incident(null, "DETECTED", ""), Set.of()));
    }

    private static IncidentDto incident(String id, String state, String description) {
        IncidentDto dto = new IncidentDto();
        dto.id = id;
        dto.state = state;
        dto.threatDescription = description;
        return dto;
    }
}
