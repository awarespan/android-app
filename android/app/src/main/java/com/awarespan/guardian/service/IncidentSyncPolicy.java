package com.awarespan.guardian.service;

import com.awarespan.guardian.data.remote.dto.IncidentDto;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

/** Small, deterministic policy helpers for idempotent incident synchronization. */
public final class IncidentSyncPolicy {
    private IncidentSyncPolicy() {}

    /** Keep one newest payload per incident ID while retaining first-seen page order. */
    public static List<IncidentDto> uniqueById(List<IncidentDto> items) {
        LinkedHashMap<String, IncidentDto> unique = new LinkedHashMap<>();
        if (items != null) {
            for (IncidentDto item : items) {
                if (item != null && item.id != null && !item.id.trim().isEmpty()) {
                    unique.put(item.id, item);
                }
            }
        }
        return new ArrayList<>(unique.values());
    }

    /** Only newly observed, actionable incident states should create notifications. */
    public static boolean shouldNotify(IncidentDto item, Set<String> notifiedIds) {
        if (item == null || item.id == null || item.id.trim().isEmpty()) return false;
        if (notifiedIds != null && notifiedIds.contains(item.id)) return false;
        return "PENDING_VERIFICATION".equalsIgnoreCase(item.state)
                || "DETECTED".equalsIgnoreCase(item.state);
    }
}
