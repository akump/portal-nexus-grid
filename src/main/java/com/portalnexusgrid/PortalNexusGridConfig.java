package com.portalnexusgrid;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(PortalNexusGridConfig.GROUP)
public interface PortalNexusGridConfig extends Config
{
	String GROUP = "portalnexusgrid";

	@ConfigItem(
		keyName = "shortNames",
		name = "Short names",
		description = "Drop the spell name in brackets, e.g. \"Canifis (Kharyrll)\" becomes \"Canifis\"",
		position = 1
	)
	default boolean shortNames()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showHotkeys",
		name = "Show hotkeys",
		description = "Show each destination's keyboard shortcut in front of its name",
		position = 2
	)
	default boolean showHotkeys()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hideModeToggle",
		name = "Hide Teleport/Scry toggle",
		description = "Hide the Teleport/Scry mode buttons in the window header",
		position = 3
	)
	default boolean hideModeToggle()
	{
		return false;
	}

	@ConfigItem(
		keyName = "redWilderness",
		name = "Red Wilderness names",
		description = "Show destinations inside the Wilderness in red",
		position = 4
	)
	default boolean redWilderness()
	{
		return true;
	}

	@ConfigItem(
		keyName = "destinationIcons",
		name = "Show icons",
		description = "Show a small picture of each destination next to its name",
		position = 5
	)
	default boolean destinationIcons()
	{
		return false;
	}

	@ConfigItem(
		keyName = "highlightRoute",
		name = "Highlight Shortest Path",
		description = "Highlight the destination the path shown by the Shortest Path plugin goes through",
		position = 6
	)
	default boolean highlightRoute()
	{
		return true;
	}
}
