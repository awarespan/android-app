package com.awarespan.guardian.domain.model;

/** Single-node detail result with explicit source and error state. */
public final class NodeDetailQueryResult {
    private final Node node;
    private final NodeQueryResult.Source source;
    private final String refreshFailure;

    public NodeDetailQueryResult(Node node, NodeQueryResult.Source source, String refreshFailure) {
        this.node = node;
        this.source = source;
        this.refreshFailure = refreshFailure;
    }

    public Node getNode() { return node; }
    public NodeQueryResult.Source getSource() { return source; }
    public String getRefreshFailure() { return refreshFailure; }
    public boolean isFromCache() { return source == NodeQueryResult.Source.CACHE; }
    public boolean isAvailable() { return node != null; }
}
