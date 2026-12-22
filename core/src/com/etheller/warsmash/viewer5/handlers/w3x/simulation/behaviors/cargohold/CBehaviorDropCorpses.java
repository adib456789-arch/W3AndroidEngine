package com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.cargohold;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.cargohold.CAbilityCargoHoldCorpses;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorCategory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorVisitor;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.timers.CTimer;

/**
 * Drop All Corpses. Measured on 1.29: the Meat Wagon stands and drops one corpse every half second, the first one after
 * half a second, until its hold is empty or it gets another order.
 */
public class CBehaviorDropCorpses implements CBehavior {
	private static final float DROP_INTERVAL = 0.5f;

	private final CUnit unit;
	private int lastDropTick;

	public CBehaviorDropCorpses(final CUnit unit) {
		this.unit = unit;
	}

	public CBehavior reset(final CSimulation game) {
		this.lastDropTick = game.getGameTurnTick();
		return this;
	}

	@Override
	public CBehavior update(final CSimulation game) {
		final CAbilityCargoHoldCorpses hold = this.unit.getFirstAbilityOfType(CAbilityCargoHoldCorpses.class);
		if ((hold != null) && !hold.isEmpty()) {
			if ((game.getGameTurnTick() - this.lastDropTick) < CTimer.ceilSteps(DROP_INTERVAL)) {
				return this;
			}
			this.lastDropTick = game.getGameTurnTick();
			hold.dropNextCorpse(game, this.unit);
			this.unit.notifyOrdersChanged();
			if (!hold.isEmpty()) {
				return this;
			}
		}
		return this.unit.pollNextOrderBehavior(game);
	}

	@Override
	public void begin(final CSimulation game) {
		this.unit.getUnitAnimationListener().playStopAnimation();
	}

	@Override
	public void end(final CSimulation game, final boolean interrupted) {
	}

	@Override
	public int getHighlightOrderId() {
		return OrderIds.unloadallcorpses;
	}

	@Override
	public boolean interruptable() {
		return true;
	}

	@Override
	public CBehaviorCategory getBehaviorCategory() {
		return CBehaviorCategory.SPELL;
	}

	@Override
	public <T> T visit(final CBehaviorVisitor<T> visitor) {
		return visitor.accept(this);
	}
}
