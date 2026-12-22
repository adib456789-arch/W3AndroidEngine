package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** When the launcher's background stands still. */
class BackdropMotionTest {
	@Test
	void theBackgroundMovesWhenAnimatorsRun() {
		assertTrue(BackdropMotion.mayMove(true, false, 1f));
		assertTrue(BackdropMotion.mayMove(true, true, 1f));
	}

	@Test
	void batterySaverAloneDoesNotFreezeIt() {
		assertTrue(BackdropMotion.mayMove(false, true, 1f));
		assertTrue(BackdropMotion.mayMove(false, true, 0.5f));
	}

	@Test
	void theirOwnRemoveAnimationsStillDoes() {
		assertFalse(BackdropMotion.mayMove(false, false, 0f));
		assertFalse(BackdropMotion.mayMove(false, true, 0f));
	}

	@Test
	void switchedOffWithoutSaverStaysStill() {
		assertFalse(BackdropMotion.mayMove(false, false, 1f));
	}
}
