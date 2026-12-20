package com.portalnexusgrid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class GridLayoutTest
{
	private static Map<Spellbook, Integer> counts(int... rows)
	{
		final Map<Spellbook, Integer> counts = new EnumMap<>(Spellbook.class);
		for (int i = 0; i < rows.length; i++)
		{
			if (rows[i] > 0)
			{
				counts.put(Spellbook.values()[i], rows[i]);
			}
		}
		return counts;
	}

	@Test
	public void fullNexusUsesTheTallestRows()
	{
		final GridLayout layout = GridLayout.fit(counts(12, 8, 8, 11, 3), 490, 312);
		assertEquals(GridLayout.MAX_ROW_H, layout.rowHeight);
		assertEquals(List.of(
			List.of(Spellbook.STANDARD),
			List.of(Spellbook.ANCIENT),
			List.of(Spellbook.LUNAR, Spellbook.OTHER),
			List.of(Spellbook.ARCEUUS)), layout.columns);
	}

	@Test
	public void everythingStaysInsideTheWindow()
	{
		for (int[] rows : new int[][]{{1}, {12}, {0, 8}, {3, 0, 2}, {12, 8, 8, 11, 3}, {14, 8, 9, 12, 5}})
		{
			final Map<Spellbook, Integer> counts = counts(rows);
			final GridLayout layout = GridLayout.fit(counts, 490, 312);
			int shown = 0;
			for (List<Spellbook> column : layout.columns)
			{
				int y = GridLayout.AREA_Y;
				for (Spellbook book : column)
				{
					y += layout.panelHeight(counts.get(book)) + GridLayout.GAP;
					shown++;
				}
				assertTrue(y - GridLayout.GAP <= 312 - GridLayout.AREA_BOTTOM_PAD);
			}
			assertEquals(counts.size(), shown);
			assertTrue(layout.columnX(layout.columns.size() - 1) + layout.columnWidth <= 490 - GridLayout.AREA_RIGHT_PAD);
		}
	}
}
