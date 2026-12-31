package com.awarespan.guardian.ui.screen.events

import androidx.lifecycle.ViewModel
import com.awarespan.guardian.data.remote.websocket.SipWebSocketClient
import com.awarespan.guardian.data.remote.websocket.WebSocketEvent
import com.awarespan.guardian.domain.repository.IncidentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import io.reactivex.rxjava3.disposables.Disposable
import io.reactivex.rxjava3.schedulers.Schedulers
import java.time.Instant
import java.time.OffsetDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class LiveEventEntry(
    val timestamp: Instant,
    val type: String,
    val title: String,
    val details: String,
    val isAlert: Boolean = false,
    /** Stable key used to de-duplicate a live event against its Room-backed copy. */
    val eventId: String? = null,
)

data class EventHistoryUiState(
    val events: List<LiveEventEntry> = emptyList(),
    val connectionState: WebSocketEvent.ConnectionState = WebSocketEvent.ConnectionState.DISCONNECTED,
)

@HiltViewModel
class EventHistoryViewModel @Inject constructor(
    private val webSocketClient: SipWebSocketClient,
    private val incidentRepository: IncidentRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(EventHistoryUiState())
    val uiState: StateFlow<EventHistoryUiState> = _uiState

    private val eventLock = Any()
    private var cachedEvents: List<LiveEventEntry> = emptyList()
    private var liveEvents: List<LiveEventEntry> = emptyList()
    private var cacheSubscription: Disposable? = null

    private val listener = SipWebSocketClient.Listener { event ->
        val now = Instant.now()
        val entries = when (event) {
            is WebSocketEvent.OnIncidentReceived -> {
                val incident = event.incident
                val responseEntries = incident.responseEvents.orEmpty()
                    .filter { it.actionType.equals("DETERRENCE", ignoreCase = true) }
                    .map { response ->
                        val responseTime = response.timestamp?.let {
                            runCatching { Instant.parse(it) }.getOrNull()
                                ?: runCatching { OffsetDateTime.parse(it).toInstant() }.getOrNull()
                        } ?: now
                        LiveEventEntry(
                            responseTime,
                            "PI_DETERRENCE",
                            if (response.result?.startsWith("STARTED") == true)
                                "Node speaker warning started"
                            else "Node speaker warning not started",
                            response.result ?: "The node recorded a deterrence response.",
                            isAlert = response.result?.startsWith("STARTED") == true,
                            eventId = response.id?.takeIf { it.isNotBlank() }?.let { "response:$it" },
                        )
                    }
                val detectionEntry = LiveEventEntry(
                    now,
                    "INCIDENT_NEW",
                    "New threat detected by ${incident.nodeId ?: "sensor"}",
                    buildString {
                        val detection = incident.detection
                        append("Classification: ${incident.threatType ?: "UNKNOWN"}")
                        if (detection?.predictedClass != null) {
                            append(" (${detection.predictedClass}")
                            append(detection.confidence.let { ", ${(it * 100).toInt()}%" })
                            append(")")
                        }
                        append(", State: ${incident.state ?: "DETECTED"}")
                    },
                    isAlert = true,
                    eventId = incident.id?.let { "incident:$it" },
                )
                responseEntries + detectionEntry
            }
            is WebSocketEvent.OnIncidentUpdated -> listOf(LiveEventEntry(
                now,
                "INCIDENT_UPDATED",
                "Incident ${event.incidentId ?: ""} status updated",
                "New State: ${event.state ?: "UPDATED"}",
                eventId = event.incidentId?.let { "update:$it:${event.state}" },
            ))
            is WebSocketEvent.OnNodeStatusChanged -> listOf(LiveEventEntry(
                now,
                "NODE_STATUS",
                "Node ${event.nodeId} heartbeat: ${event.status}",
                "Timestamp: ${event.lastHeartbeat ?: "now"}",
            ))
            is WebSocketEvent.OnPolicySynced -> listOf(LiveEventEntry(
                now,
                "POLICY_SYNCED",
                "Autopilot policy confirmed on ${event.nodeId}",
                "Sync State: ${event.syncState ?: "NOMINAL"}",
            ))
            is WebSocketEvent.OnSystemAlert -> listOf(LiveEventEntry(
                now,
                "SYSTEM_ALERT",
                "System Alert [${event.level}]: ${event.message}",
                "Origin Node: ${event.nodeId ?: "CORE"}",
                isAlert = true,
            ))
            is WebSocketEvent.OnConnectionStateChanged -> {
                _uiState.value = _uiState.value.copy(connectionState = event.state)
                listOf(LiveEventEntry(
                    now,
                    "CONNECTION_CHANGE",
                    "Telemetry channel: ${event.state.name}",
                    event.reason ?: "",
                ))
            }
            else -> emptyList()
        }

        if (entries.isNotEmpty()) addLiveEvents(entries)
    }

    init {
        webSocketClient.addListener(listener)
        // Room emits the persisted incident timeline immediately, including when the
        // device is offline. The network sync worker can update this stream later.
        cacheSubscription = incidentRepository.observeIncidents()
            .subscribeOn(Schedulers.io())
            .subscribe(
                { incidents ->
                    synchronized(eventLock) {
                        cachedEvents = IncidentHistoryMapper.fromIncidents(incidents)
                    }
                    publishEvents()
                },
                { _ ->
                    // Keep any live events already received if the Room observable fails.
                },
            )
    }

    private fun addLiveEvents(entries: List<LiveEventEntry>) {
        synchronized(eventLock) {
            liveEvents = (entries + liveEvents).take(100)
        }
        publishEvents()
    }

    private fun publishEvents() {
        val merged = synchronized(eventLock) {
            (liveEvents + cachedEvents)
                .distinctBy { entry ->
                    entry.eventId ?: "${entry.type}|${entry.timestamp}|${entry.title}|${entry.details}"
                }
                .sortedByDescending { it.timestamp }
                .take(200)
        }
        _uiState.value = _uiState.value.copy(events = merged)
    }

    override fun onCleared() {
        super.onCleared()
        cacheSubscription?.dispose()
        webSocketClient.removeListener(listener)
    }

    /** Clears transient websocket entries; Room-backed incident history remains durable. */
    fun clearLog() {
        synchronized(eventLock) { liveEvents = emptyList() }
        publishEvents()
    }
}
