package com.awarespan.guardian.ui.screen.nodes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awarespan.guardian.domain.model.Node
import com.awarespan.guardian.domain.model.NodeQueryResult
import com.awarespan.guardian.domain.repository.NodeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class NodeUiState(
    val loading: Boolean = true,
    val nodes: List<Node> = emptyList(),
    val selectedNode: Node? = null,
    val error: String? = null,
    val isServingCache: Boolean = false,
    val refreshFailure: String? = null,
    val selectedNodeLoading: Boolean = true,
    val selectedNodeError: String? = null,
    val selectedNodeIsCached: Boolean = false,
    val selectedNodeRefreshFailure: String? = null,
)

@HiltViewModel
class NodeViewModel @Inject constructor(
    private val nodeRepository: NodeRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(NodeUiState())
    val uiState: StateFlow<NodeUiState> = _uiState

    init {
        refresh()
    }

    fun refresh() {
        _uiState.value = _uiState.value.copy(loading = true, error = null, refreshFailure = null)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = nodeRepository.getNodesWithSource()
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    nodes = result.nodes,
                    error = if (result.source == NodeQueryResult.Source.UNAVAILABLE) {
                        result.refreshFailure ?: "Node inventory is unavailable"
                    } else null,
                    isServingCache = result.isFromCache,
                    refreshFailure = result.refreshFailure,
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    error = e.message ?: "Unable to fetch nodes",
                    isServingCache = false,
                    refreshFailure = e.message ?: "Unable to refresh node inventory",
                )
            }
        }
    }

    fun selectNode(nodeId: String) {
        _uiState.value = _uiState.value.copy(
            selectedNode = null,
            selectedNodeLoading = true,
            selectedNodeError = null,
            selectedNodeIsCached = false,
            selectedNodeRefreshFailure = null,
        )
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = nodeRepository.getNodeByIdWithSource(nodeId)
                _uiState.value = _uiState.value.copy(
                    selectedNode = result.node,
                    selectedNodeLoading = false,
                    selectedNodeError = if (result.node == null) {
                        result.refreshFailure ?: "Node detail is unavailable"
                    } else null,
                    selectedNodeIsCached = result.isFromCache,
                    selectedNodeRefreshFailure = result.refreshFailure,
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    selectedNode = null,
                    selectedNodeLoading = false,
                    selectedNodeError = e.message ?: "Unable to load node details",
                    selectedNodeIsCached = false,
                    selectedNodeRefreshFailure = e.message ?: "Unable to refresh node details",
                )
            }
        }
    }

    fun clearSelection() {
        _uiState.value = _uiState.value.copy(
            selectedNode = null,
            selectedNodeLoading = false,
            selectedNodeError = null,
            selectedNodeIsCached = false,
            selectedNodeRefreshFailure = null,
        )
    }
}
