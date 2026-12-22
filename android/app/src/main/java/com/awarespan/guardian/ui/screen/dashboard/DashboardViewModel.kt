package com.awarespan.guardian.ui.screen.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awarespan.guardian.data.mapper.IncidentMapper
import com.awarespan.guardian.data.remote.api.SipApiService
import com.awarespan.guardian.domain.model.Incident
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class DashboardUiState(
    val loading: Boolean = true,
    val totalNodes: Int = 0,
    val onlineNodes: Int = 0,
    val activeThreats: Int = 0,
    val systemHealth: String = "UNKNOWN",
    val recentIncidents: List<Incident> = emptyList(),
    val summaryAvailable: Boolean = false,
    val summaryError: String? = null,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val api: SipApiService,
    private val incidentMapper: IncidentMapper,
) : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState

    init {
        refresh()
    }

    fun refresh() {
        val previous = _uiState.value
        _uiState.value = previous.copy(loading = true, summaryError = null)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = api.getDashboard().execute()
                val dto = response.body()
                if (!response.isSuccessful || dto == null) {
                    throw IllegalStateException("Dashboard request failed (HTTP " + response.code() + ")")
                }

                val recent = dto.recentIncidents.orEmpty()
                    .filterNotNull()
                    .map(incidentMapper::toDomain)

                _uiState.value = DashboardUiState(
                    loading = false,
                    totalNodes = dto.totalNodes,
                    onlineNodes = dto.onlineNodes,
                    activeThreats = dto.activeThreats,
                    systemHealth = dto.systemHealth?.uppercase() ?: "UNKNOWN",
                    recentIncidents = recent,
                    summaryAvailable = true,
                    summaryError = null,
                )
            } catch (e: Exception) {
                // Retain prior incidents for continuity, but hide stale aggregate metrics.
                _uiState.value = previous.copy(
                    loading = false,
                    summaryAvailable = false,
                    summaryError = e.message ?: "Dashboard data could not be refreshed",
                    systemHealth = "UNKNOWN",
                )
            }
        }
    }
}
