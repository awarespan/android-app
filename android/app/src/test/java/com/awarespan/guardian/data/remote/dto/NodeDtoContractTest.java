package com.awarespan.guardian.data.remote.dto;
import com.google.gson.Gson;
import org.junit.Test;
import static org.junit.Assert.*;
public class NodeDtoContractTest {
 @Test public void mapsBackendIdField() {
  NodeDto dto = new Gson().fromJson("{\"id\":\"pi-5\",\"status\":\"ONLINE\"}", NodeDto.class);
  assertEquals("pi-5", dto.nodeId);
  assertEquals("ONLINE", dto.status);
  assertNull(dto.volunteerSources);
 }
}
