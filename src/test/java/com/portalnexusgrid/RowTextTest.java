package com.portalnexusgrid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class RowTextTest
{
	private static void check(String text, String key, String name)
	{
		final RowText row = RowText.parse(text);
		assertEquals(key, row.key);
		assertEquals(name, row.name);
	}

	@Test
	public void readsHotkeys()
	{
		check("<col=ffffff>T</col> :  Ardougne", "T", "Ardougne");
		check("<col=735a28>T</col>: Ardougne", "T", "Ardougne");
		check("T : Ardougne", "T", "Ardougne");
		check("Fishing Guild", null, "Fishing Guild");
		check("Seers' Village", null, "Seers' Village");
	}

	@Test
	public void readsBetterTeleportMenuHotkeys()
	{
		check("<col=ffffff>Ctrl+F</col> :  Canifis (Kharyrll)", "Ctrl+F", "Canifis (Kharyrll)");
		check("<col=735a28>Ctrl+Shift+F</col>: Varrock", "Ctrl+Shift+F", "Varrock");
		check("<col=ffffff>A B</col> :  <shad=ffffff>Varrock", "A B", "Varrock");
	}

	@Test
	public void skipsBlankRows()
	{
		assertNull(RowText.parse(null));
		assertNull(RowText.parse(""));
		assertNull(RowText.parse("<col=ffffff></col>"));
	}

	@Test
	public void dropsSpellNames()
	{
		assertEquals("Canifis", RowText.parse("Canifis (Kharyrll)").shortName());
		assertEquals("Varrock", RowText.parse("Varrock").shortName());
	}

	@Test
	public void knowsTheWilderness()
	{
		for (String name : new String[]{"Annakarl", "Carrallanger", "Carrallangar", "Dareeyak", "Ghorrock", "Cemetery",
			"Ice Plateau", "Demonic Ruins (Annakarl)", "Graveyard of Shadows", "Crazy Archaeologist", "Frozen Waste Plateau"})
		{
			assertTrue(name, RowText.parse(name).isWilderness());
		}
		for (String name : new String[]{"Edgeville Dungeon (Paddewwa)", "Ice Mountain (Lassar)", "Salve Graveyard", "Barrows"})
		{
			assertFalse(name, RowText.parse(name).isWilderness());
		}
	}

	@Test
	public void shortensOnlyWhatDoesNotFit()
	{
		assertEquals("Grand Exchange", RowText.fit("", "Grand Exchange", 14, String::length));
		assertEquals("Grand Exch.", RowText.fit("", "Grand Exchange", 13, String::length));
		assertEquals("Edge Dung.", RowText.fit("U: ", "Edgeville Dungeon", 13, String::length));
		assertEquals("Some New...", RowText.fit("", "Some New Place", 12, String::length));
	}

	@Test
	public void leavesOutHugeHotkeys()
	{
		assertEquals("T: ", RowText.keyPrefix("T", 20, String::length));
		assertEquals("", RowText.keyPrefix("Ctrl+Shift+F", 20, String::length));
		assertEquals("", RowText.keyPrefix(null, 20, String::length));
	}
}
