package com.etheller.warsmash.viewer5.handlers.w3x.rendersim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

public class UnitFireTest {
	@Test
	public void theFireGrowsAtThreeQuartersHalfAndAQuarterOfTheLife() {
		assertEquals(UnitFire.NONE, UnitFire.sizeAt(1f));
		assertEquals(UnitFire.NONE, UnitFire.sizeAt(0.76f));
		assertEquals(UnitFire.SMALL, UnitFire.sizeAt(0.75f));
		assertEquals(UnitFire.SMALL, UnitFire.sizeAt(0.51f));
		assertEquals(UnitFire.MEDIUM, UnitFire.sizeAt(0.5f));
		assertEquals(UnitFire.MEDIUM, UnitFire.sizeAt(0.26f));
		assertEquals(UnitFire.LARGE, UnitFire.sizeAt(0.25f));
		assertEquals(UnitFire.LARGE, UnitFire.sizeAt(0f));
	}

	@Test
	public void strongerUnitsAreLookedAtLessOften() {
		assertEquals(1.5f, UnitFire.checkInterval(0f), 0.0001f);
		assertEquals(1.75f, UnitFire.checkInterval(500f), 0.0001f);
		assertEquals(3f, UnitFire.checkInterval(3000f), 0.0001f);
		assertEquals(3f, UnitFire.checkInterval(100000f), 0.0001f);
	}

	@Test
	public void onlyBuildingsAndMachinesBurn() {
		assertNull(UnitFire.artsOf(false, "_", "human"));
		assertNull(UnitFire.artsOf(false, null, null));
		assertNull(UnitFire.artsOf(false, "undead,ancient", "undead"));
		assertEquals("Xfhs", firstOf(true, "_", "human"));
		assertEquals("Xfos", firstOf(false, "Mechanical", "orc"));
		assertEquals("Xfus", firstOf(false, "undead, mechanical", "undead"));
	}

	@Test
	public void racesWithoutAFireOfTheirOwnBurnAsHumansDo() {
		assertEquals("Xfns", firstOf(true, null, "nightelf"));
		assertEquals("Xfhs", firstOf(true, null, "creeps"));
		assertEquals("Xfhs", firstOf(true, null, "naga"));
		assertEquals("Xfhs", firstOf(true, null, null));
	}

	@Test
	public void theSizesNameTheirOwnArt() {
		assertEquals("Xful", UnitFire.artsOf(true, null, "undead")[UnitFire.LARGE - 1].asStringValue());
		assertEquals("Xfnm", UnitFire.artsOf(true, null, "nightelf")[UnitFire.MEDIUM - 1].asStringValue());
	}

	private static String firstOf(final boolean building, final String classifications, final String race) {
		return UnitFire.artsOf(building, classifications, race)[0].asStringValue();
	}
}
