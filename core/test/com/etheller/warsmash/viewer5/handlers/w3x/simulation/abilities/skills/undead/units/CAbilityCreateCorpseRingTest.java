package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.undead.units;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The places of a Graveyard's corpses as measured on 1.29: from the top of the map, clockwise. */
class CAbilityCreateCorpseRingTest {
	private static final float[][] MEASURED = { { 0, 250 }, { 238, 77 }, { 147, -202 }, { -147, -202 }, { -238, 77 } };

	@Test
	void corpsesLieWhereTheOriginalPutsThem() {
		for (int slot = 0; slot < MEASURED.length; slot++) {
			assertEquals(MEASURED[slot][0], CAbilityCreateCorpse.ringX(slot, MEASURED.length, 250), 0.6f);
			assertEquals(MEASURED[slot][1], CAbilityCreateCorpse.ringY(slot, MEASURED.length, 250), 0.6f);
		}
	}
}
