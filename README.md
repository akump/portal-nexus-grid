# Portal Nexus Grid

Replaces the Portal Nexus's scrolling list with a grid of every teleport, like the Ornate Jewellery Box: one panel
per spellbook, each sorted A-Z.

<img src="docs/grid.png" alt="The grid, with a panel each for Standard, Ancient, Lunar, Arceuus and other teleports" width="490">

- **Everything at once**: no scrolling. Click a row to teleport there, or press its hotkey as usual.
- **Teleport and Scry buttons in the header**, so they don't cover the list. In Scry mode the "Scry house portal"
  link is there too.
- **Wilderness teleports in red.**
- **Works with [Shortest Path](https://runelite.net/plugin-hub/show/shortest-path)**: highlights the teleport your
  path goes through.
- **Optional icons**, one for each destination.
- **Custom colors**, or match your resource pack.

Names too long for their column are shortened; hover over a row to see the full name.

<img src="docs/icons.png" alt="The grid with an icon beside each destination, and Catherby highlighted as the next step of a path" width="490">

## Settings

| Setting | Default | What it does |
| --- | --- | --- |
| Short names | On | Drop the spell name in brackets: "Canifis (Kharyrll)" becomes "Canifis". |
| Show hotkeys | On | Show each destination's hotkey in front of its name. Very long ones are left out to make room for the name. |
| Hide Teleport/Scry toggle | Off | Hide the mode buttons in the header. |
| Red Wilderness names | On | Show destinations inside the Wilderness in red. |
| Show icons | Off | Show a small picture of each destination. |
| Highlight Shortest Path | On | Highlight the destination your Shortest Path path goes through. |

**Colors**

| Setting | Default | What it does |
| --- | --- | --- |
| Match resource pack | Off | Draw the panels with the game's own sprites, so they follow your resource pack or interface style. |
| Show panels | On | Show the panels' backgrounds and borders. Turn off to leave only the text. |
| Background, Border | | Colors of the panels, including how see-through they are. Not used with Match resource pack on. |
| Destinations, Hotkeys | | Colors of the text. Wilderness names stay red unless you turn off Red Wilderness names. |

## Other plugins

- **Shortest Path**: the highlight is worked out when you open the nexus, so if you change your path while it's open,
  close and reopen it. For a path to use the nexus, turn on the house and Portal Nexus options in Shortest Path's
  settings.
- **Better Teleport Menu**: its names and custom hotkeys are shown in the grid.
- **Nexus Map** replaces the same list, so turning on either plugin turns off the other.

## Development

`./gradlew runClient` starts RuneLite with the plugin loaded. `./gradlew test` also renders previews to
`build/preview.png` and `build/preview-icons.png`, which are the pictures above.
