package com.awarespan.guardian.domain.repository;

import com.awarespan.guardian.domain.model.Node;
import com.awarespan.guardian.domain.model.NodeDetailQueryResult;
import com.awarespan.guardian.domain.model.NodeQueryResult;

import java.util.List;

public interface NodeRepository {
    NodeQueryResult getNodesWithSource();
    NodeDetailQueryResult getNodeByIdWithSource(String nodeId);

    /** Compatibility methods for callers that only need the returned records. */
    default List<Node> getNodes() {
        return getNodesWithSource().getNodes();
    }

    default Node getNodeById(String nodeId) {
        return getNodeByIdWithSource(nodeId).getNode();
    }
}
