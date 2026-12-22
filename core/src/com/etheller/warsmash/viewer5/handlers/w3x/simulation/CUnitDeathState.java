package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.save.SavedDefault;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.buff.ABTimedTransformationBuff;

final class CUnitDeathState {
	int deathTurnTick;
	/** The game turn the unit was killed on; unlike deathTurnTick it does not move when the body lies down. */
	int killedTurnTick;
	/** The game turn the unit last died or became a corpse on, which decides the life a script reads of it. */
	@SavedDefault("2147483647")
	int diedTurnTick = Integer.MAX_VALUE;
	boolean raisable;
	boolean decays;
	boolean corpse;
	boolean boneCorpse;
	boolean freshCorpse;
	/** A corpse that lies until it is used and never decays (the Graveyard's). */
	boolean lastingCorpse;
	boolean decaySuspended;
	boolean falseDeath;
	boolean animatedCorpse = false;
	boolean explodesOnDeath;
	War3ID explodesOnDeathBuffId;
	/** The timed form a hero died in, which it has until it is revived. */
	ABTimedTransformationBuff formUntilRevived;

	boolean isDecayHeld() {
		return this.lastingCorpse || this.decaySuspended;
	}
}
