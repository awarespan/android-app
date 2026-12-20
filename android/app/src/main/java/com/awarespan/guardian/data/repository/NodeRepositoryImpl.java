package com.awarespan.guardian.data.repository;

import com.google.gson.Gson;
import com.awarespan.guardian.data.local.dao.NodeDao;
import com.awarespan.guardian.data.local.entity.NodeEntity;
import com.awarespan.guardian.data.remote.api.SipApiService;
import com.awarespan.guardian.data.remote.dto.NodeDto;
import com.awarespan.guardian.domain.model.Location;
import com.awarespan.guardian.domain.model.Node;
import com.awarespan.guardian.domain.model.NodeDetailQueryResult;
import com.awarespan.guardian.domain.model.NodeQueryResult;
import com.awarespan.guardian.domain.model.NodeStatus;
import com.awarespan.guardian.domain.repository.NodeRepository;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class NodeRepositoryImpl implements NodeRepository {

    private final SipApiService api;
    private final NodeDao dao;
    private final com.awarespan.guardian.data.logging.DiagnosticLogger logger;
    private final Gson gson = new Gson();

    @Inject
    public NodeRepositoryImpl(SipApiService api, NodeDao dao,
                              com.awarespan.guardian.data.logging.DiagnosticLogger logger) {
        this.api = api;
        this.dao = dao;
        this.logger = logger;
    }

    @Override
    public NodeQueryResult getNodesWithSource() {
        String refreshFailure;
        try {
            var response = api.getNodes().execute();
            if (response.isSuccessful() && response.body() != null) {
                List<NodeEntity> entities = new ArrayList<>();
                List<Node> out = new ArrayList<>();
                for (NodeDto dto : response.body()) {
                    if (dto == null || dto.nodeId == null || dto.nodeId.isBlank()) {
                        throw new IllegalStateException("Node API returned a record without an ID");
                    }
                    entities.add(toEntity(dto));
                    out.add(toDomain(dto));
                }
                if (!entities.isEmpty()) dao.upsertAll(entities);
                logger.logSyncEvent("NodeSync", out.size(), 0);
                return new NodeQueryResult(out, NodeQueryResult.Source.REMOTE, null);
            }
            if (response.isSuccessful()) {
                return new NodeQueryResult(Collections.emptyList(), NodeQueryResult.Source.UNAVAILABLE,
                        "Node request returned an empty response body");
            }
            refreshFailure = "Node request failed (HTTP " + response.code() + ")";
            if (!allowsCacheFallback(response.code())) {
                return new NodeQueryResult(Collections.emptyList(), NodeQueryResult.Source.UNAVAILABLE, refreshFailure);
            }
            logger.warn("Sync", refreshFailure + "; checking the local node cache");
        } catch (IOException e) {
            refreshFailure = "Node refresh failed because the network request could not complete";
            logger.warn("Sync", refreshFailure + "; checking the local node cache", e);
        }

        List<Node> cached = new ArrayList<>();
        for (NodeEntity entity : dao.getAll()) cached.add(toDomain(entity));
        return new NodeQueryResult(cached,
                cached.isEmpty() ? NodeQueryResult.Source.UNAVAILABLE : NodeQueryResult.Source.CACHE,
                refreshFailure);
    }

    @Override
    public NodeDetailQueryResult getNodeByIdWithSource(String nodeId) {
        if (nodeId == null || nodeId.isBlank()) {
            return new NodeDetailQueryResult(null, NodeQueryResult.Source.UNAVAILABLE,
                    "A node ID is required");
        }

        String refreshFailure;
        try {
            var response = api.getNode(nodeId).execute();
            if (response.isSuccessful() && response.body() != null) {
                NodeDto dto = response.body();
                if (dto.nodeId == null || dto.nodeId.isBlank()) {
                    throw new IllegalStateException("Node detail response did not contain a node ID");
                }
                dao.upsertAll(Collections.singletonList(toEntity(dto)));
                logger.logSyncEvent("NodeDetailSync", 1, 0);
                return new NodeDetailQueryResult(toDomain(dto), NodeQueryResult.Source.REMOTE, null);
            }
            if (response.isSuccessful()) {
                return new NodeDetailQueryResult(null, NodeQueryResult.Source.UNAVAILABLE,
                        "Node detail request returned an empty response body");
            }
            refreshFailure = "Node detail request failed (HTTP " + response.code() + ")";
            // Do not revive a cached record for authorization or not-found responses.
            if (!allowsCacheFallback(response.code())) {
                return new NodeDetailQueryResult(null, NodeQueryResult.Source.UNAVAILABLE, refreshFailure);
            }
            logger.warn("Sync", refreshFailure + "; checking the local node cache");
        } catch (IOException e) {
            refreshFailure = "Node detail refresh failed because the network request could not complete";
            logger.warn("Sync", refreshFailure + "; checking the local node cache", e);
        }

        NodeEntity cachedEntity = dao.getById(nodeId);
        if (cachedEntity == null) {
            return new NodeDetailQueryResult(null, NodeQueryResult.Source.UNAVAILABLE, refreshFailure);
        }
        return new NodeDetailQueryResult(toDomain(cachedEntity), NodeQueryResult.Source.CACHE, refreshFailure);
    }

    private static boolean allowsCacheFallback(int statusCode) {
        return statusCode == 408 || statusCode == 429 || statusCode >= 500;
    }

    private NodeEntity toEntity(NodeDto dto) {
        NodeEntity entity = new NodeEntity();
        entity.nodeId = dto.nodeId;
        entity.name = dto.name;
        entity.status = dto.status;
        entity.latitude = dto.latitude;
        entity.longitude = dto.longitude;
        Instant heartbeat = parseInstant(dto.lastHeartbeat);
        entity.lastHeartbeatEpochMs = heartbeat != null ? heartbeat.toEpochMilli() : 0;
        entity.batteryLevel = dto.batteryLevel;
        entity.firmwareVersion = dto.firmwareVersion;
        entity.policyJson = dto.autopilotPolicy != null ? gson.toJson(dto.autopilotPolicy) : null;
        return entity;
    }

    private Node toDomain(NodeDto dto) {
        List<com.awarespan.guardian.domain.model.VolunteerSource> sources = new ArrayList<>();
        if (dto.volunteerSources != null) {
            for (com.awarespan.guardian.data.remote.dto.VolunteerSourceDto source : dto.volunteerSources) {
                if (source == null) continue;
                sources.add(new com.awarespan.guardian.domain.model.VolunteerSource(
                        source.sourceId,
                        source.deviceName,
                        com.awarespan.guardian.domain.model.VolunteerSource.SourceType.fromString(source.sourceType),
                        com.awarespan.guardian.domain.model.VolunteerSource.SourceStatus.fromString(source.status),
                        source.deviceModel,
                        parseInstant(source.lastSeen)
                ));
            }
        }
        return new Node(dto.nodeId, dto.name,
                new Location(dto.latitude, dto.longitude, "", 0),
                safeStatus(dto.status), parseInstant(dto.lastHeartbeat),
                dto.batteryLevel, dto.firmwareVersion, null,
                sources, dto.volunteerSources != null);
    }

    private Node toDomain(NodeEntity entity) {
        return new Node(entity.nodeId, entity.name,
                new Location(entity.latitude, entity.longitude, "", 0), safeStatus(entity.status),
                entity.lastHeartbeatEpochMs > 0 ? Instant.ofEpochMilli(entity.lastHeartbeatEpochMs) : null,
                entity.batteryLevel, entity.firmwareVersion, null, null, false);
    }

    private static Instant parseInstant(String value) {
        if (value == null || value.isBlank()) return null;
        try { return Instant.parse(value); }
        catch (RuntimeException ignored) {
            try { return java.time.OffsetDateTime.parse(value).toInstant(); }
            catch (RuntimeException ignoredAgain) { return null; }
        }
    }

    private static NodeStatus safeStatus(String value) {
        if (value == null) return NodeStatus.UNKNOWN;
        try { return NodeStatus.valueOf(value); }
        catch (IllegalArgumentException ignored) { return NodeStatus.UNKNOWN; }
    }
}
