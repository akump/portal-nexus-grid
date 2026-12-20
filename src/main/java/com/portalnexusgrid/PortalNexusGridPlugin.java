package com.portalnexusgrid;

import com.google.inject.Provides;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.FontID;
import net.runelite.api.FontTypeFace;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.JavaScriptCallback;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetPositionMode;
import net.runelite.api.widgets.WidgetSizeMode;
import net.runelite.api.widgets.WidgetTextAlignment;
import net.runelite.api.widgets.WidgetType;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "Portal Nexus Grid",
	description = "Shows every Portal Nexus teleport at once in a grid, grouped by spellbook and sorted A-Z",
	tags = {"poh", "house", "portal", "nexus", "teleport", "grid", "spellbook"}
)
public class PortalNexusGridPlugin extends Plugin
{
	/** Fires a widget's key listener, so a click behaves exactly like pressing that row's hotkey. */
	private static final int SCRIPT_TRIGGER_KEY = 1437;
	/** Redraws the Teleport/Scry buttons: the proc itself, and the client script that wraps it. */
	private static final int PROC_TELENEXUS_OPTIONS = 2680;
	private static final int SCRIPT_TELENEXUS_OPTIONS = 2679;
	/** 0 = Teleport mode, 1 = Scry mode. */
	private static final int VARBIT_NEXUS_MODE = 6671;

	/** Vanilla widgets replaced by the grid. The key listener layers must stay visible. */
	private static final int[] REPLACED_WIDGETS = {
		InterfaceID.TelenexusTeleport.NEXUS_MODEL,
		InterfaceID.TelenexusTeleport.SCRY_PORTAL,
		InterfaceID.TelenexusTeleport.LIST_1_RECT2,
		InterfaceID.TelenexusTeleport.SCROLLING1,
		InterfaceID.TelenexusTeleport.SCROLLBAR1,
	};
	private static final int[] MODE_TOGGLE_WIDGETS = {
		InterfaceID.TelenexusTeleport.OPTIONS_FRAME,
		InterfaceID.TelenexusTeleport.OPTIONS_LAYER,
	};

	/** Text, icon and key-listener layers for the primary and alternate destination lists. */
	private static final int[][] SOURCE_LISTS = {
		{InterfaceID.TelenexusTeleport.TEXT1, InterfaceID.TelenexusTeleport.GFX1, InterfaceID.TelenexusTeleport.KEY_LISTENERS},
		{InterfaceID.TelenexusTeleport.EXTRAS, InterfaceID.TelenexusTeleport.GFX2, InterfaceID.TelenexusTeleport.EXTRA_KEY_LISTENERS},
	};

	private static final Pattern KEY_AND_NAME = Pattern.compile("^\\s*(\\S{1,3})\\s*:\\s*(.+)$");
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

	// Layout, in interface pixels relative to the window frame
	private static final int COLUMNS = 4;
	private static final int AREA_X = 7;
	private static final int AREA_Y = 35;
	private static final int AREA_RIGHT_PAD = 7;
	private static final int AREA_BOTTOM_PAD = 8;
	private static final int GAP = 4;
	private static final int PAD = 3;
	private static final int HEADER_H = 15;
	private static final int MAX_ROW_H = 20;
	private static final int MIN_ROW_H = 10;

	// Teleport/Scry buttons in the window header, left of the title
	private static final int TOGGLE_Y = 7;
	private static final int TOGGLE_H = 18;
	private static final int TELEPORT_BUTTON_W = 72;
	private static final int SCRY_BUTTON_X = 82;
	private static final int SCRY_BUTTON_W = 48;

	// Colours, matched to the Ornate Jewellery Box
	private static final int PANEL_FILL = 0x3e372d;
	private static final int PANEL_BORDER = 0x100e0b;
	private static final int NAME_COLOR = 0xff981f;
	private static final int WILDERNESS_COLOR = 0xff4040;
	private static final int HOVER_TEXT_COLOR = 0xffffff;
	private static final int LOCKED_COLOR = 0x7a7a7a;
	private static final int HOVER_FILL = 0xffffff;
	private static final int HOVER_OPACITY = 220; // 0 = opaque, 255 = invisible

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private SpriteManager spriteManager;

