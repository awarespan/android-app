package com.awarespan.shared.domain.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IncidentStateTest {
    @Test
    fun backendAllowedTransitionsAreRepresented() {
        assertTrue(IncidentState.DETECTED.canTransitionTo(IncidentState.PENDING_VERIFICATION))
        assertTrue(IncidentState.DETECTED.canTransitionTo(IncidentState.ESCALATED))
        assertTrue(IncidentState.PENDING_VERIFICATION.canTransitionTo(IncidentState.ESCALATED))
        assertTrue(IncidentState.AUTO_HANDLED.canTransitionTo(IncidentState.RESOLVED))
        assertTrue(IncidentState.DETERRENCE_COMPLETED.canTransitionTo(IncidentState.RESOLVED))
    }

    @Test
    fun illegalTransitionsRemainRejected() {
        assertFalse(IncidentState.DETECTED.canTransitionTo(IncidentState.VERIFIED))
        assertFalse(IncidentState.RESOLVED.canTransitionTo(IncidentState.DETECTED))
        assertFalse(IncidentState.VERIFIED.canTransitionTo(IncidentState.REJECTED))
    }

    @Test
    fun verificationAndDeterrenceClassificationAreStable() {
        assertTrue(IncidentState.PENDING_VERIFICATION.isVerifiable())
        assertFalse(IncidentState.VERIFIED.isVerifiable())
        assertTrue(IncidentState.AUTO_HANDLED.isDeterrencePath())
        assertFalse(IncidentState.DETECTED.isDeterrencePath())
    }
}
