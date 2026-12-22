package com.awarespan.guardian.data.remote.api;

import com.awarespan.guardian.data.remote.dto.VerificationRequest;
import com.google.gson.Gson;
import org.junit.Test;
import static org.junit.Assert.*;

public class VerificationRequestContractTest {
    @Test public void serializesOnlyCanonicalBackendFields() {
        VerificationRequest request = new VerificationRequest("TRUE_POSITIVE", "Operator note", 0.95);
        String json = new Gson().toJson(request);
        assertTrue(json.contains("\"label\":\"TRUE_POSITIVE\""));
        assertTrue(json.contains("\"notes\":\"Operator note\""));
        assertTrue(json.contains("\"confidence\":0.95"));
        assertFalse(json.contains("verdict"));
    }
}
