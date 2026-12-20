package com.portalnexusgrid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import java.util.List;
import java.util.Map;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class ShortestPathRouteTest
{
	private static final WorldPoint HOUSE = new WorldPoint(1858, 7051, 0);
	private static final WorldPoint OUTSIDE = new WorldPoint(3221, 3218, 0);

	private static Map<String, Object> transport(WorldPoint origin, String objectInfo, String displayInfo)
	{
		return Map.of("origin", origin, "destination", OUTSIDE, "objectInfo", objectInfo, "displayInfo", displayInfo);
	}

	private static DestinationIcon stop(Object... transports)
	{
		return ShortestPathRoute.nexusStop(Map.of("transports", List.of(transports)));
	}

	@Test
	public void findsTheNexusStop()
	{
		assertEquals(DestinationIcon.VARROCK, stop(transport(HOUSE, "Varrock Varrock Portal 33092", "Z: Varrock Portal")));
		assertEquals(DestinationIcon.GRAND_EXCHANGE,
			stop(transport(HOUSE, "Grand Exchange Grand Exchange Portal 33092", "Grand Exchange Portal")));
		assertEquals(DestinationIcon.WEST_ARDOUGNE,
			stop(transport(HOUSE, "Enter West Ardougne Portal 37590", "West Ardougne Portal")));
		assertEquals(DestinationIcon.DEMONIC_RUINS, stop(transport(HOUSE, "Enter Annakarl Portal 29341", "Annakarl Portal")));
		assertEquals(DestinationIcon.RESPAWN,
			stop(transport(HOUSE, "Enter Respawn Portal 60798", "I: Respawn Portal: Lumbridge")));
		assertEquals(DestinationIcon.TROLL_STRONGHOLD,
			stop(transport(HOUSE, "Enter Troll Stronghold Portal 33179", "Troll Stronghold Portal")));
		assertEquals(DestinationIcon.WEISS, stop(transport(HOUSE, "Enter Weiss Portal 37581", "Weiss Portal")));
	}

	@Test
	public void skipsOtherTransports()
	{
		assertNull(stop());
		assertNull(ShortestPathRoute.nexusStop(Map.of()));
		assertNull(stop(transport(HOUSE, "Teleport Menu Ornate Jewellery Box 29156", "Edgeville")));
		assertNull(stop(transport(OUTSIDE, "Enter Varrock Portal 1", "Varrock Portal")));
		assertEquals(DestinationIcon.CATHERBY, stop(
			transport(OUTSIDE, "", "Teleport to House"),
			transport(HOUSE, "Enter Catherby Portal 33437", "2: Catherby Portal")));
	}

	@Test
	public void asksAboutTheShownPath()
	{
		final Map<String, Object> query = ShortestPathRoute.query("a",
			Map.of("set", true, "start", HOUSE, "target", List.of(OUTSIDE)));
		assertEquals(Map.of("id", "a", "start", HOUSE, "target", List.of(OUTSIDE)), query);
		assertFalse(ShortestPathRoute.query("a", Map.of("set", true, "target", List.of(OUTSIDE))).containsKey("start"));
		assertNull(ShortestPathRoute.query("a", Map.of("set", false)));
	}
}
