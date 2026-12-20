package com.portalnexusgrid;

import java.util.Locale;
import java.util.Set;

/**
 * The sections of the grid. Each destination is sorted into one by the sprite id of its
 * icon in the vanilla list (enabled and greyed-out variants), falling back to its name.
 * Sprite ids come from the Nexus Map plugin's destination table.
 */
enum Spellbook
{
	STANDARD("Standard", 0x8fb8ff,
		Set.of(27, 30, 33, 37, 54, 55, 323, 357, 360, 367,
			77, 80, 83, 87, 104, 105, 373, 407, 410, 417),
		"varrock", "grand exchange", "lumbridge", "falador", "camelot", "seers",
		"ardougne", "watchtower", "yanille", "trollheim", "marim", "ape atoll",
		"kourend castle", "civitas", "fortis"),

	ANCIENT("Ancient", 0xc58cff,
		Set.of(341, 342, 343, 344, 345, 346, 347, 348,
			391, 392, 393, 394, 395, 396, 397, 398),
		"paddewwa", "senntisten", "kharyrll", "lassar", "dareeyak", "carrallanger",
		"annakarl", "ghorrock"),

	LUNAR("Lunar", 0xd9dcef,
		Set.of(544, 545, 547, 549, 555, 556, 557, 586,
			594, 595, 597, 599, 605, 606, 607, 636),
		"lunar isle", "moonclan", "waterbirth", "barbarian", "khazard", "fishing guild",
		"catherby", "ice plateau", "ourania"),

	ARCEUUS("Arceuus", 0x6fe0b0,
		Set.of(1252, 1253, 1255, 1256, 1258, 1259, 1260, 1261, 1262, 1263, 1264,
			1277, 1278, 1280, 1281, 1283, 1284, 1285, 1286, 1287, 1288, 1289),
		"arceuus library", "draynor manor", "battlefront", "mind altar",
		"salve graveyard", "fenken", "west ardougne", "harmony", "cemetery",
		"barrows", "ape atoll dungeon"),

	OTHER("Other", 0xd0c8b8, Set.of());

	final String title;
	final int color;
	private final Set<Integer> sprites;
	private final String[] keywords;

	Spellbook(String title, int color, Set<Integer> sprites, String... keywords)
	{
		this.title = title;
		this.color = color;
		this.sprites = sprites;
		this.keywords = keywords;
	}

	static Spellbook classify(int spriteId, String name)
	{
		for (Spellbook book : values())
		{
			if (book.sprites.contains(spriteId))
			{
				return book;
			}
		}

		// Unknown sprite (new destination, or a sprite override): match on the name.
		// Arceuus is checked before Standard so "Ape Atoll Dungeon" and "West Ardougne"
		// don't land in Standard via "ape atoll" / "ardougne".
		final String lower = name.toLowerCase(Locale.ROOT);
		for (Spellbook book : new Spellbook[]{ARCEUUS, ANCIENT, LUNAR, STANDARD})
		{
			for (String keyword : book.keywords)
			{
				if (lower.contains(keyword))
				{
					return book;
				}
			}
		}
		return OTHER;
	}
}
