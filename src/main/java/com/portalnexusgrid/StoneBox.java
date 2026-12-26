package com.portalnexusgrid;

import java.util.List;
import net.runelite.api.gameval.SpriteID;

/**
 * A dark box with the stone outline of the equipment screen's buttons, made of the game's own sprites. The client
 * swaps in a resource pack's version of a sprite wherever it's drawn, so the box always matches the pack.
 */
final class StoneBox
{
	private static final int BACKING = SpriteID.TRADEBACKING_DARK;
	/** Each piece of the outline is drawn in a square this size, against the side it belongs to. */
	private static final int EDGE = 9;
	/** Keeps the backing from showing outside the outline's rounded corners. */
	private static final int BACKING_INSET = 1;

	// Corners, then edges, in the order top left, top right, bottom left, bottom right, left, top, right, bottom
	private static final int[] OUTLINE = {
		SpriteID.V2StoneButton.TOP_LEFT, SpriteID.V2StoneButton.TOP_RIGHT,
		SpriteID.V2StoneButton.BOTTOM_LEFT, SpriteID.V2StoneButton.BOTTOM_RIGHT,
		SpriteID.V2StoneButton.LEFT, SpriteID.V2StoneButton.TOP,
		SpriteID.V2StoneButton.RIGHT, SpriteID.V2StoneButton.BOTTOM,
	};
	private static final int[] HOVERED_OUTLINE = {
		SpriteID.V2StoneButtonIn.A_TOP_LEFT, SpriteID.V2StoneButtonIn.A_TOP_RIGHT,
		SpriteID.V2StoneButtonIn.A_BOTTOM_LEFT, SpriteID.V2StoneButtonIn.A_BOTTOM_RIGHT,
		SpriteID.V2StoneButtonIn.A_LEFT, SpriteID.V2StoneButtonIn.A_TOP,
		SpriteID.V2StoneButtonIn.A_RIGHT, SpriteID.V2StoneButtonIn.A_BOTTOM,
	};

	private StoneBox()
	{
	}

	/** The sprites that make up a box, in drawing order. */
	static List<Piece> pieces(int x, int y, int w, int h)
	{
		final int right = x + w - EDGE;
		final int bottom = y + h - EDGE;
		final int innerW = w - 2 * EDGE;
		// A box too short for two full corners has no side edges; its corners meet or overlap instead
		final int innerH = Math.max(0, h - 2 * EDGE);
		return List.of(
			new Piece(BACKING, BACKING, x + BACKING_INSET, y + BACKING_INSET, w - 2 * BACKING_INSET, h - 2 * BACKING_INSET),
			outline(4, x, y + EDGE, EDGE, innerH),
			outline(5, x + EDGE, y, innerW, EDGE),
			outline(6, right, y + EDGE, EDGE, innerH),
			outline(7, x + EDGE, bottom, innerW, EDGE),
			outline(0, x, y, EDGE, EDGE),
			outline(1, right, y, EDGE, EDGE),
			outline(2, x, bottom, EDGE, EDGE),
			outline(3, right, bottom, EDGE, EDGE));
	}

	/** The line under a panel's title: the outermost pixels of the outline's top edge. */
	static Piece rule(int x, int y, int w)
	{
		return outline(5, x, y, w, 1);
	}

	private static Piece outline(int index, int x, int y, int w, int h)
	{
		return new Piece(OUTLINE[index], HOVERED_OUTLINE[index], x, y, w, h);
	}

	/** One sprite, tiled across an area. */
	static final class Piece
	{
		final int spriteId;
		final int hoveredSpriteId;
		final int x;
		final int y;
		final int width;
		final int height;

		private Piece(int spriteId, int hoveredSpriteId, int x, int y, int width, int height)
		{
			this.spriteId = spriteId;
			this.hoveredSpriteId = hoveredSpriteId;
			this.x = x;
			this.y = y;
			this.width = width;
			this.height = height;
		}
	}
}
