package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import com.etheller.warsmash.util.War3ID;

/**
 * The passive item abilities whose target art a unit wears as long as it has them. Maps give a weapon or a shield its
 * model on the hero this way. The other passive item abilities either show no art or show it themselves.
 */
final class CItemAbilityArt {
	private static final Set<War3ID> SHOWN = Collections.unmodifiableSet(new HashSet<>(Arrays.asList( //
			War3ID.fromString("AIde"), // defense
			War3ID.fromString("AIat"), // attack damage
			War3ID.fromString("AIas"), // attack speed
			War3ID.fromString("AIab"), // attributes
			War3ID.fromString("AIml"), // life
			War3ID.fromString("AImm"), // mana
			War3ID.fromString("AIms"), // movement speed
			War3ID.fromString("AIrm"), // mana regeneration
			War3ID.fromString("Arel"), // life regeneration
			War3ID.fromString("AIsr"), // spell damage reduction
			War3ID.fromString("AIva")))); // life steal

	private CItemAbilityArt() {
	}

	static boolean isShown(final War3ID code) {
		return SHOWN.contains(code);
	}
}
