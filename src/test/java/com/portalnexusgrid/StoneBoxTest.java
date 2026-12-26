package com.portalnexusgrid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.util.List;
import org.junit.Test;

public class StoneBoxTest
{
	@Test
	public void outlineGoesAllTheWayRoundAndStaysInside()
	{
		// A panel, and the "scry house portal" button, which is only just tall enough for its corners
		for (int[] size : new int[][]{{116, 200}, {112, 18}})
		{
			final int w = size[0];
			final int h = size[1];
			final boolean[][] covered = new boolean[w][h];
			final List<StoneBox.Piece> pieces = StoneBox.pieces(5, 7, w, h);
			for (StoneBox.Piece piece : pieces.subList(1, pieces.size()))
			{
				for (int x = piece.x; x < piece.x + piece.width; x++)
				{
					for (int y = piece.y; y < piece.y + piece.height; y++)
					{
						covered[x - 5][y - 7] = true;
					}
				}
			}
			for (int x = 0; x < w; x++)
			{
				assertTrue(covered[x][0] && covered[x][h - 1]);
			}
			for (int y = 0; y < h; y++)
			{
				assertTrue(covered[0][y] && covered[w - 1][y]);
			}
		}
	}

	@Test
	public void shadesOfTheDefaultColorAreTheDefaultShades()
	{
		assertEquals(0x5a4f40, PortalNexusGridPlugin.shade(PortalNexusGridPlugin.PANEL_FILL, 0x5a4f40));
		assertEquals(0x3a3229, PortalNexusGridPlugin.shade(0xff000000 | PortalNexusGridPlugin.PANEL_FILL, 0x3a3229));
		assertEquals(0xffffff, PortalNexusGridPlugin.shade(0xffffff, 0x5a4f40));
		assertEquals(0x000000, PortalNexusGridPlugin.shade(0x000000, 0x3a3229));
	}
}
