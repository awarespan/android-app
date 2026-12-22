package com.awarespan.shared.domain.model

/**
 * Cross-platform incident lifecycle state.
 *
 * Names and allowed transitions mirror the Spring Boot gateway's IncidentStateMachine.
 * The backend remains authoritative; clients use this table for presentation and local validation only.
 */
enum class IncidentState {
    DETECTED,
    EVIDENCE_CAPTURED,
    AUTONOMOUS_EVALUATION,
    PENDING_VERIFICATION,
    VERIFIED,
    AUTO_HANDLED,
    DETERRENCE_ACTIVE,
    DETERRENCE_COMPLETED,
    REJECTED,
    ESCALATED,
    RESOLVED;

    fun canTransitionTo(next: IncidentState): Boolean =
        next in allowedTransitions()

    fun allowedTransitions(): Set<IncidentState> =
        ALLOWED_TRANSITIONS[this] ?: emptySet()

    fun isVerifiable(): Boolean = this == PENDING_VERIFICATION

    fun isDeterrencePath(): Boolean = this in setOf(
        VERIFIED,
        AUTO_HANDLED,
        DETERRENCE_ACTIVE,
        DETERRENCE_COMPLETED,
        ESCALATED,
    )

    private companion object {
        val ALLOWED_TRANSITIONS = mapOf(
            DETECTED to setOf(EVIDENCE_CAPTURED, PENDING_VERIFICATION, ESCALATED),
            EVIDENCE_CAPTURED to setOf(PENDING_VERIFICATION, AUTONOMOUS_EVALUATION),
            AUTONOMOUS_EVALUATION to setOf(AUTO_HANDLED, PENDING_VERIFICATION, ESCALATED),
            PENDING_VERIFICATION to setOf(VERIFIED, REJECTED, ESCALATED),
            VERIFIED to setOf(DETERRENCE_ACTIVE, ESCALATED),
            AUTO_HANDLED to setOf(DETERRENCE_ACTIVE, RESOLVED),
            DETERRENCE_ACTIVE to setOf(DETERRENCE_COMPLETED, ESCALATED),
            DETERRENCE_COMPLETED to setOf(RESOLVED),
            REJECTED to setOf(RESOLVED),
            ESCALATED to setOf(RESOLVED),
            RESOLVED to emptySet(),
        )
    }
}
