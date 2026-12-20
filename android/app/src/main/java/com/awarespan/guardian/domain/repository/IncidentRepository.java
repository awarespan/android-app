package com.awarespan.guardian.domain.repository;

import com.awarespan.guardian.domain.model.HumanAnnotation;
import com.awarespan.guardian.domain.model.Incident;
import com.awarespan.guardian.domain.model.IncidentQueryResult;
import com.awarespan.guardian.domain.model.IncidentState;
import com.awarespan.guardian.domain.model.ThreatType;

import java.time.Instant;
import java.util.List;

import io.reactivex.rxjava3.core.Flowable;

/**
 * Contract for incident data access.
 * OOP: Dependency Inversion — domain depends on this interface, not on Retrofit/Room.
 */
public interface IncidentRepository {

    /** Filtered, paginated query with explicit remote/cache provenance. */
    IncidentQueryResult getIncidentsWithSource(Integer page, Integer size, IncidentState state,
                                               ThreatType threatType, String nodeId,
                                               Instant from, Instant to);

    /** Compatibility convenience for callers that do not display freshness. */
    default List<Incident> getIncidents(Integer page, Integer size, IncidentState state,
                                        ThreatType threatType, String nodeId,
                                        Instant from, Instant to) {
        return getIncidentsWithSource(page, size, state, threatType, nodeId, from, to).getIncidents();
    }

    Incident getIncidentById(String id);

    /**
     * Records a human verdict and drives the state machine:
     * TRUE_POSITIVE -> VERIFIED, FALSE_POSITIVE/UNCERTAIN -> REJECTED.
     * The AI DetectionResult is never touched (plan §8).
     */
    Incident verifyIncident(String incidentId, HumanAnnotation annotation);

    /** Live observable of the incident list, fed by Room + WebSocket invalidations. */
    Flowable<List<Incident>> observeIncidents();

    Flowable<Incident> observeIncidentById(String id);
}
