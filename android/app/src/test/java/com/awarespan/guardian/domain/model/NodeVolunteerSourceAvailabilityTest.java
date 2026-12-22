package com.awarespan.guardian.domain.model;
import org.junit.Test;
import java.util.Collections;
import static org.junit.Assert.*;
public class NodeVolunteerSourceAvailabilityTest {
 @Test public void distinguishesMissingFieldFromKnownEmptyList() {
  Node unknown = new Node("pi","Pi",null,NodeStatus.ONLINE,null,null,null,null,null,false);
  Node empty = new Node("pi","Pi",null,NodeStatus.ONLINE,null,null,null,null,Collections.emptyList(),true);
  assertFalse(unknown.isVolunteerSourcesAvailable());
  assertTrue(empty.isVolunteerSourcesAvailable());
  assertTrue(unknown.getVolunteerSources().isEmpty());
  assertTrue(empty.getVolunteerSources().isEmpty());
 }
}
