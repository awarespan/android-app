package com.awarespan.guardian.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** An incident query result with explicit remote/cache provenance. */
public final class IncidentQueryResult {
    public enum Source { REMOTE, CACHE }

    private final List<Incident> incidents;
    private final Source source;
    private final String refreshFailure;

    public IncidentQueryResult(List<Incident> incidents, Source source, String refreshFailure) {
        this.incidents = Collections.unmodifiableList(
                new ArrayList<>(incidents == null ? Collections.emptyList() : incidents));
        this.source = source;
        this.refreshFailure = refreshFailure;
    }

    public List<Incident> getIncidents() { return incidents; }
    public Source getSource() { return source; }
    public String getRefreshFailure() { return refreshFailure; }
    public boolean isFromCache() { return source == Source.CACHE; }
}
