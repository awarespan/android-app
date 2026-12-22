package com.awarespan.guardian.domain.model;
import org.junit.Test;
import java.util.Collections;
import static org.junit.Assert.*;
public class NodeQueryResultTest {
 @Test public void cacheAndUnavailableAreNotLiveData() {
  NodeQueryResult cached = new NodeQueryResult(Collections.emptyList(), NodeQueryResult.Source.CACHE, "HTTP 503");
  NodeQueryResult missing = new NodeQueryResult(Collections.emptyList(), NodeQueryResult.Source.UNAVAILABLE, "HTTP 401");
  assertTrue(cached.isFromCache());
  assertEquals("HTTP 503", cached.getRefreshFailure());
  assertFalse(missing.isAvailable());
  assertEquals(NodeQueryResult.Source.UNAVAILABLE, missing.getSource());
 }
 @Test public void remoteEmptyListIsAValidEmptyInventory() {
  NodeQueryResult result = new NodeQueryResult(Collections.emptyList(), NodeQueryResult.Source.REMOTE, null);
  assertTrue(result.isAvailable());
  assertFalse(result.isFromCache());
 }
}
