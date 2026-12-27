# AWARESPAN Android API integration

The canonical API contract lives in https://github.com/awarespan/database/blob/main/docs/API.md. Keep this client guide aligned with that document; do not maintain a second, independently evolving backend contract in this repository.

## Gateway and authentication

Production base URL: https://api.awarespan.bchbenjamin.in/

Protected REST requests use Authorization: Bearer <access-token>. Refresh tokens are opaque, single-use rotating values. Use the refresh endpoint when the access token expires; do not treat an unauthenticated health response as proof that an authenticated data request succeeded.

## Android-facing endpoints

| Method | Path | Contract |
|---|---|---|
| POST | /api/v1/auth/login | Username/password login; returns access token, refresh token, user and role |
| POST | /api/v1/auth/refresh | Rotates both tokens |
| POST | /api/v1/auth/logout | Revokes the refresh session |
| GET | /api/v1/dashboard | Authoritative aggregate: totalNodes, onlineNodes, activeThreats, systemHealth, recentIncidents |
| GET | /api/v1/incidents | Paginated incidents; filters: page, size, state, threatType, nodeId, from, to |
| GET | /api/v1/incidents/{id} | Incident detail, detection, evidence, annotations and response events |
| POST | /api/v1/incidents/{id}/verify | Operator verification; body uses label, optional notes, optional confidence |
| GET | /api/v1/incidents/{id}/events | Incident audit events |
| GET | /api/v1/nodes | Edge node inventory |
| GET | /api/v1/nodes/{id} | Edge node details and telemetry |
| GET/PUT | /api/v1/autopilot/policy?nodeId={id} | Read or update the selected node's policy; update requires ADMIN |
| GET | /api/v1/evidence/{incidentId}/image | Authenticated image stream |

Verification labels are TRUE_POSITIVE, FALSE_POSITIVE, and UNCERTAIN. The Android client must send the label; a separate verdict field is not part of the backend request DTO.

The video, audio and thumbnail evidence routes are now implemented on the backend. Evidence can be uploaded and retrieved per incident and type (IMAGE, VIDEO, AUDIO, THUMBNAIL). Android may present these as working playback features once end-to-end tests are verified.

The server broadcasts authenticated events; per-client channel subscription is now enforced. The Android client subscribes to "incidents" and "nodes" channels on connect; operators receive only authorised events matching their role. Do not assume older names such as INCIDENT_DETECTED or NODE_HEARTBEAT are emitted unless they are added to the canonical backend contract.

## Real-time events

Connect to wss://api.awarespan.bchbenjamin.in/ws/events with the same bearer-token authentication used for REST. Current backend event names include INCIDENT_NEW, INCIDENT_UPDATED, NODE_STATUS_CHANGED, and SYSTEM_ALERT.

## Data freshness and offline behavior

- Determine whether data is live from the result of the exact authenticated endpoint request, not from a separate public /health or /actuator/health probe.
- When a request fails and Room data is shown, identify it as cached and retain the request failure reason.
- Do not silently convert authorization errors, server errors, or malformed responses into a successful empty list.
- Dashboard totals and health are backend aggregates. Do not recompute them from a small, paginated incident sample or a partial node list.
- If no current or cached value is available, show an unavailable/error state rather than a numeric zero that could be mistaken for a real backend value.

- Node inventory and detail can fall back to cached data after transient connection, timeout, rate-limit, or server failures. The client treats 401, 403, and 404 as unavailable.
- A node response that omits `volunteerSources` leaves that inventory unknown. An explicit empty list indicates zero connected sources.

## Network security

The Android client communicates with the authenticated Spring Boot gateway over TLS. It must not connect directly to Raspberry Pi nodes, SSH endpoints, MQTT brokers, or database hosts.

## Dataset APIs

The canonical backend currently omits the Android client's former `/api/v1/dataset/stats` and `/api/v1/dataset/export` routes. Dataset support requires server endpoints and contract tests.
