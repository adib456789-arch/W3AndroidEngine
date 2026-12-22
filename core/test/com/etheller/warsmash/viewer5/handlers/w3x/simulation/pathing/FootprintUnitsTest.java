package com.etheller.warsmash.viewer5.handlers.w3x.simulation.pathing;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Rectangle;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid.MovementType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CWorldCollision;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorMove;

class FootprintUnitsTest {
	private static final float CELL = CPathfindingEquivalenceTest.CELL;

	private static Object state(final String name) throws ReflectiveOperationException {
		final java.lang.reflect.Constructor<?> constructor = Class
				.forName("com.etheller.warsmash.viewer5.handlers.w3x.simulation." + name).getDeclaredConstructor();
		constructor.setAccessible(true);
		return constructor.newInstance();
	}

	private static CUnit unit(final float x, final float y) throws ReflectiveOperationException {
		final CUnitType type = TestObjects.allocate(CUnitType.class);
		TestObjects.set(type, "collisionSize", 16f);
		TestObjects.set(type, "movementType", MovementType.FOOT);
		final CUnit unit = TestObjects.allocate(CUnit.class);
		TestObjects.set(unit, "unitType", type);
		TestObjects.set(unit, "life", 100f);
		TestObjects.set(unit, "placement", state("CUnitPlacementState"));
		TestObjects.set(unit, "death", state("CUnitDeathState"));
		TestObjects.set(unit, "movement", state("CUnitMovementState"));
		TestObjects.set(unit, "moveBehavior", TestObjects.allocate(CBehaviorMove.class));
		TestObjects.set(unit, "playerIndex", 0);
		TestObjects.set(unit, "x", x);
		TestObjects.set(unit, "y", y);
		return unit;
	}

	@Test
	void theUnitsOfASearchAreLetGoWhenTheNextSearchStartsAfresh() throws Exception {
		final int size = 32;
		final PathingGrid grid = CPathfindingEquivalenceTest.grid(size, size, new short[size * size]);
		final CWorldCollision collision = new CWorldCollision(new Rectangle(0, 0, size * CELL, size * CELL), 64f);
		final CUnit unit = unit(10 * CELL, 12 * CELL);
		collision.addUnit(unit);
		final int cells = PathingGrid.getFootprintCells(16f);
		final FootprintUnits footprints = new FootprintUnits();
		// Ticks after the first few, as a unit counts as walking for two ticks after its last step.
		footprints.prepare(grid, collision, 1, 100, cells, MovementType.FOOT);
		assertTrue(footprints.intersects(unit.getX(), unit.getY(), null, null));
		assertFalse(footprints.intersects(unit.getX(), unit.getY(), unit, null));
		assertTrue(holds(footprints, unit));

		// The next tick: the unit died and left the collision trees, and this search never reaches its square.
		collision.removeUnit(unit);
		footprints.prepare(grid, collision, 1, 101, cells, MovementType.FOOT);
		assertFalse(holds(footprints, unit));
		assertFalse(footprints.intersects(unit.getX(), unit.getY(), null, null));
	}

	private static boolean holds(final FootprintUnits footprints, final CUnit unit) throws Exception {
		final Field bucketsField = FootprintUnits.class.getDeclaredField("buckets");
		bucketsField.setAccessible(true);
		for (final Object bucket : (Object[]) bucketsField.get(footprints)) {
			if (bucket == null) {
				continue;
			}
			final Field unitsField = bucket.getClass().getDeclaredField("units");
			unitsField.setAccessible(true);
			final CUnit[] units = (CUnit[]) unitsField.get(bucket);
			if (units == null) {
				continue;
			}
			for (final CUnit held : units) {
				if (held == unit) {
					return true;
				}
			}
		}
		return false;
	}

	@Test
	void anEmptySquareIsLetGoToo() throws Exception {
		final int size = 32;
		final PathingGrid grid = CPathfindingEquivalenceTest.grid(size, size, new short[size * size]);
		final CWorldCollision collision = new CWorldCollision(new Rectangle(0, 0, size * CELL, size * CELL), 64f);
		final FootprintUnits footprints = new FootprintUnits();
		footprints.prepare(grid, collision, 1, 0, 1, MovementType.FOOT);
		assertFalse(footprints.intersects(5 * CELL, 5 * CELL, null, null));
		footprints.prepare(grid, collision, 1, 1, 1, MovementType.FOOT);
		assertFalse(footprints.intersects(5 * CELL, 5 * CELL, null, null));
	}
}
