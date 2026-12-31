package com.awarespan.guardian.ui.screen.events

import com.awarespan.guardian.domain.model.DeterrenceType
import com.awarespan.guardian.domain.model.Incident
import com.awarespan.guardian.domain.model.ResponseEvent
import com.awarespan.guardian.domain.model.Threat
import com.awarespan.guardian.domain.model.ThreatType
import com.awarespan.shared.domain.model.IncidentState
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock

class IncidentHistoryMapperTest {
    @Test
    fun cachedIncidentAndResponseEventsBecomeTimelineEntriesInTimeOrder() {
        val happenedAt = Instant.parse("2026-12-31T10:00:00Z")
        val incident = mock(Incident::class.java)
        val threat = mock(Threat::class.java)
        val response = mock(ResponseEvent::class.java)

        `when`(incident.id).thenReturn("incident-123")
        `when`(incident.timestamp).thenReturn(happenedAt)
        `when`(incident.nodeId).thenReturn("pi-5")
        `when`(incident.state).thenReturn(IncidentState.PENDING_VERIFICATION)
        `when`(incident.threat).thenReturn(threat)
        `when`(incident.responseEvents).thenReturn(listOf(response))
        `when`(threat.type).thenReturn(ThreatType.values().first())
        `when`(threat.description).thenReturn("Persisted event detail")
        `when`(response.id).thenReturn("response-456")
        `when`(response.actionType).thenReturn(DeterrenceType.AUDIO)
        `when`(response.timestamp).thenReturn(happenedAt.plusSeconds(5))
        `when`(response.result).thenReturn("STARTED")

        val entries = IncidentHistoryMapper.fromIncidents(listOf(incident))

        assertEquals(2, entries.size)
        assertEquals("response:response-456", entries[0].eventId)
        assertEquals("NODE_RESPONSE", entries[0].type)
        assertEquals("incident:incident-123", entries[1].eventId)
        assertEquals("INCIDENT_NEW", entries[1].type)
        assertTrue(entries[1].isAlert)
        assertTrue(entries[1].details.contains("Persisted event detail"))
    }

    @Test
    fun missingIncidentTimestampUsesUpdatedAtInsteadOfCurrentTime() {
        val incident = mock(Incident::class.java)
        val updatedAt = Instant.parse("2026-12-30T09:00:00Z")
        `when`(incident.id).thenReturn("incident-older")
        `when`(incident.timestamp).thenReturn(null)
        `when`(incident.updatedAt).thenReturn(updatedAt)
        `when`(incident.responseEvents).thenReturn(emptyList())

        val entries = IncidentHistoryMapper.fromIncidents(listOf(incident))

        assertEquals(1, entries.size)
        assertEquals(updatedAt, entries.single().timestamp)
    }
}
