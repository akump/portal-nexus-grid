package com.portalnexusgrid;

import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.client.util.Text;

/** A row of the game's list, split into its hotkey and destination name. */
final class RowText
{
	/** The hotkey is in its own color. Better Teleport Menu allows combinations, like "Ctrl+F" or "A B". */
	private static final Pattern COLORED_KEY =
		Pattern.compile("^\\s*<col=[0-9a-fA-F]+>([^<]+?)\\s*:?\\s*</col>\\s*:?\\s*(.+)$");
	private static final Pattern PLAIN_KEY = Pattern.compile("^(\\S{1,3})\\s*:\\s*(.+)$");
	private static final Pattern BRACKETED_SUFFIX = Pattern.compile("\\s*\\([^)]*\\)\\s*$");

	/** Destinations inside the Wilderness, by original spell name and by place name. */
	private static final Pattern WILDERNESS = Pattern.compile(
		"annakarl|demonic ruins|carr?all?ang[ae]r|graveyard of shadows|dareeyak|crazy arch"
			+ "|ghorrock|frozen waste|cemetery|ice plateau",
		Pattern.CASE_INSENSITIVE);

	/** Used in place of names that are too wide for their column: the first one that fits. */
	private static final Map<String, List<String>> ABBREVIATIONS = Map.ofEntries(
		Map.entry("Civitas illa Fortis", List.of("Civitas Fortis", "Civitas")),
		Map.entry("Grand Exchange", List.of("Grand Exch.")),
		Map.entry("Kourend Castle", List.of("Kourend")),
		Map.entry("Crazy Archaeologist", List.of("Crazy Arch.")),
		Map.entry("Demonic Ruins", List.of("Demon Ruins")),
		Map.entry("Edgeville Dungeon", List.of("Edgeville Dung.", "Edge Dung.")),
		Map.entry("Frozen Waste Plateau", List.of("Frozen Waste")),
		Map.entry("Graveyard of Shadows", List.of("Graveyard")),
		Map.entry("Barbarian Outpost", List.of("Barb. Outpost", "Barbarian")),
		Map.entry("Waterbirth Island", List.of("Waterbirth")),
		Map.entry("Ape Atoll Dungeon", List.of("Ape Atoll Dung.", "Ape Dungeon")),
		Map.entry("Arceuus Library", List.of("Arc. Library")),
		Map.entry("Draynor Manor", List.of("Draynor")),
		Map.entry("Fenkenstrain's Castle", List.of("Fenkenstrain")),
		Map.entry("Fenken' Castle", List.of("Fenkenstrain")),
		Map.entry("Harmony Island", List.of("Harmony")),
		Map.entry("Salve Graveyard", List.of("Salve Grave")),
		Map.entry("West Ardougne", List.of("West Ardy")));

	/** The hotkey, or null if it has none. */
	final String key;
	final String name;

	private RowText(String key, String name)
	{
		this.key = key;
		this.name = name;
	}

	/** Reads a row as the game (or Better Teleport Menu) wrote it. Null if it's blank. */
	static RowText parse(String widgetText)
	{
		if (widgetText == null)
		{
			return null;
		}

		Matcher m = COLORED_KEY.matcher(widgetText);
		if (!m.matches())
		{
			m = PLAIN_KEY.matcher(Text.removeTags(widgetText).trim());
		}
		if (m.matches())
		{
			final String name = Text.removeTags(m.group(2)).trim();
			return name.isEmpty() ? null : new RowText(m.group(1).trim(), name);
		}

		final String name = Text.removeTags(widgetText).trim();
		return name.isEmpty() ? null : new RowText(null, name);
	}

	/** The name without its spell name: "Canifis (Kharyrll)" is "Canifis". */
	String shortName()
	{
		final String shortName = BRACKETED_SUFFIX.matcher(name).replaceAll("");
		return shortName.isEmpty() ? name : shortName;
	}

	boolean isWilderness()
	{
		return WILDERNESS.matcher(name).find();
	}

	/** What goes before the name, or nothing if the hotkey would take up over half of the row. */
	static String keyPrefix(String key, int width, ToIntFunction<String> measure)
	{
		final String prefix = key == null ? "" : key + ": ";
		return measure.applyAsInt(prefix) > width / 2 ? "" : prefix;
	}

	/**
	 * Shortens a name if it, plus the prefix before it, is wider than the space available:
	 * to an abbreviation if it has one that fits, otherwise by cutting it off with "...".
	 */
	static String fit(String prefix, String name, int width, ToIntFunction<String> measure)
	{
		if (measure.applyAsInt(prefix + name) <= width)
		{
			return name;
		}
		for (String abbreviation : ABBREVIATIONS.getOrDefault(name, List.of()))
		{
			if (measure.applyAsInt(prefix + abbreviation) <= width)
			{
				return abbreviation;
			}
		}
		for (int end = name.length() - 1; end > 0; end--)
		{
			final String shortened = name.substring(0, end).trim() + "...";
			if (measure.applyAsInt(prefix + shortened) <= width)
			{
				return shortened;
			}
		}
		return name;
	}
}
