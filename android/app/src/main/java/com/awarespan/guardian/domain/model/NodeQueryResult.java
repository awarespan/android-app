package com.awarespan.guardian.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Node inventory result with explicit freshness and request-failure provenance. */
public final class NodeQueryResult {
    public enum Source { REMOTE, CACHE, UNAVAILABLE }

    private final List<Node> nodes;
    private final Source source;
    private final String refreshFailure;

    public NodeQueryResult(List<Node> nodes, Source source, String refreshFailure) {
        this.nodes = Collections.unmodifiableList(
                new ArrayList<>(nodes == null ? Collections.emptyList() : nodes));
        this.source = source;
        this.refreshFailure = refreshFailure;
    }

    public List<Node> getNodes() { return nodes; }
    public Source getSource() { return source; }
    public String getRefreshFailure() { return refreshFailure; }
    public boolean isFromCache() { return source == Source.CACHE; }
    public boolean isAvailable() { return source != Source.UNAVAILABLE; }
}
