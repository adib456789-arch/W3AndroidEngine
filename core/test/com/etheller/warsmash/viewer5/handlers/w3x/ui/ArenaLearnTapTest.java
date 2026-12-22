package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.ui.ArenaLearnTap.Intent;

public class ArenaLearnTapTest {
	private final ArenaLearnTap tap = new ArenaLearnTap(4);

	@Test
	void onlyThePlusOfALearnedSkillLearns() {
		final float[] circle = { 100, 100, 40 };
		assertTrue(ArenaLearnTap.onPlus(circle, 130, 130));
		assertTrue(ArenaLearnTap.onPlus(circle, 150, 135), "beside its picture, under the thumb");
		assertTrue(ArenaLearnTap.onPlus(circle, 112, 125));
		assertFalse(ArenaLearnTap.onPlus(circle, 100, 100));
		assertFalse(ArenaLearnTap.onPlus(circle, 70, 130));
		assertFalse(ArenaLearnTap.onPlus(circle, 130, 70));
		assertFalse(ArenaLearnTap.onPlus(circle, 110, 110));
		assertTrue(ArenaLearnTap.onPlusCore(circle, 130, 130));
		assertFalse(ArenaLearnTap.onPlusCore(circle, 112, 125));
	}

	@Test
	void theFingerComingDownSettlesWhatTheTapDoes() {
		assertEquals(Intent.LEARN, this.tap.down(0, true, true, true, 1000));
		assertEquals(Intent.LEARN, this.tap.up(true), "lifted over the button");
		assertEquals(Intent.CAST, this.tap.down(0, true, true, false, 1000));
		assertEquals(Intent.CAST, this.tap.up(true), "lifted over the plus");
	}

	@Test
	void aPlusThatVanishesUnderTheFingerDoesNothing() {
		this.tap.down(0, true, true, true, 1000);
		assertEquals(Intent.NONE, this.tap.up(false));
	}

	@Test
	void aPlusThatAppearsUnderTheFingerDoesNotLearn() {
		this.tap.down(0, false, true, true, 1000);
		assertEquals(Intent.CAST, this.tap.up(true));
	}

	@Test
	void anUnlearnedSkillLearnsAnywhereAndTheNextTapCastsNothing() {
		assertEquals(Intent.LEARN, this.tap.down(1, true, false, false, 1000));
		this.tap.up(true);
		learned(1, 1000, 0, 1);
		assertEquals(Intent.NONE, this.tap.down(1, false, true, false, 1300));
		assertEquals(Intent.NONE, this.tap.up(false));
		assertEquals(Intent.CAST, this.tap.down(1, false, true, false, 1000 + ArenaLearnTap.GUARD_MILLIS));
	}

	@Test
	void tapsTooManyOnThePlacesOfThePlusesCastNothing() {
		learned(0, 1000, 0, 2);
		assertTrue(this.tap.plusTakes(2, false, 1300), "the other plus went with the last point");
		assertFalse(this.tap.plusTakes(1, false, 1300), "never had one");
		assertEquals(Intent.NONE, this.tap.down(0, false, true, true, 1500));
		assertEquals(Intent.NONE, this.tap.down(2, false, true, true, 2000), "each stray tap holds the guard up");
		assertEquals(Intent.NONE, this.tap.down(0, false, true, true, 2500));
		assertEquals(Intent.CAST, this.tap.down(0, false, true, true, 2500 + ArenaLearnTap.GUARD_MILLIS));
	}

	@Test
	void otherSkillsCastRightAfterLearning() {
		learned(0, 1000, 0, 1);
		assertEquals(Intent.CAST, this.tap.down(1, false, true, false, 1100));
		assertEquals(Intent.CAST, this.tap.down(3, false, true, true, 1100));
	}

	@Test
	void aFurtherPointIsSpentAtOnce() {
		learned(0, 1000, 0, 1);
		assertEquals(Intent.LEARN, this.tap.down(0, true, true, true, 1100));
		assertEquals(Intent.LEARN, this.tap.down(2, true, false, false, 1100));
	}

	/** The plus of each skill button, on phones and tablets: a thumb's size, and no tap on it goes to another button. */
	@Test
	void aPlusIsTappableOnEveryScreen() {
		for (final float[] screen : new float[][] { { 1600, 720, 400, 1.875f }, { 2400, 1080, 420, 2.625f },
				{ 2960, 1848, 359, 2f } }) {
			final ArenaHudLayout layout = new ArenaHudLayout();
			layout.layout(screen[0], screen[1], screen[2], screen[3]);
			for (final float[] circle : layout.abilities) {
				final float x = circle[0] + (circle[2] * ArenaLearnTap.PLUS_CENTER);
				final float y = circle[1] + (circle[2] * ArenaLearnTap.PLUS_CENTER);
				assertTrue(ArenaLearnTap.onPlusCore(circle, x, y));
				for (final float[] other : layout.abilities) {
					if (other != circle) {
						assertFalse(ArenaLearnTap.onPlusCore(other, x, y));
					}
				}
			}
		}
	}

	private void learned(final int button, final long now, final int... withPlus) {
		for (final int plus : withPlus) {
			this.tap.noteLearnable(plus, true);
		}
		this.tap.learned(button, now);
	}
}
