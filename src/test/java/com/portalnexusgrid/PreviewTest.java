package com.portalnexusgrid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.runelite.client.ui.FontManager;
import org.junit.Test;

/** Checks every known destination, and draws the grid to build/preview.png and build/preview-icons.png. */
public class PreviewTest
{
	private static final int WIDTH = 490;
	private static final int HEIGHT = 312;
	private static final int SCALE = 2;

	private static final Map<Spellbook, String> DESTINATIONS = Map.of(
		Spellbook.STANDARD, "T:Ardougne,R:Camelot,Y:Civitas illa Fortis,X:Falador,Grand Exchange,A:Kourend Castle,5:Lumbridge,"
			+ "S:Seers' Village,Trollheim,Z:Varrock,P:Watchtower,Q:Yanille",
		Spellbook.ANCIENT, "6:Canifis (Kharyrll),7:Crazy Archaeologist (Dareeyak),F:Demonic Ruins (Annakarl),"
			+ "U:Edgeville Dungeon (Paddewwa),9:Exam Centre (Senntisten),N:Frozen Waste Plateau (Ghorrock),"
			+ "M:Graveyard of Shadows (Carrallanger),L:Ice Mountain (Lassar)",
		Spellbook.LUNAR, "G:Barbarian Outpost,2:Catherby,Fishing Guild,O:Ice Plateau,W:Lunar Isle,1:Ourania,Port Khazard,"
			+ "Waterbirth Island",
		Spellbook.ARCEUUS, "3:Ape Atoll Dungeon,E:Arceuus Library,B:Barrows,J:Battlefront,K:Cemetery,C:Draynor Manor,"
			+ "H:Fenken' Castle,V:Harmony Island,8:Mind Altar,4:Salve Graveyard,D:West Ardougne",
		Spellbook.OTHER, "Boat,Last Boat,I:Respawn");

	@Test
	public void everyDestinationHasItsOwnIconAndSpellbook() throws Exception
	{
		final Set<DestinationIcon> used = new HashSet<>();
		for (Map.Entry<Spellbook, List<RowText>> e : rows().entrySet())
		{
			for (RowText row : e.getValue())
			{
				final DestinationIcon icon = DestinationIcon.of(row.name);
				assertNotEquals(row.name, DestinationIcon.UNKNOWN, icon);
				assertTrue(row.name + " shares an icon", used.add(icon));
				// By name alone, as for an icon the plugin doesn't know
				assertEquals(row.name, e.getKey(), Spellbook.classify(-1, row.name));
			}
		}
	}

	@Test
	public void iconsAreDrawnAtTheirOwnSize() throws Exception
	{
		for (DestinationIcon icon : DestinationIcon.values())
		{
			final BufferedImage image = image(icon);
			assertEquals(icon.name(), DestinationIcon.SIZE, image.getWidth());
			assertEquals(icon.name(), DestinationIcon.SIZE, image.getHeight());
		}
	}

	@Test
	public void preview() throws Exception
	{
		draw(false, null, new File("build/preview.png"));
		draw(true, DestinationIcon.CATHERBY, new File("build/preview-icons.png"));
	}

	private static Map<Spellbook, List<RowText>> rows()
	{
		final Map<Spellbook, List<RowText>> rows = new EnumMap<>(Spellbook.class);
		DESTINATIONS.forEach((book, names) ->
		{
			final List<RowText> list = new ArrayList<>();
			for (String name : names.split(","))
			{
				list.add(RowText.parse(name));
			}
			list.sort(Comparator.comparing(RowText::shortName));
			rows.put(book, list);
		});
		return rows;
	}

	private static BufferedImage image(DestinationIcon icon) throws Exception
	{
		assertNotNull(icon.name(), DestinationIcon.class.getResource(icon.getFileName()));
		return ImageIO.read(DestinationIcon.class.getResource(icon.getFileName()));
	}

