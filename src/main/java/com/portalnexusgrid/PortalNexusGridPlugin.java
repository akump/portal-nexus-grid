package com.portalnexusgrid;

import com.google.inject.Provides;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.FontID;
import net.runelite.api.FontTypeFace;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.MenuEntryAdded;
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
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PluginMessage;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.util.ColorUtil;

@PluginDescriptor(
	name = "Portal Nexus Grid",
	description = "Shows every Portal Nexus teleport at once in a grid, grouped by spellbook and sorted A-Z",
	tags = {"poh", "house", "portal", "nexus", "teleport", "scry", "grid", "spellbook", "wilderness"},
	conflicts = "Nexus Map"
)
public class PortalNexusGridPlugin extends Plugin
{
	/** Redraws the Teleport/Scry buttons: the proc itself, and the client script that wraps it. */
	private static final int PROC_TELENEXUS_OPTIONS = 2680;
	private static final int SCRIPT_TELENEXUS_OPTIONS = 2679;
	/** Sets the model of the portal in the window, which also happens whenever the mode changes. */
	private static final int PROC_POH_NEXUS_MODEL = 2663;
	/** 0 = Teleport mode, 1 = Scry mode. */
	private static final int VARBIT_NEXUS_MODE = 6671;

	/** Vanilla widgets replaced by the grid. The key listener layers must stay visible. */
	private static final int[] REPLACED_WIDGETS = {
		InterfaceID.TelenexusTeleport.NEXUS_MODEL,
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

	// Teleport/Scry buttons in the window header, left of the title
	private static final int TOGGLE_Y = 7;
	private static final int TOGGLE_H = 18;
	private static final int TELEPORT_BUTTON_W = 72;
	private static final int SCRY_BUTTON_X = 82;
	private static final int SCRY_BUTTON_W = 48;
	/** The "scry house portal" button, between the title and the close button. */
	private static final int SCRY_HOUSE_X = 335;
	private static final int SCRY_HOUSE_W = 112;

	// Default colors, matched to the Ornate Jewellery Box
	static final int PANEL_FILL = 0x3e372d;
	static final int PANEL_BORDER = 0x100e0b;
	private static final int BUTTON_FILL = 0x5a4f40;
	private static final int BUTTON_HOVER_FILL = 0x6e6150;
	private static final int BUTTON_LIGHT_EDGE = 0x84765f;
	private static final int BUTTON_DARK_EDGE = 0x3a3229;
	static final int NAME_COLOR = 0xff981f;
	private static final int WILDERNESS_COLOR = 0xff4040;
	private static final int HOVER_TEXT_COLOR = 0xffffff;
	private static final int LOCKED_COLOR = 0x7a7a7a;
	private static final int HOVER_FILL = 0xffffff;
	private static final int HOVER_OPACITY = 220; // 0 = opaque, 255 = invisible
	/** Shortest Path's own default highlight color. */
	static final int ROUTE_COLOR = 0x00ffff;
	private static final int ROUTE_OPACITY = 170;

	/** How many times to ask Shortest Path again if it drops a question to work out a new path. */
	private static final int ROUTE_RETRIES = 3;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private EventBus eventBus;

	@Inject
	private SpriteManager spriteManager;

	@Inject
	private PortalNexusGridConfig config;

	private final List<Widget> created = new ArrayList<>();
	/** The destination of each clickable row, by the index of its hit box in the window frame. */
	private final Map<Integer, Destination> rowsByIndex = new HashMap<>();
	private final Map<Integer, Boolean> hiddenBefore = new LinkedHashMap<>();
	/** Undoes the changes made to move the mode buttons and scry link into the header. */
	private final List<Runnable> headerRestore = new ArrayList<>();
	/** The hidden highlight of each row, shown when Shortest Path's path uses it. */
	private final Map<DestinationIcon, List<Widget>> routeHighlights = new EnumMap<>(DestinationIcon.class);
	/** The destination Shortest Path's path uses, or null. */
	private DestinationIcon routeStop;
	private String routeRequestId;
	private int routeRequests;
	private int routeRetries;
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
		clientThread.invokeLater(() ->
		{
			build();
			requestRoute();
		});
	}

