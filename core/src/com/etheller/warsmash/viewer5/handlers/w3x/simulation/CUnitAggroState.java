package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;

final class CUnitAggroState {
	int nextCallForHelpTick;
	CUnit pendingAttackBackSource;
	CUnit pendingSpellAnswerSource;
	CUnit spellMissileSource;
	boolean pendingAttackBackWasHit;
	boolean pendingAttackBackHelp;
	// The current fight began as an answer to a call for help, not as the unit's own acquisition.
	boolean fightFromHelpCall;
	boolean pendingAttackBackFromArea;
	int fleeMoveResetCount = -1;
	/** The attack-move under way is a flight, not an order given to the unit. */
	boolean fleeingOnAttackMove;
	CUnit.CreepCamp creepCamp;
	boolean guarding;
	boolean guardPositionRemoved;
	float guardX;
	float guardY;
	int lastCombatTick;
	int lastHurtTick = Integer.MIN_VALUE / 2;
	CUnit hitCastSource;
	int hitCastTick = Integer.MIN_VALUE / 2;
	int guardReturn = CUnit.GUARD_RETURN_NONE;
	boolean guardEngaged;
	int guardAwayTick = -1;
	boolean wanderer;
	boolean postSet;
	boolean postFight;
	boolean postFightFromArea;
	int nextSpellHelpTick;
	int idleChannelLooks;
	/** The units within the range of each spell that a computer player's unit casts on those who come near. */
	Map<CAbility, List<CUnit>> spellRangeUnits;
	int spellRangeAbilities;

	void addSpellRange(final CAbility ability) {
		if (this.spellRangeUnits == null) {
			this.spellRangeUnits = new LinkedHashMap<>();
		}
		this.spellRangeUnits.computeIfAbsent(ability, (key) -> new ArrayList<>());
	}
}
