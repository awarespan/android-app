package com.awarespan.guardian.domain.model;
import org.junit.Test;
import java.util.Collections;
import static org.junit.Assert.*;
public class IncidentQueryResultTest {
    @Test public void remoteResultIsNotCache() {
        IncidentQueryResult result = new IncidentQueryResult(
                Collections.emptyList(), IncidentQueryResult.Source.REMOTE, null);
        assertFalse(result.isFromCache());
        assertNull(result.getRefreshFailure());
    }
    @Test public void cacheResultRetainsRefreshFailure() {
        IncidentQueryResult result = new IncidentQueryResult(
                Collections.emptyList(), IncidentQueryResult.Source.CACHE, "HTTP 503");
        assertTrue(result.isFromCache());
        assertEquals("HTTP 503", result.getRefreshFailure());
    }
}
