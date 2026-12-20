package com.portalnexusgrid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.runelite.api.coords.WorldPoint;

/**
 * Reads Shortest Path's plugin messages, to find the nexus destination its shown path goes through.
 * See <a href="https://github.com/Skretzo/shortest-path/blob/master/docs/Cross-plugin-communication.md">its docs</a>.
 * It's asked with "getTarget" and then a "query", neither of which changes the shown path or its settings.
 */
final class ShortestPathRoute
{
	static final String NAMESPACE = "shortestpath";
	static final String GET_TARGET = "getTarget";
	static final String CURRENT_TARGET = "currentTarget";
	static final String QUERY = "query";
	static final String RESULT = "result";

	/** A house portal, as "Enter Varrock Portal 12345". */
	private static final Pattern PORTAL = Pattern.compile("^\\S.* Portal \\d+$");

	private ShortestPathRoute()
	{
	}

	/** The query for the path described by a "currentTarget" message, or null if no path is shown. */
	static Map<String, Object> query(String id, Map<String, Object> currentTarget)
	{
		final Object target = currentTarget.get("target");
		if (!Boolean.TRUE.equals(currentTarget.get("set")) || target == null)
		{
			return null;
		}
		final Map<String, Object> query = new HashMap<>();
		query.put("id", id);
		query.put("target", target);
		if (currentTarget.get("start") != null)
		{
			query.put("start", currentTarget.get("start"));
		}
		return query;
	}

	static boolean isCancelled(Map<String, Object> result)
	{
		return "CANCELLED".equals(result.get("reason"));
	}

	/** The first nexus destination on the path in a "result" message, or null if it uses none. */
	static DestinationIcon nexusStop(Map<String, Object> result)
	{
		for (String displayInfo : housePortals(result))
		{
			final DestinationIcon stop = DestinationIcon.of(displayInfo);
			if (stop != DestinationIcon.UNKNOWN)
			{
				return stop;
			}
		}
		return null;
	}

	/** What's shown for each transport on the path that is a portal in the house. */
	private static List<String> housePortals(Map<String, Object> result)
	{
		final List<String> found = new ArrayList<>();
		final Object transports = result.get("transports");
		if (!(transports instanceof List))
		{
			return found;
		}
		for (Object o : (List<?>) transports)
		{
			if (!(o instanceof Map))
			{
				continue;
			}
			final Map<?, ?> transport = (Map<?, ?>) o;
			final Object origin = transport.get("origin");
			final Object objectInfo = transport.get("objectInfo");
			final Object displayInfo = transport.get("displayInfo");
			if (origin instanceof WorldPoint && isInHouse((WorldPoint) origin)
				&& objectInfo instanceof String && PORTAL.matcher((String) objectInfo).matches()
				&& displayInfo instanceof String)
			{
				found.add((String) displayInfo);
			}
		}
		return found;
	}

	/** Whether a tile is in the part of the map player-owned houses are copied from. */
	private static boolean isInHouse(WorldPoint p)
	{
		return p.getX() >= 1856 && p.getX() <= 2047 && p.getY() >= 7040 && p.getY() <= 7111;
	}
}
