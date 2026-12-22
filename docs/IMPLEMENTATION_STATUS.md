# AWARESPAN implementation status

Android is the operations client. The Spring Boot gateway owns authentication, telemetry,
incident state and audit records. The Raspberry Pi runtime processes supported visual inputs
and submits events to that gateway. The independently deployed public site serves project
documentation. The private web operator console uses the gateway API.

- [Canonical gateway and API contract](https://github.com/awarespan/database/blob/main/docs/API.md)
- [Edge runtime and node configuration](https://github.com/awarespan/node-core-processing)
- [Public website](https://awarespan.bchbenjamin.in/)
- [Android releases](https://github.com/awarespan/android-app/releases)
- [Android API integration](API_INTEGRATION.md)

Android implements sign-in, incident and node views, map locations, human verification,
backend event streaming and supported offline cache. CI builds debug and unsigned release
APKs and exercises adaptive navigation on Android 17 and Android 18 Beta 1. KMP shares
incident state logic. Dedicated iOS and Wear OS clients are future work.

Production acceptance depends on a reachable gateway, its PostgreSQL database and an
authorized operator account. Monitor readiness at
[the gateway readiness endpoint](https://api.awarespan.bchbenjamin.in/actuator/health/readiness).

The deployed edge models classify supported weapon classes and person and dog presence.
Aggression, dog-threat behavior, audio, thermal and combined inference remain research.
The gateway can store a policy for the node. A device acknowledgement is required before
claiming the policy is active on the node. The backend supplies image evidence when
available. Video, audio and thumbnail playback are unsupported.
