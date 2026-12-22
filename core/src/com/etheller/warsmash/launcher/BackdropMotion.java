package com.etheller.warsmash.launcher;

/** Whether the pictures behind the launcher's pages move, as the system's animation switches allow it. */
public final class BackdropMotion {
	private BackdropMotion() {
	}

	/**
	 * The recordings and the live scene are no animators. Battery Saver switches the animators off for the whole
	 * system, which must not freeze the background of a player who kept the option on; only the player's own "remove
	 * animations" (an animator scale of 0) keeps it still.
	 *
	 * @param animatorsEnabled what {@code ValueAnimator.areAnimatorsEnabled()} says
	 * @param powerSaving      whether Battery Saver is on
	 * @param animatorScale    the player's animator duration scale, 1 unless changed
	 */
	public static boolean mayMove(final boolean animatorsEnabled, final boolean powerSaving, final float animatorScale) {
		return animatorsEnabled || (powerSaving && (animatorScale != 0f));
	}
}
