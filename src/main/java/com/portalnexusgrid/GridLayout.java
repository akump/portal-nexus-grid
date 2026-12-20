package com.portalnexusgrid;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Where the spellbook panels go, in interface pixels relative to the window frame. */
final class GridLayout
{
	static final int COLUMNS = 4;
	static final int AREA_X = 7;
	static final int AREA_Y = 35;
	static final int AREA_RIGHT_PAD = 7;
	static final int AREA_BOTTOM_PAD = 8;
	static final int GAP = 4;
	static final int PAD = 3;
	static final int HEADER_H = 15;
	static final int MAX_ROW_H = 20;
	static final int MIN_ROW_H = 10;

	/** The spellbooks in each column, top to bottom. */
	final List<List<Spellbook>> columns;
	final int columnWidth;
	final int rowHeight;

	private GridLayout(List<List<Spellbook>> columns, int columnWidth, int rowHeight)
	{
		this.columns = columns;
		this.columnWidth = columnWidth;
		this.rowHeight = rowHeight;
	}

	int columnX(int column)
	{
		return AREA_X + column * (columnWidth + GAP);
	}

	int panelHeight(int rows)
	{
		return 2 * PAD + HEADER_H + 1 + rows * rowHeight;
	}

	/**
	 * Tries every way of putting the sections into columns (at most 4^5) and keeps the one
	 * with the biggest rows, preferring spellbook order left to right on ties.
	 *
	 * @param rowCounts the number of destinations in each section, none of them zero
	 */
	static GridLayout fit(Map<Spellbook, Integer> rowCounts, int frameWidth, int frameHeight)
	{
		final List<Spellbook> sections = new ArrayList<>(rowCounts.keySet());
		sections.sort(null);
		final int n = sections.size();
		final int cols = Math.min(COLUMNS, n);
		final int areaW = frameWidth - AREA_X - AREA_RIGHT_PAD;
		final int areaH = frameHeight - AREA_Y - AREA_BOTTOM_PAD;
		final int columnWidth = (areaW - (cols - 1) * GAP) / cols;

		int[] best = null;
		int bestRowH = 0;
		int bestInversions = 0;

		final int total = (int) Math.pow(cols, n);
		for (int code = 0; code < total; code++)
		{
			final int[] assign = new int[n];
			final int[] rows = new int[cols];
			final int[] count = new int[cols];
			int rest = code;
			for (int i = 0; i < n; i++)
			{
				assign[i] = rest % cols;
				rest /= cols;
				rows[assign[i]] += rowCounts.get(sections.get(i));
				count[assign[i]]++;
			}

			final int rowH = rowHeight(rows, count, areaH);
			if (rowH < 0)
			{
				continue;
			}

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

			if (best == null || rowH > bestRowH || (rowH == bestRowH && inversions < bestInversions))
			{
				best = assign;
				bestRowH = rowH;
				bestInversions = inversions;
			}
		}

		final List<List<Spellbook>> columns = new ArrayList<>();
		for (int c = 0; c < cols; c++)
		{
			columns.add(new ArrayList<>());
		}
		for (int i = 0; i < n; i++)
		{
			columns.get(best[i]).add(sections.get(i));
		}
		return new GridLayout(columns, columnWidth, bestRowH);
	}

	/** The tallest rows that fit every column, or -1 if a column is empty. */
	private static int rowHeight(int[] rows, int[] count, int areaH)
	{
		int rowH = MAX_ROW_H;
		for (int c = 0; c < rows.length; c++)
		{
			if (count[c] == 0)
			{
				return -1;
			}
			final int fixed = count[c] * (2 * PAD + HEADER_H + 1) + (count[c] - 1) * GAP;
			rowH = Math.min(rowH, (areaH - fixed) / rows[c]);
		}
		return Math.max(rowH, MIN_ROW_H);
	}
}
