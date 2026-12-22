package com.awarespan.guardian.data.remote.api;
import com.awarespan.guardian.data.remote.dto.DashboardDto;
import com.google.gson.Gson;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
public class DashboardDtoContractTest {
 @Test public void mapsCanonicalBackendDashboardFields() {
  DashboardDto dto = new Gson().fromJson(
   "{\"totalNodes\":12,\"onlineNodes\":9,\"activeThreats\":4,\"systemHealth\":\"RED\",\"recentIncidents\":[]}",
   DashboardDto.class);
  assertEquals(12, dto.totalNodes);
  assertEquals(9, dto.onlineNodes);
  assertEquals(4, dto.activeThreats);
  assertEquals("RED", dto.systemHealth);
 }
}