	private static void draw(boolean icons, DestinationIcon routeStop, File file) throws Exception
	{
		final BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
		final Graphics2D g = image.createGraphics();
		g.setColor(new Color(0x494034));
		g.fillRect(0, 0, WIDTH, HEIGHT);
		g.setColor(new Color(0x2a251e));
		g.drawRect(0, 0, WIDTH - 1, HEIGHT - 1);
		g.drawLine(6, 30, WIDTH - 7, 30);
		g.setFont(FontManager.getRunescapeBoldFont());
		center(g, "Portal Nexus", new Color(0xff981f), 0, WIDTH, 22);

		final Map<Spellbook, List<RowText>> rows = rows();
		final Map<Spellbook, Integer> counts = new EnumMap<>(Spellbook.class);
		rows.forEach((book, list) -> counts.put(book, list.size()));
		final GridLayout layout = GridLayout.fit(counts, WIDTH, HEIGHT);

		for (int c = 0; c < layout.columns.size(); c++)
		{
			final int x = layout.columnX(c);
			int y = GridLayout.AREA_Y;
			for (Spellbook book : layout.columns.get(c))
			{
				final int h = layout.panelHeight(counts.get(book));
				g.setColor(new Color(0x3e372d));
				g.fillRect(x, y, layout.columnWidth, h);
				g.setColor(new Color(0x100e0b));
				g.drawRect(x, y, layout.columnWidth - 1, h - 1);
				final int ruleY = y + GridLayout.PAD + GridLayout.HEADER_H;
				g.drawLine(x + GridLayout.PAD, ruleY, x + layout.columnWidth - GridLayout.PAD - 1, ruleY);
				g.setFont(FontManager.getRunescapeBoldFont());
				center(g, book.title, new Color(book.color), x, layout.columnWidth, y + 16);

				g.setFont(FontManager.getRunescapeFont());
				final FontMetrics metrics = g.getFontMetrics();
				int rowY = ruleY + 1;
				for (RowText row : rows.get(book))
				{
					final int left = x + GridLayout.PAD;
					int textX = left + 2;
					if (routeStop == DestinationIcon.of(row.name))
					{
						final Color route = new Color(PortalNexusGridPlugin.ROUTE_COLOR);
						final int width = layout.columnWidth - 2 * GridLayout.PAD;
						g.setColor(new Color(route.getRed(), route.getGreen(), route.getBlue(), 85));
						g.fillRect(left, rowY, width, layout.rowHeight);
						g.setColor(route);
						g.drawRect(left, rowY, width - 1, layout.rowHeight - 1);
					}
					if (icons)
					{
						g.drawImage(image(DestinationIcon.of(row.name)), left,
							rowY + (layout.rowHeight - DestinationIcon.SIZE) / 2, null);
						textX = left + DestinationIcon.SIZE + 2;
					}
					final int space = left + layout.columnWidth - 2 * GridLayout.PAD - textX - 1;
					final String prefix = RowText.keyPrefix(row.key, space, metrics::stringWidth);
					final String name = RowText.fit(prefix, row.shortName(), space, metrics::stringWidth);
					assertTrue(name, metrics.stringWidth(prefix + name) <= space);
					final int baseline = rowY + layout.rowHeight / 2 + 6;
					shadowed(g, prefix, Color.WHITE, textX, baseline);
					shadowed(g, name, new Color(row.isWilderness() ? 0xff4040 : 0xff981f),
						textX + metrics.stringWidth(prefix), baseline);
					rowY += layout.rowHeight;
				}
				y += h + GridLayout.GAP;
			}
		}
		g.dispose();

		final BufferedImage scaled = new BufferedImage(WIDTH * SCALE, HEIGHT * SCALE, BufferedImage.TYPE_INT_RGB);
		final Graphics2D sg = scaled.createGraphics();
		sg.drawImage(image, 0, 0, WIDTH * SCALE, HEIGHT * SCALE, null);
		sg.dispose();
		file.getParentFile().mkdirs();
		ImageIO.write(scaled, "png", file);
	}

	private static void center(Graphics2D g, String text, Color color, int x, int width, int baseline)
	{
		shadowed(g, text, color, x + (width - g.getFontMetrics().stringWidth(text)) / 2, baseline);
	}

	private static void shadowed(Graphics2D g, String text, Color color, int x, int baseline)
	{
		g.setColor(Color.BLACK);
		g.drawString(text, x + 1, baseline + 1);
		g.setColor(color);
		g.drawString(text, x, baseline);
	}
}
