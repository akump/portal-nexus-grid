package com.portalnexusgrid;

import java.util.Locale;
import net.runelite.client.game.SpriteOverride;

/**
 * A small picture for each destination, drawn at the size it is shown so it never gets scaled.
 * Matched on the destination's name: the place, or the original spell name. Order matters where
 * one name contains another, e.g. "West Ardougne" and "Ardougne".
 */
enum DestinationIcon implements SpriteOverride
{
	// First, since Shortest Path adds the place, as "Respawn Portal: Lumbridge"
	RESPAWN("respawn"),

	// Arceuus
	APE_ATOLL_DUNGEON("ape atoll dungeon"),
	ARCEUUS_LIBRARY("arceuus library"),
	BARROWS("barrows"),
	BATTLEFRONT("battlefront"),
	CEMETERY("cemetery"),
	DRAYNOR_MANOR("draynor manor"),
	FENKENSTRAIN("fenken"),
	HARMONY_ISLAND("harmony"),
	MIND_ALTAR("mind altar"),
	SALVE_GRAVEYARD("salve graveyard"),
	WEST_ARDOUGNE("west ardougne"),

	// Ancient
	CANIFIS("canifis", "kharyrll"),
	CRAZY_ARCHAEOLOGIST("crazy arch", "dareeyak"),
	DEMONIC_RUINS("demonic ruins", "annakarl"),
	EDGEVILLE_DUNGEON("edgeville", "paddewwa"),
	EXAM_CENTRE("exam centre", "digsite", "senntisten"),
	FROZEN_WASTE("frozen waste", "ghorrock"),
	GRAVEYARD("graveyard of shadows", "carrallang", "carralang"),
	ICE_MOUNTAIN("ice mountain", "lassar"),

	// Lunar
	BARBARIAN_OUTPOST("barbarian"),
	CATHERBY("catherby"),
	FISHING_GUILD("fishing guild"),
	ICE_PLATEAU("ice plateau"),
	LUNAR_ISLE("lunar isle", "moonclan"),
	OURANIA("ourania"),
	PORT_KHAZARD("khazard"),
	WATERBIRTH("waterbirth"),

	// Standard
	GRAND_EXCHANGE("grand exchange"),
	SEERS_VILLAGE("seers"),
	ARDOUGNE("ardougne"),
	CAMELOT("camelot"),
	CIVITAS("civitas", "fortis"),
	FALADOR("falador"),
	KOUREND_CASTLE("kourend"),
	LUMBRIDGE("lumbridge"),
	MARIM("marim", "ape atoll"),
	TROLLHEIM("trollheim"),
	VARROCK("varrock"),
	WATCHTOWER("watchtower"),
	YANILLE("yanille"),

	// Other
	LAST_BOAT("last boat"),
	BOAT("boat"),
	TROLL_STRONGHOLD("troll stronghold"),
	WEISS("weiss"),
	UNKNOWN;

	/** Width and height of every icon. */
	static final int SIZE = 15;

	/** Negative ids are free for plugins; -1 means "no sprite". */
	private static final int BASE_SPRITE_ID = -48_200;

	private final String[] keywords;

	DestinationIcon(String... keywords)
	{
		this.keywords = keywords;
	}

	@Override
	public int getSpriteId()
	{
		return BASE_SPRITE_ID - ordinal();
	}

	@Override
	public String getFileName()
	{
		return "/com/portalnexusgrid/icons/" + name().toLowerCase(Locale.ROOT) + ".png";
	}

	static DestinationIcon of(String name)
	{
		final String lower = name.toLowerCase(Locale.ROOT);
		for (DestinationIcon icon : values())
		{
			for (String keyword : icon.keywords)
			{
				if (lower.contains(keyword))
				{
					return icon;
				}
			}
		}
		return UNKNOWN;
	}
}
