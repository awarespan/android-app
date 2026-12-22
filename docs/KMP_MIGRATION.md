# AWARESPAN shared application architecture

## Target shape

- Android phone/tablet: native Jetpack Compose UI.
- Wear OS: native Compose for Wear OS UI, consuming the same shared domain/data contracts.
- iOS: SwiftUI UI, consuming Kotlin Multiplatform shared domain/data logic.
- Web: React/TypeScript site. The existing awarespan repository is currently a public landing site; the repository inventory did not reveal a separate authenticated dashboard app. The dashboard is therefore a distinct workstream, to be built in that React repository or a dedicated web-dashboard repository. It will share the backend OpenAPI contract and design tokens, not Compose UI.
- Spring Boot remains the single operational API and source of persisted truth.

## Phase 1 in this change

The new :shared module is a Kotlin Multiplatform library with Android, iOS device, and iOS simulator targets. Android consumes it as a Gradle project dependency. The first migrated domain primitive is IncidentState and its transition table.

The transition names and allowed edges mirror the backend's IncidentStateMachine. The backend remains authoritative: client-side checks are for presentation and preventing obviously invalid local actions, never a replacement for server validation.

## Next migration phases

1. Publish a generated OpenAPI schema from the Spring Boot backend and generate TypeScript and Kotlin clients from that one contract.
2. Move API DTOs, result/error types, filters, and platform-neutral repository interfaces into :shared.
3. Move the HTTP client and repositories to Ktor in commonMain, retaining platform-specific secure token storage and media handling.
4. Adapt Android Compose screens to shared state flows and repositories; preserve Android-native notifications, WorkManager, predictive back, insets, and adaptive window behavior.
5. Add a native Wear OS module using the same domain and repository APIs but watch-appropriate screens and interactions.
6. Add the iOS SwiftUI app and iOS secure-storage implementation.

The migration is incremental. Existing Android Java repositories and Retrofit remain in place until each replacement has parity tests and a screen-by-screen cutover.
