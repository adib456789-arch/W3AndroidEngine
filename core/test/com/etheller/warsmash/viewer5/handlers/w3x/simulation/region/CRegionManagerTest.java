package com.etheller.warsmash.viewer5.handlers.w3x.simulation.region;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Rectangle;
import com.etheller.warsmash.parsers.w3x.wpm.War3MapWpm;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid;

class CRegionManagerTest {
	private static final int SIZE = 64;

	private static CRegionManager manager() throws IOException {
		final War3MapWpm wpm = new War3MapWpm(null);
		wpm.getSize()[0] = SIZE;
		wpm.getSize()[1] = SIZE;
		wpm.setPathing(new short[SIZE * SIZE]);
		final float extent = SIZE * 32f;
		return new CRegionManager(new Rectangle(0, 0, extent, extent), new PathingGrid(wpm, new float[] { 0, 0 }));
	}

	private static Rectangle rect(final Random random) {
		return new Rectangle(random.nextInt(SIZE - 1) * 32f, random.nextInt(SIZE - 1) * 32f, random.nextInt(30) * 32f,
				random.nextInt(30) * 32f);
	}

	private static float center(final int cell) {
		return (cell * 32f) + 16f;
	}

	/** Cells share their lists; each must still hold the regions it was given, in the order it was given them. */
	@Test
	@SuppressWarnings("unchecked")
	void cellsHoldTheirOwnRegionsInOrder() throws IOException {
		final CRegionManager manager = manager();
		final List<CRegion>[][] expected = new List[SIZE][SIZE];
		final CRegion[] regions = new CRegion[8];
		for (int i = 0; i < regions.length; i++) {
			regions[i] = new CRegion();
		}
		for (final List<CRegion>[] row : expected) {
			for (int x = 0; x < SIZE; x++) {
				row[x] = new ArrayList<>();
			}
		}
		final Random random = new Random(5);
		for (int step = 0; step < 600; step++) {
			final CRegion region = regions[random.nextInt(regions.length)];
			final Rectangle rect = rect(random);
			final boolean add = random.nextInt(3) > 0;
			final boolean oneCell = random.nextBoolean();
			final int x0 = (int) (rect.x / 32f);
			final int y0 = (int) (rect.y / 32f);
			final int x1 = oneCell ? x0 : Math.min(SIZE - 1, (int) ((rect.x + rect.width) / 32f));
			final int y1 = oneCell ? y0 : Math.min(SIZE - 1, (int) ((rect.y + rect.height) / 32f));
			if (oneCell) {
				if (add) {
					manager.addComplexRegionCell(region, center(x0), center(y0), new Rectangle(rect));
				}
				else {
					manager.clearComplexRegionCell(region, center(x0), center(y0), new Rectangle(rect));
				}
			}
			else if (add) {
				manager.addComplexRegionCells(region, rect);
			}
			else {
				manager.removeComplexRegionCells(region, rect);
			}
			for (int y = y0; y <= y1; y++) {
				for (int x = x0; x <= x1; x++) {
					if (!add) {
						expected[y][x].remove(region);
					}
					else if (!expected[y][x].contains(region)) {
						expected[y][x].add(region);
					}
				}
			}
			if ((step % 20) == 0) {
				assertEquals(expected, manager);
			}
		}
		assertEquals(expected, manager);
	}

	private static void assertEquals(final List<CRegion>[][] expected, final CRegionManager manager) {
		final List<CRegion>[][] cells = cells(manager);
		for (int y = 0; y < SIZE; y++) {
			for (int x = 0; x < SIZE; x++) {
				final List<CRegion> cell = cells[y] == null ? null : cells[y][x];
				org.junit.jupiter.api.Assertions.assertEquals(expected[y][x],
						cell == null ? Collections.emptyList() : cell);
			}
		}
	}

	@SuppressWarnings("unchecked")
	private static List<CRegion>[][] cells(final CRegionManager manager) {
		try {
			final Field field = CRegionManager.class.getDeclaredField("cellRegions");
			field.setAccessible(true);
			return (List<CRegion>[][]) field.get(manager);
		}
		catch (final ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	@Test
	void theCellsOfARegionShareOneList() throws IOException {
		final CRegionManager manager = manager();
		manager.addComplexRegionCells(new CRegion(), new Rectangle(0, 0, 40 * 32f, 40 * 32f));
		final Set<Object> lists = Collections.newSetFromMap(new IdentityHashMap<>());
		for (final List<CRegion>[] row : cells(manager)) {
			if (row != null) {
				for (final List<CRegion> cell : row) {
					if (cell != null) {
						lists.add(cell);
					}
				}
			}
		}
		org.junit.jupiter.api.Assertions.assertEquals(1, lists.size());
	}
}