	@Override
	protected void shutDown()
	{
		clientThread.invokeLater(() ->
		{
			teardown();
			routeRequestId = null;
		});
		spriteManager.removeSpriteOverrides(DestinationIcon.values());
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() == InterfaceID.TELENEXUS_TELEPORT)
		{
			// Fresh interface: old widgets are gone.
			forgetWidgets();
			// The game's load script has already filled the list, so build now. Waiting for the
			// next tick would show the vanilla list for a frame.
			build();
			clientThread.invokeLater(() ->
			{
				build(); // does nothing if the grid is already there
				requestRoute();
			});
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
				requestRoute();
			});
		}
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event)
	{
		// The game recreates the mode buttons at their old positions, and shows the portal again,
		// whenever the mode changes.
		final int script = event.getScriptId();
		if ((script == PROC_TELENEXUS_OPTIONS || script == PROC_POH_NEXUS_MODEL) && !headerRestore.isEmpty())
		{
			layoutHeaderControls();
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
			forgetWidgets();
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

	private void forgetWidgets()
	{
		created.clear();
		rowsByIndex.clear();
		hiddenBefore.clear();
		headerRestore.clear();
		routeHighlights.clear();
		routeStop = null;
		routeRequestId = null;
		built = false;
	}

	/** Asks Shortest Path, if it's running, for the path it's showing. The answer is a plugin message. */
	private void requestRoute()
	{
		routeRetries = 0;
		routeRequestId = null;
		setRouteStop(null);
		if (built && config.highlightRoute())
		{
			askForTarget();
		}
	}

	private void askForTarget()
	{
		// A new id each time, so late answers to old questions are ignored
		routeRequestId = "portalnexusgrid-" + ++routeRequests;
		eventBus.post(new PluginMessage(ShortestPathRoute.NAMESPACE, ShortestPathRoute.GET_TARGET,
			Map.of("id", routeRequestId)));
	}

	@Subscribe
	public void onPluginMessage(PluginMessage event)
	{
		final Map<String, Object> data = event.getData();
		if (routeRequestId == null || data == null || !ShortestPathRoute.NAMESPACE.equals(event.getNamespace())
			|| !routeRequestId.equals(data.get("id")))
		{
			return;
		}

		// Our own questions come back here too, and are ignored
		if (ShortestPathRoute.CURRENT_TARGET.equals(event.getName()))
		{
			final Map<String, Object> query = ShortestPathRoute.query(routeRequestId, data);
			if (query != null)
			{
				eventBus.post(new PluginMessage(ShortestPathRoute.NAMESPACE, ShortestPathRoute.QUERY, query));
			}
		}
		else if (ShortestPathRoute.RESULT.equals(event.getName()))
		{
			if (!ShortestPathRoute.isCancelled(data))
			{
				setRouteStop(ShortestPathRoute.nexusStop(data));
			}
			else if (routeRetries++ < ROUTE_RETRIES)
			{
				askForTarget();
			}
		}
	}

	private void setRouteStop(DestinationIcon stop)
	{
		routeStop = stop;
		routeHighlights.forEach((icon, widgets) -> widgets.forEach(w -> w.setHidden(icon != stop)));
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
		final Map<Spellbook, Integer> rowCounts = new EnumMap<>(Spellbook.class);
		groups.forEach((book, list) -> rowCounts.put(book, list.size()));

		// Hide the vanilla list (and optionally the mode toggle)
		hideVanilla(REPLACED_WIDGETS);
		if (config.hideModeToggle())
		{
			hideVanilla(MODE_TOGGLE_WIDGETS);
		}
		moveControlsToHeader();
		if (client.getVarbitValue(VARBIT_NEXUS_MODE) == 1 && !headerRestore.isEmpty())
		{
			addScryHouseButton(frame);
		}

		final GridLayout layout = GridLayout.fit(rowCounts, frame.getWidth(), frame.getHeight());
		final int colW = layout.columnWidth;
		final boolean small = layout.rowHeight < 14;

		final String action = client.getVarbitValue(VARBIT_NEXUS_MODE) == 1 ? "Scry" : "Teleport";

		for (int c = 0; c < layout.columns.size(); c++)
		{
			final int x = layout.columnX(c);
			int y = GridLayout.AREA_Y;

			for (Spellbook book : layout.columns.get(c))
			{
				final List<Destination> rows = groups.get(book);
				final int panelH = layout.panelHeight(rows.size());

				if (config.showPanels())
				{
					addPanel(frame, x, y, colW, panelH);
				}

				final Widget header = make(frame, WidgetType.TEXT, x, y + GridLayout.PAD, colW, GridLayout.HEADER_H);
				header.setText(book.title);
				header.setFontId(FontID.BOLD_12);
				header.setTextColor(book.color);
				header.setTextShadowed(true);
				header.setXTextAlignment(WidgetTextAlignment.CENTER);
				header.setYTextAlignment(WidgetTextAlignment.CENTER);

				int rowY = y + GridLayout.PAD + GridLayout.HEADER_H + 1;
				for (Destination d : rows)
				{
					addRow(frame, d, x + GridLayout.PAD, rowY, colW - 2 * GridLayout.PAD, layout.rowHeight,
						small, action);
					rowY += layout.rowHeight;
				}

				y += panelH + GridLayout.GAP;
			}
		}

		for (Widget w : created)
		{
			w.revalidate();
		}

		sourceSignature = computeSignature();
		built = true;
	}

	/** Draws a panel's background and border, and the line under its title. */
	private void addPanel(Widget frame, int x, int y, int w, int h)
	{
		final int ruleX = x + GridLayout.PAD;
		final int ruleY = y + GridLayout.PAD + GridLayout.HEADER_H;
		final int ruleW = w - 2 * GridLayout.PAD;
		if (config.matchResourcePack())
		{
			StoneBox.pieces(x, y, w, h).forEach(piece -> sprite(frame, piece));
			sprite(frame, StoneBox.rule(ruleX, ruleY, ruleW));
			return;
		}

		final Color fill = config.panelColor();
		final Color line = config.borderColor();
		rectangle(frame, x, y, w, h, fill.getRGB() & 0xffffff).setOpacity(255 - fill.getAlpha());
		rectangle(frame, x, y, w, h, line.getRGB() & 0xffffff).setFilled(false).setOpacity(255 - line.getAlpha());
		rectangle(frame, ruleX, ruleY, ruleW, 1, line.getRGB() & 0xffffff).setOpacity(255 - line.getAlpha());
	}

	private Widget sprite(Widget parent, StoneBox.Piece piece)
	{
		final Widget sprite = make(parent, WidgetType.GRAPHIC, piece.x, piece.y, piece.width, piece.height);
		sprite.setSpriteId(piece.spriteId);
		sprite.setSpriteTiling(true);
		return sprite;
	}

	private int nameColor()
	{
		return config.nameColor().getRGB() & 0xffffff;
	}

	private void addRow(Widget frame, Destination d, int x, int y, int w, int h, boolean small, String action)
	{
		final Widget routeFill = make(frame, WidgetType.RECTANGLE, x, y, w, h);
		routeFill.setFilled(true);
		routeFill.setTextColor(ROUTE_COLOR);
		routeFill.setOpacity(ROUTE_OPACITY);
		final Widget routeBorder = make(frame, WidgetType.RECTANGLE, x, y, w, h);
		routeBorder.setFilled(false);
		routeBorder.setTextColor(ROUTE_COLOR);
		for (Widget highlight : List.of(routeFill, routeBorder))
		{
			highlight.setHidden(d.icon == DestinationIcon.UNKNOWN || d.icon != routeStop);
			routeHighlights.computeIfAbsent(d.icon, k -> new ArrayList<>()).add(highlight);
		}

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
		label.setFontId(small ? FontID.PLAIN_11 : FontID.PLAIN_12);
		final FontTypeFace font = label.getFont();
		final ToIntFunction<String> measure = text -> font == null ? 0 : font.getTextWidth(text);
		final int space = x + w - textX - 1; // 1px spare for the text shadow
		final String prefix = RowText.keyPrefix(config.showHotkeys() ? d.key : null, space, measure);
		label.setText((prefix.isEmpty() ? "" : "<col=" + ColorUtil.colorToHexCode(config.hotkeyColor()) + ">" + d.key + "</col>: ")
			+ RowText.fit(prefix, d.displayName, space, measure));
		final int nameColor = d.wilderness && config.redWilderness() ? WILDERNESS_COLOR : nameColor();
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
		// The client only offers the op if there's a listener. It never runs, because
		// onMenuEntryAdded turns the entry into the game's own action.
		hit.setOnOpListener((JavaScriptCallback) ev -> { });
		rowsByIndex.put(hit.getIndex(), d);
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
	 * Turns a row's menu entry into the "continue" on the game's own key listener that the row's
	 * hotkey sends, so choosing it is an ordinary click that the client sends itself.
	 */
	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		final MenuEntry entry = event.getMenuEntry();
		if (entry.getType() != MenuAction.CC_OP || entry.getParam1() != InterfaceID.TelenexusTeleport.FRAME)
		{
			return;
		}

		final Destination d = rowsByIndex.get(entry.getParam0());
		if (d != null)
		{
			entry.setType(MenuAction.WIDGET_CONTINUE)
				.setParam0(d.childIndex)
				.setParam1(d.keyLayerId)
				.setIdentifier(0);
		}
	}

	private void teardown()
	{
		for (Widget w : created)
		{
			w.setHidden(true);
		}
		created.clear();
		rowsByIndex.clear();
		routeHighlights.clear();

		for (Map.Entry<Integer, Boolean> e : hiddenBefore.entrySet())
		{
			final Widget w = client.getWidget(e.getKey());
			if (w != null)
			{
				w.setHidden(e.getValue());
			}
		}
		hiddenBefore.clear();

		if (!headerRestore.isEmpty())
		{
			headerRestore.forEach(Runnable::run);
			headerRestore.clear();
			// Have the game redraw its buttons in their normal places
			client.runScript(SCRIPT_TELENEXUS_OPTIONS,
				InterfaceID.TelenexusTeleport.OPTIONS_LAYER, InterfaceID.TelenexusTeleport.SCRY_PORTAL);
		}
		built = false;
	}

	/**
	 * Moves the game's own Teleport/Scry buttons and "scry house portal" link into the window
	 * header. The real widgets are kept, rather than drawing new ones, because the server has
	 * to see the click on them.
	 */
	private void moveControlsToHeader()
	{
		final Widget content = client.getWidget(InterfaceID.TelenexusTeleport.CONTENT);
		final Widget box = client.getWidget(InterfaceID.TelenexusTeleport.OPTIONS_FRAME);
		final Widget layer = client.getWidget(InterfaceID.TelenexusTeleport.OPTIONS_LAYER);
		final Widget scryHouse = client.getWidget(InterfaceID.TelenexusTeleport.SCRY_PORTAL);
		final Widget portal = client.getWidget(InterfaceID.TelenexusTeleport.NEXUS_MODEL);
		if (content == null || box == null || layer == null || scryHouse == null || portal == null)
		{
			return;
		}

		saveGeometry(portal);
		final int portalModel = portal.getModelId();
		headerRestore.add(() -> portal.setModelId(portalModel));
		saveGeometry(scryHouse);
		final int scryColor = scryHouse.getTextColor();
		headerRestore.add(() -> scryHouse.setTextColor(scryColor));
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
					headerRestore.add(() -> w.setHidden(false));
				}
			}
		}

		layer.setWidthMode(WidgetSizeMode.MINUS);
		layer.setHeightMode(WidgetSizeMode.MINUS);
		layer.setOriginalWidth(0);
		layer.setOriginalHeight(0);
		layer.revalidate();

		layoutHeaderControls();
	}

	private void layoutHeaderControls()
	{
		final Widget layer = client.getWidget(InterfaceID.TelenexusTeleport.OPTIONS_LAYER);
		if (layer == null)
		{
			return;
		}
		// Children: 0 and 1 are the radio buttons, 2 and 3 their clickable labels
		layoutToggleButton(layer.getChild(0), layer.getChild(2), "Teleport", 0, TELEPORT_BUTTON_W);
		layoutToggleButton(layer.getChild(1), layer.getChild(3), "Scry", SCRY_BUTTON_X, SCRY_BUTTON_W);

		final boolean scry = client.getVarbitValue(VARBIT_NEXUS_MODE) == 1;
		final Widget scryHouse = client.getWidget(InterfaceID.TelenexusTeleport.SCRY_PORTAL);
		if (scryHouse != null)
		{
			scryHouse.setText(scry ? "Scry house portal" : "");
			scryHouse.setTextColor(nameColor());
			placeScryHouse(scryHouse);
		}

		// The link's text is only a caption for the portal behind it, which is what gets clicked.
		// So put the portal behind the link here too, without its model.
		final Widget portal = client.getWidget(InterfaceID.TelenexusTeleport.NEXUS_MODEL);
		if (portal != null)
		{
			portal.setModelId(-1);
			portal.setXPositionMode(WidgetPositionMode.ABSOLUTE_LEFT);
			portal.setYPositionMode(WidgetPositionMode.ABSOLUTE_TOP);
			portal.setWidthMode(WidgetSizeMode.ABSOLUTE);
			portal.setHeightMode(WidgetSizeMode.ABSOLUTE);
			placeScryHouse(portal);
			portal.setHidden(!scry);
		}
	}

	/** Draws a raised button behind the "scry house portal" link. The link and portal on top handle the click. */
	private void addScryHouseButton(Widget frame)
	{
		final Widget content = client.getWidget(InterfaceID.TelenexusTeleport.CONTENT);
		// The link is placed in the content layer, which is centered in the frame and a little narrower
		final int x = SCRY_HOUSE_X + (frame.getWidth() - content.getWidth()) / 2;
		final int y = TOGGLE_Y;
		final int w = SCRY_HOUSE_W;
		final int h = TOGGLE_H;

		if (config.matchResourcePack())
		{
			final List<StoneBox.Piece> pieces = StoneBox.pieces(x, y, w, h);
			final List<Widget> sprites = new ArrayList<>();
			pieces.forEach(piece -> sprites.add(sprite(frame, piece)));
			// An invisible hit box, because no one sprite covers the whole button
			final Widget hover = rectangle(frame, x, y, w, h, 0).setOpacity(255);
			onHover(hover, hovered ->
			{
				for (int i = 0; i < sprites.size(); i++)
				{
					final StoneBox.Piece piece = pieces.get(i);
					sprites.get(i).setSpriteId(hovered ? piece.hoveredSpriteId : piece.spriteId);
				}
			});
			return;
		}

		// Shades of the panels' color, so the button goes with them. It stays solid if they're see-through.
		final int base = config.panelColor().getRGB();
		final Widget hover = rectangle(frame, x, y, w, h, config.borderColor().getRGB() & 0xffffff);
		rectangle(frame, x + 1, y + 1, w - 2, h - 2, shade(base, BUTTON_DARK_EDGE));
		rectangle(frame, x + 1, y + 1, w - 3, h - 3, shade(base, BUTTON_LIGHT_EDGE));
		final Widget face = rectangle(frame, x + 2, y + 2, w - 4, h - 4, shade(base, BUTTON_FILL));
		onHover(hover, hovered -> face.setTextColor(shade(base, hovered ? BUTTON_HOVER_FILL : BUTTON_FILL)));
	}

	/** Runs the given code, and recolors the "scry house portal" text, when the mouse moves onto or off its button. */
	private void onHover(Widget button, Consumer<Boolean> redraw)
	{
		button.setHasListener(true);
		button.setOnMouseOverListener((JavaScriptCallback) ev -> hoverScryHouse(redraw, true));
		button.setOnMouseLeaveListener((JavaScriptCallback) ev -> hoverScryHouse(redraw, false));
	}

	private void hoverScryHouse(Consumer<Boolean> redraw, boolean hovered)
	{
		redraw.accept(hovered);
		final Widget scryHouse = client.getWidget(InterfaceID.TelenexusTeleport.SCRY_PORTAL);
		if (scryHouse != null)
		{
			scryHouse.setTextColor(hovered ? HOVER_TEXT_COLOR : nameColor());
		}
	}

	/** Lightens or darkens a color by as much as the given shade differs from the default panel color. */
	static int shade(int color, int defaultShade)
	{
		int shaded = 0;
		for (int shift = 16; shift >= 0; shift -= 8)
		{
			final int change = (defaultShade >> shift & 0xff) - (PANEL_FILL >> shift & 0xff);
			shaded |= Math.max(0, Math.min(255, (color >> shift & 0xff) + change)) << shift;
		}
		return shaded;
	}

	private Widget rectangle(Widget parent, int x, int y, int w, int h, int color)
	{
		final Widget rectangle = make(parent, WidgetType.RECTANGLE, x, y, w, h);
		rectangle.setFilled(true);
		rectangle.setTextColor(color);
		return rectangle;
	}

	private static void placeScryHouse(Widget w)
	{
		w.setOriginalX(SCRY_HOUSE_X);
		w.setOriginalY(TOGGLE_Y);
		w.setOriginalWidth(SCRY_HOUSE_W);
		w.setOriginalHeight(TOGGLE_H);
		w.revalidate();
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
		headerRestore.add(() ->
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

				final RowText row = RowText.parse(text.getText());
				if (row == null)
				{
					continue;
				}

				final int index = text.getIndex();
				final Widget icon = iconLayer == null ? null : iconLayer.getChild(index);
				final Widget listener = keyLayer == null ? null : keyLayer.getChild(index);
				final int spriteId = icon == null ? -1 : icon.getSpriteId();
				// Don't check for an onKey listener: rows past the 35th have none, and Better Teleport
				// Menu removes them all. Locked alternate rows are hidden, so were skipped above.
				final boolean available = listener != null;

				out.add(new Destination(config.shortNames() ? row.shortName() : row.name, row.key,
					DestinationIcon.of(row.name), Spellbook.classify(spriteId, row.name), ids[2], index, available,
					row.isWilderness()));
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
