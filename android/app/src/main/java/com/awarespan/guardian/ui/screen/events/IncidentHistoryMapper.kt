package com.awarespan.guardian.ui.screen.events

import com.awarespan.guardian.domain.model.Incident
import java.time.Instant

/** Converts durable Room incidents into the same timeline entries used by live telemetry. */
internal object IncidentHistoryMapper {
    fun fromIncidents(incidents: List<Incident>): List<LiveEventEntry> =
        incidents.flatMap { incident ->
            val incidentTime = incident.timestamp ?: incident.updatedAt ?: Instant.EPOCH
            val threatType = incident.threat?.type?.name ?: "UNKNOWN"
            val threatDescription = incident.threat?.description.orEmpty()
            val state = incident.state?.name ?: "UNKNOWN"
            val node = incident.nodeId ?: "edge node"
            val alert = state in setOf("DETECTED", "PENDING_VERIFICATION", "EVIDENCE_CAPTURED", "ESCALATED")
            val incidentEntry = LiveEventEntry(
                timestamp = incidentTime,
                type = "INCIDENT_NEW",
                title = "Incident detected by $node",
                details = buildString {
                    append("Classification: $threatType, State: $state")
                    if (threatDescription.isNotBlank()) append(" — $threatDescription")
                },
                isAlert = alert,
                eventId = "incident:${incident.id}",
            )

            val responseEntries = incident.responseEvents.map { response ->
                val action = response.actionType?.name ?: "RESPONSE"
                val responseTime = response.timestamp ?: incidentTime
                val responseId = response.id?.takeIf { it.isNotBlank() }
                    ?: "${incident.id}:${action}:${responseTime.toEpochMilli()}"
                LiveEventEntry(
                    timestamp = responseTime,
                    type = "NODE_RESPONSE",
                    title = "Node response recorded",
                    details = "$action: ${response.result}",
                    isAlert = response.result.startsWith("STARTED", ignoreCase = true),
                    eventId = "response:$responseId",
                )
            }
            listOf(incidentEntry) + responseEntries
        }.sortedByDescending { it.timestamp }
}