	@Inject
	private PortalNexusGridConfig config;

	private final List<Widget> created = new ArrayList<>();
	private final Map<Integer, Boolean> hiddenBefore = new LinkedHashMap<>();
	/** Undoes the changes made to move the mode buttons into the header. */
	private final List<Runnable> toggleRestore = new ArrayList<>();
	private int sourceSignature;
	private boolean built;

	@Provides
	PortalNexusGridConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(PortalNexusGridConfig.class);
	}

	@Override
	protected void startUp()
	{
		spriteManager.addSpriteOverrides(DestinationIcon.values());
		clientThread.invokeLater(this::build);
	}

	@Override
	protected void shutDown()
	{
		clientThread.invokeLater(this::teardown);
		spriteManager.removeSpriteOverrides(DestinationIcon.values());
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() == InterfaceID.TELENEXUS_TELEPORT)
		{
			// Fresh interface: old widgets are gone.
			created.clear();
			hiddenBefore.clear();
			toggleRestore.clear();
			built = false;
			// Let the game's load scripts finish filling the list first.
			clientThread.invokeLater(this::build);
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (PortalNexusGridConfig.GROUP.equals(event.getGroup()))
		{
			clientThread.invokeLater(() ->
			{
				teardown();
				build();
			});
		}
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event)
	{
		// The game recreates the mode buttons at their old positions whenever the mode changes.
		if (event.getScriptId() == PROC_TELENEXUS_OPTIONS && !toggleRestore.isEmpty())
		{
			layoutToggleButtons();
		}
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		if (!built)
		{
			return;
		}

		if (client.getWidget(InterfaceID.TelenexusTeleport.FRAME) == null)
		{
			// Interface closed
			created.clear();
			hiddenBefore.clear();
			toggleRestore.clear();
			built = false;
			return;
		}

		// Other plugins (Better Teleport Menu, Teleport Hider) may relabel or hide rows after
		// the list is drawn. Rebuild if the source rows or the Teleport/Scry mode changed.
		if (computeSignature() != sourceSignature)
		{
			teardown();
			build();
		}
	}

	private void build()
	{
		final Widget frame = client.getWidget(InterfaceID.TelenexusTeleport.FRAME);
		if (frame == null || built)
		{
			return;
		}

		final List<Destination> destinations = readDestinations();
		if (destinations.isEmpty())
		{
			return;
		}

		// Group by spellbook, alphabetical inside each group
		final Map<Spellbook, List<Destination>> groups = new EnumMap<>(Spellbook.class);
		for (Destination d : destinations)
		{
			groups.computeIfAbsent(d.spellbook, k -> new ArrayList<>()).add(d);
		}
		for (List<Destination> list : groups.values())
		{
			list.sort(Comparator.comparing(d -> d.displayName.toLowerCase(Locale.ROOT)));
		}
		final List<Spellbook> sections = new ArrayList<>(groups.keySet());

		// Hide the vanilla list (and optionally the mode toggle)
		hideVanilla(REPLACED_WIDGETS);
		if (config.hideModeToggle())
		{
			hideVanilla(MODE_TOGGLE_WIDGETS);
		}
		else
		{
			moveToggleToHeader();
		}

		final int areaW = frame.getWidth() - AREA_X - AREA_RIGHT_PAD;
		final int areaH = frame.getHeight() - AREA_Y - AREA_BOTTOM_PAD;
		final int cols = Math.min(COLUMNS, sections.size());
		final int colW = (areaW - (cols - 1) * GAP) / cols;

		final Layout layout = bestLayout(sections, groups, cols, areaH);
		final boolean small = layout.rowH < 14;

		final String action = client.getVarbitValue(VARBIT_NEXUS_MODE) == 1 ? "Scry" : "Teleport";

		for (int c = 0; c < cols; c++)
		{
			final int x = AREA_X + c * (colW + GAP);
			int y = AREA_Y;

			for (Spellbook book : layout.columns.get(c))
			{
				final List<Destination> rows = groups.get(book);
				final int panelH = PAD + HEADER_H + 1 + rows.size() * layout.rowH + PAD;

				final Widget panel = make(frame, WidgetType.RECTANGLE, x, y, colW, panelH);
				panel.setFilled(true);
				panel.setTextColor(PANEL_FILL);

				final Widget border = make(frame, WidgetType.RECTANGLE, x, y, colW, panelH);
				border.setFilled(false);
				border.setTextColor(PANEL_BORDER);

				final Widget header = make(frame, WidgetType.TEXT, x, y + PAD, colW, HEADER_H);
				header.setText(book.title);
				header.setFontId(FontID.BOLD_12);
				header.setTextColor(book.color);
				header.setTextShadowed(true);
				header.setXTextAlignment(WidgetTextAlignment.CENTER);
				header.setYTextAlignment(WidgetTextAlignment.CENTER);

				final Widget rule = make(frame, WidgetType.RECTANGLE, x + PAD, y + PAD + HEADER_H, colW - 2 * PAD, 1);
				rule.setFilled(true);
				rule.setTextColor(PANEL_BORDER);

				int rowY = y + PAD + HEADER_H + 1;
				for (Destination d : rows)
				{
					addRow(frame, d, x + PAD, rowY, colW - 2 * PAD, layout.rowH, small, action);
					rowY += layout.rowH;
				}

				y += panelH + GAP;
			}
		}

		for (Widget w : created)
		{
			w.revalidate();
		}

		sourceSignature = computeSignature();
		built = true;
	}

	private void addRow(Widget frame, Destination d, int x, int y, int w, int h, boolean small, String action)
	{
		// Full-width hit box doubles as the hover highlight
		final Widget hit = make(frame, WidgetType.RECTANGLE, x, y, w, h);
		hit.setFilled(true);
		hit.setTextColor(HOVER_FILL);
		hit.setOpacity(255);

		int textX = x + 2;
		// The icons only look right at their own size, so leave them out if the rows are too short
		if (config.destinationIcons() && h >= DestinationIcon.SIZE)
		{
			final int size = DestinationIcon.SIZE;
			final Widget icon = make(frame, WidgetType.GRAPHIC, x, y + (h - size) / 2, size, size);
			icon.setSpriteId(d.icon.getSpriteId());
			textX = x + size + 2;
		}

		final Widget label = make(frame, WidgetType.TEXT, textX, y, x + w - textX, h);
		final String keyPrefix = config.showHotkeys() && d.key != null
			? "<col=ffffff>" + d.key + "</col>: "
			: "";
		label.setFontId(small ? FontID.PLAIN_11 : FontID.PLAIN_12);
		// 1px spare for the text shadow
		label.setText(keyPrefix + fit(label.getFont(), Text.removeTags(keyPrefix), d.displayName, x + w - textX - 1));
		final int nameColor = d.wilderness && config.redWilderness() ? WILDERNESS_COLOR : NAME_COLOR;
		label.setTextColor(d.available ? nameColor : LOCKED_COLOR);
		label.setTextShadowed(true);
		label.setXTextAlignment(WidgetTextAlignment.LEFT);
		label.setYTextAlignment(WidgetTextAlignment.CENTER);

		if (!d.available)
		{
			return;
		}

		hit.setName("<col=ff9040>" + d.displayName + "</col>");
		hit.setAction(0, action);
		hit.setHasListener(true);
		hit.setNoClickThrough(true);
		hit.setOnOpListener((JavaScriptCallback) ev -> trigger(d));
		hit.setOnMouseOverListener((JavaScriptCallback) ev ->
		{
			hit.setOpacity(HOVER_OPACITY);
			label.setTextColor(HOVER_TEXT_COLOR);
		});
		hit.setOnMouseLeaveListener((JavaScriptCallback) ev ->
		{
			hit.setOpacity(255);
			label.setTextColor(nameColor);
		});
	}

	/**
	 * Shortens a name if it, plus the prefix before it, is wider than the space available:
	 * to an abbreviation if it has one that fits, otherwise by cutting it off with "...".
	 */
	private static String fit(FontTypeFace font, String prefix, String name, int width)
	{
		if (font == null || font.getTextWidth(prefix + name) <= width)
		{
			return name;
		}
		for (String abbreviation : ABBREVIATIONS.getOrDefault(name, List.of()))
		{
			if (font.getTextWidth(prefix + abbreviation) <= width)
			{
				return abbreviation;
			}
		}
		for (int end = name.length() - 1; end > 0; end--)
		{
			final String shortened = name.substring(0, end).trim() + "...";
			if (font.getTextWidth(prefix + shortened) <= width)
			{
				return shortened;
			}
		}
		return name;
	}

	private void trigger(Destination d)
	{
		// Same trick as Nexus Map: run the row's own key listener, so the game does the teleport.
		clientThread.invokeLater(() -> client.createScriptEventBuilder(SCRIPT_TRIGGER_KEY, d.keyLayerId, d.childIndex)
			.build()
			.setCanSendPackets(true)
			.run());
	}

	private void teardown()
	{
		for (Widget w : created)
		{
			w.setHidden(true);
		}
		created.clear();

		for (Map.Entry<Integer, Boolean> e : hiddenBefore.entrySet())
		{
			final Widget w = client.getWidget(e.getKey());
			if (w != null)
			{
				w.setHidden(e.getValue());
			}
		}
		hiddenBefore.clear();

		if (!toggleRestore.isEmpty())
		{
			toggleRestore.forEach(Runnable::run);
			toggleRestore.clear();
			// Have the game redraw its buttons in their normal places
			client.runScript(SCRIPT_TELENEXUS_OPTIONS,
				InterfaceID.TelenexusTeleport.OPTIONS_LAYER, InterfaceID.TelenexusTeleport.SCRY_PORTAL);
		}
		built = false;
	}

	/**
	 * Moves the game's own Teleport/Scry buttons into the window header. The real widgets are
	 * kept, rather than drawing new ones, because the server has to see the click on them.
	 */
	private void moveToggleToHeader()
	{
		final Widget content = client.getWidget(InterfaceID.TelenexusTeleport.CONTENT);
		final Widget box = client.getWidget(InterfaceID.TelenexusTeleport.OPTIONS_FRAME);
		final Widget layer = client.getWidget(InterfaceID.TelenexusTeleport.OPTIONS_LAYER);
		if (content == null || box == null || layer == null)
		{
			return;
		}

		saveGeometry(content);
		saveGeometry(box);
		saveGeometry(layer);

		// The content layer starts below the header and clips its children, so stretch it up
		content.setOriginalY(0);
		content.setOriginalHeight(0); // parent height minus 0
		content.revalidate();

		box.setXPositionMode(WidgetPositionMode.ABSOLUTE_LEFT);
		box.setYPositionMode(WidgetPositionMode.ABSOLUTE_TOP);
		box.setOriginalX(0);
		box.setOriginalY(TOGGLE_Y);
		box.setOriginalWidth(SCRY_BUTTON_X + SCRY_BUTTON_W);
		box.setOriginalHeight(TOGGLE_H);
		box.revalidate();

		// The box's border and background
		final Widget[] border = box.getDynamicChildren();
		if (border != null)
		{
			for (Widget w : border)
			{
				if (w != null && !w.isSelfHidden())
				{
					w.setHidden(true);
					toggleRestore.add(() -> w.setHidden(false));
				}
			}
		}

		layer.setWidthMode(WidgetSizeMode.MINUS);
		layer.setHeightMode(WidgetSizeMode.MINUS);
		layer.setOriginalWidth(0);
		layer.setOriginalHeight(0);
		layer.revalidate();

		layoutToggleButtons();
	}

	private void layoutToggleButtons()
	{
		final Widget layer = client.getWidget(InterfaceID.TelenexusTeleport.OPTIONS_LAYER);
		if (layer == null)
		{
			return;
		}
		// Children: 0 and 1 are the radio buttons, 2 and 3 their clickable labels
		layoutToggleButton(layer.getChild(0), layer.getChild(2), "Teleport", 0, TELEPORT_BUTTON_W);
		layoutToggleButton(layer.getChild(1), layer.getChild(3), "Scry", SCRY_BUTTON_X, SCRY_BUTTON_W);
	}

	private static void layoutToggleButton(Widget radio, Widget label, String text, int x, int width)
	{
		if (radio == null || label == null)
		{
			return;
		}

		radio.setYPositionMode(WidgetPositionMode.ABSOLUTE_TOP);
		radio.setOriginalX(x);
		radio.setOriginalY(0);
		radio.revalidate();

		// The label also covers the radio button, so clicking either one works
		label.setText(text);
		label.setXTextAlignment(WidgetTextAlignment.RIGHT);
		label.setYPositionMode(WidgetPositionMode.ABSOLUTE_TOP);
		label.setWidthMode(WidgetSizeMode.ABSOLUTE);
		label.setOriginalX(x);
		label.setOriginalY(0);
		label.setOriginalWidth(width);
		label.setOriginalHeight(TOGGLE_H);
		label.revalidate();
	}

	private void saveGeometry(Widget w)
	{
		final int x = w.getOriginalX();
		final int y = w.getOriginalY();
		final int width = w.getOriginalWidth();
		final int height = w.getOriginalHeight();
		final int xMode = w.getXPositionMode();
		final int yMode = w.getYPositionMode();
		final int widthMode = w.getWidthMode();
		final int heightMode = w.getHeightMode();
		toggleRestore.add(() ->
		{
			w.setXPositionMode(xMode);
			w.setYPositionMode(yMode);
			w.setWidthMode(widthMode);
			w.setHeightMode(heightMode);
			w.setOriginalX(x);
			w.setOriginalY(y);
			w.setOriginalWidth(width);
			w.setOriginalHeight(height);
			w.revalidate();
		});
	}

	private void hideVanilla(int[] ids)
	{
		for (int id : ids)
		{
			final Widget w = client.getWidget(id);
			if (w != null)
			{
				hiddenBefore.putIfAbsent(id, w.isSelfHidden());
				w.setHidden(true);
			}
		}
	}

	private Widget make(Widget parent, int type, int x, int y, int w, int h)
	{
		final Widget child = parent.createChild(-1, type);
		child.setOriginalX(x);
		child.setOriginalY(y);
		child.setOriginalWidth(w);
		child.setOriginalHeight(h);
		created.add(child);
		return child;
	}

	private List<Destination> readDestinations()
	{
		final List<Destination> out = new ArrayList<>();
		for (int[] ids : SOURCE_LISTS)
		{
			final Widget textLayer = client.getWidget(ids[0]);
			final Widget iconLayer = client.getWidget(ids[1]);
			final Widget keyLayer = client.getWidget(ids[2]);
			if (textLayer == null || textLayer.getDynamicChildren() == null)
			{
				continue;
			}

			for (Widget text : textLayer.getDynamicChildren())
			{
				if (text == null || text.isSelfHidden())
				{
					continue;
				}

				final String raw = Text.removeTags(text.getText() == null ? "" : text.getText()).trim();
				if (raw.isEmpty())
				{
					continue;
				}

				String key = null;
				String name = raw;
				final Matcher m = KEY_AND_NAME.matcher(raw);
				if (m.matches())
				{
					key = m.group(1);
					name = m.group(2).trim();
				}

				final int index = text.getIndex();
				final Widget icon = iconLayer == null ? null : iconLayer.getChild(index);
				final Widget listener = keyLayer == null ? null : keyLayer.getChild(index);
				final int spriteId = icon == null ? -1 : icon.getSpriteId();
				// Don't check for an onKey listener: rows past the 35th have none, and Better Teleport
				// Menu removes them all. Locked alternate rows are hidden, so were skipped above.
				final boolean available = listener != null;

				final String displayName = config.shortNames()
					? BRACKETED_SUFFIX.matcher(name).replaceAll("")
					: name;

				out.add(new Destination(displayName.isEmpty() ? name : displayName, key, DestinationIcon.of(name),
					Spellbook.classify(spriteId, name), ids[2], index, available,
					WILDERNESS.matcher(name).find()));
			}
		}
		return out;
	}

	private int computeSignature()
	{
		int hash = client.getVarbitValue(VARBIT_NEXUS_MODE);
		for (int[] ids : SOURCE_LISTS)
		{
			final Widget textLayer = client.getWidget(ids[0]);
			if (textLayer == null || textLayer.getDynamicChildren() == null)
			{
				continue;
			}
			for (Widget text : textLayer.getDynamicChildren())
			{
				if (text == null)
				{
					continue;
				}
				hash = 31 * hash + (text.isSelfHidden() ? 1 : 0);
				hash = 31 * hash + (text.getText() == null ? 0 : text.getText().hashCode());
			}
		}
		return hash;
	}

	/**
	 * Tries every way of putting the sections into columns (at most 4^5) and keeps the one
	 * with the biggest rows, preferring spellbook order left to right on ties.
	 */
	private static Layout bestLayout(List<Spellbook> sections, Map<Spellbook, List<Destination>> groups,
		int cols, int areaH)
	{
		final int n = sections.size();
		final int[] assign = new int[n];
		Layout best = null;
		int bestInversions = Integer.MAX_VALUE;

		final int total = (int) Math.pow(cols, n);
		for (int code = 0; code < total; code++)
		{
			int rest = code;
			final int[] rows = new int[cols];
			final int[] count = new int[cols];
			for (int i = 0; i < n; i++)
			{
				assign[i] = rest % cols;
				rest /= cols;
				rows[assign[i]] += groups.get(sections.get(i)).size();
				count[assign[i]]++;
			}

			boolean allUsed = true;
			int rowH = MAX_ROW_H;
			for (int c = 0; c < cols; c++)
			{
				if (count[c] == 0)
				{
					allUsed = false;
					break;
				}
				final int fixed = count[c] * (2 * PAD + HEADER_H + 1) + (count[c] - 1) * GAP;
				rowH = Math.min(rowH, (areaH - fixed) / rows[c]);
			}
			if (!allUsed)
			{
				continue;
			}
			rowH = Math.max(rowH, MIN_ROW_H);

			int inversions = 0;
			for (int i = 0; i < n; i++)
			{
				for (int j = i + 1; j < n; j++)
				{
					if (assign[i] > assign[j])
					{
						inversions++;
					}
				}
			}

			if (best == null || rowH > best.rowH || (rowH == best.rowH && inversions < bestInversions))
			{
				final List<List<Spellbook>> columns = new ArrayList<>();
				for (int c = 0; c < cols; c++)
				{
					columns.add(new ArrayList<>());
				}
				for (int i = 0; i < n; i++)
				{
					columns.get(assign[i]).add(sections.get(i));
				}
				best = new Layout(columns, rowH);
				bestInversions = inversions;
			}
		}
		return best;
	}

	private static final class Layout
	{
		final List<List<Spellbook>> columns;
		final int rowH;

		Layout(List<List<Spellbook>> columns, int rowH)
		{
			this.columns = columns;
			this.rowH = rowH;
		}
	}

	private static final class Destination
	{
		final String displayName;
		final String key;
		final DestinationIcon icon;
		final Spellbook spellbook;
		final int keyLayerId;
		final int childIndex;
		final boolean available;
		final boolean wilderness;

		Destination(String displayName, String key, DestinationIcon icon, Spellbook spellbook,
			int keyLayerId, int childIndex, boolean available, boolean wilderness)
		{
			this.displayName = displayName;
			this.key = key;
			this.icon = icon;
			this.spellbook = spellbook;
			this.keyLayerId = keyLayerId;
			this.childIndex = childIndex;
			this.available = available;
			this.wilderness = wilderness;
		}
	}
}
