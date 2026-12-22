package com.etheller.warsmash.viewer5.handlers.w3x.rendersim;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.util.WarsmashConstants;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.SimulationRenderComponent;

/**
 * The fire on a damaged building or machine, in three sizes by the life it has left. The size is looked at every few
 * seconds only, so a hit or a repair shows a moment later. Only the picture: the game knows nothing of it.
 */
final class UnitFire {
	static final int NONE = 0;
	static final int SMALL = 1;
	static final int MEDIUM = 2;
	static final int LARGE = 3;

	private static final float SMALL_FROM = 0.75f;
	private static final float MEDIUM_FROM = 0.5f;
	private static final float LARGE_FROM = 0.25f;

	private static final float SHORTEST_INTERVAL = 1.5f;
	private static final float LONGEST_INTERVAL = 3f;
	private static final float INTERVAL_PER_LIFE = 1f / 2000f;

	private static final War3ID[] HUMAN = arts("Xfhs", "Xfhm", "Xfhl");
	private static final War3ID[] ORC = arts("Xfos", "Xfom", "Xfol");
	private static final War3ID[] UNDEAD = arts("Xfus", "Xfum", "Xful");
	private static final War3ID[] NIGHT_ELF = arts("Xfns", "Xfnm", "Xfnl");

	private final War3ID[] arts;
	private int size = NONE;
	/** The Fire Quality the fire was lit at; a change relights it at once. */
	private int points = WarsmashConstants.MODEL_DETAIL_FIRE_POINTS;
	private boolean scheduled;
	private double nextCheck;
	private List<RenderSpellEffect> effects = Collections.emptyList();
	private SimulationRenderComponent sound = SimulationRenderComponent.DO_NOTHING;

	UnitFire(final War3ID[] arts) {
		this.arts = arts;
	}

	private static War3ID[] arts(final String small, final String medium, final String large) {
		return new War3ID[] { War3ID.fromString(small), War3ID.fromString(medium), War3ID.fromString(large) };
	}

	/**
	 * The art of the three sizes for a unit type, null for a type that never burns: only buildings and mechanical units
	 * do. The races without a fire of their own burn as the humans do.
	 */
	static War3ID[] artsOf(final boolean building, final String classifications, final String race) {
		if (!building && !isMechanical(classifications)) {
			return null;
		}
		switch (race == null ? "" : race.trim().toLowerCase(Locale.ROOT)) {
		case "orc":
			return ORC;
		case "undead":
			return UNDEAD;
		case "nightelf":
			return NIGHT_ELF;
		default:
			return HUMAN;
		}
	}

	private static boolean isMechanical(final String classifications) {
		if (classifications != null) {
			for (final String classification : classifications.split(",")) {
				if ("mechanical".equalsIgnoreCase(classification.trim())) {
					return true;
				}
			}
		}
		return false;
	}

	static int sizeAt(final float lifeFraction) {
		if (lifeFraction <= LARGE_FROM) {
			return LARGE;
		}
		if (lifeFraction <= MEDIUM_FROM) {
			return MEDIUM;
		}
		return lifeFraction <= SMALL_FROM ? SMALL : NONE;
	}

	/** Seconds of the game between two looks at the life. */
	static float checkInterval(final float maximumLife) {
		return Math.max(SHORTEST_INTERVAL,
				Math.min(LONGEST_INTERVAL, SHORTEST_INTERVAL + (maximumLife * INTERVAL_PER_LIFE)));
	}

	War3ID[] getArts() {
		return this.arts;
	}

	/** Has the next update look at the life, as for a unit of a loaded game, which burned already. */
	void checkNow() {
		this.scheduled = true;
		this.nextCheck = 0;
	}

	/**
	 * @param time   seconds of the game
	 * @param rising whether the building is being built for the first time: its fire stays as it is
	 */
	void update(final War3MapViewer map, final CUnit unit, final double time, final float lifeFraction,
			final float maximumLife, final boolean rising) {
		if ((this.points != WarsmashConstants.MODEL_DETAIL_FIRE_POINTS) && (this.size != NONE)) {
			final int burning = this.size;
			remove();
			light(map, unit, burning);
		}
		if (!this.scheduled) {
			this.scheduled = true;
			this.nextCheck = time + checkInterval(maximumLife);
			return;
		}
		if (time < this.nextCheck) {
			return;
		}
		this.nextCheck = time + checkInterval(maximumLife);
		if (rising) {
			return;
		}
		final int newSize = sizeAt(lifeFraction);
		if (newSize != this.size) {
			putOut();
			light(map, unit, newSize);
		}
	}

	private void light(final War3MapViewer map, final CUnit unit, final int newSize) {
		this.size = newSize;
		this.points = WarsmashConstants.MODEL_DETAIL_FIRE_POINTS;
		if ((newSize != NONE) && (this.points > 0)) {
			final War3ID art = this.arts[newSize - 1];
			this.effects = map.attachBuffArt(unit, art, this.points);
			this.sound = map.loopUnitSound(unit, art);
		}
	}

	/** The fire dies down; its smoke drifts off. */
	void putOut() {
		for (final RenderSpellEffect effect : this.effects) {
			effect.setAnimations(RenderSpellEffect.DEATH_ONLY, true);
		}
		forget();
	}

	/** Moves the fire to the points of the new model the unit has. */
	void modelReplaced(final War3MapViewer map, final CUnit unit) {
		if (this.size == NONE) {
			return;
		}
		final int burning = this.size;
		remove();
		light(map, unit, burning);
	}

	private void remove() {
		for (final RenderSpellEffect effect : this.effects) {
			effect.removeWithoutDeath();
		}
		forget();
	}

	private void forget() {
		this.effects = Collections.emptyList();
		this.sound.remove();
		this.sound = SimulationRenderComponent.DO_NOTHING;
		this.size = NONE;
	}
}
