package com.portalnexusgrid;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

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

	@ConfigSection(
		name = "Colors",
		description = "Colors of the grid, for matching a resource pack",
		position = 10
	)
	String colorSection = "colors";

	@ConfigItem(
		keyName = "matchResourcePack",
		name = "Match resource pack",
		description = "Draw the panels with the game's own interface sprites, so that they follow your resource pack or"
			+ " interface style. The background and border colors below are then not used.",
		section = colorSection,
		position = 0
	)
	default boolean matchResourcePack()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showPanels",
		name = "Show panels",
		description = "Show the background and border of each spellbook's panel. Turn off to leave only the text on the"
			+ " window's own background.",
		section = colorSection,
		position = 1
	)
	default boolean showPanels()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "panelColor",
		name = "Background",
		description = "Background of the panels",
		section = colorSection,
		position = 2
	)
	default Color panelColor()
	{
		return new Color(PortalNexusGridPlugin.PANEL_FILL);
	}

	@Alpha
	@ConfigItem(
		keyName = "borderColor",
		name = "Border",
		description = "Border of the panels, and the line under each title",
		section = colorSection,
		position = 3
	)
	default Color borderColor()
	{
		return new Color(PortalNexusGridPlugin.PANEL_BORDER);
	}

	@ConfigItem(
		keyName = "nameColor",
		name = "Destinations",
		description = "Destination names",
		section = colorSection,
		position = 4
	)
	default Color nameColor()
	{
		return new Color(PortalNexusGridPlugin.NAME_COLOR);
	}

	@ConfigItem(
		keyName = "hotkeyColor",
		name = "Hotkeys",
		description = "The hotkey in front of each destination",
		section = colorSection,
		position = 5
	)
	default Color hotkeyColor()
	{
		return Color.WHITE;
	}
}
