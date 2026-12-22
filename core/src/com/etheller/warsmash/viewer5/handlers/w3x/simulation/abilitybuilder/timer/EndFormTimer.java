package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.timer;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.buff.ABTimedTransformationBuff;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.timers.CTimer;

/** Ends a timed form whose buff was taken away before the form's time was over. */
public class EndFormTimer extends CTimer {
	private final ABTimedTransformationBuff form;
	private final CUnit unit;
	private final War3ID formTypeId;

	public EndFormTimer(final ABTimedTransformationBuff form, final CUnit unit, final War3ID formTypeId,
			final float timeLeft) {
		this.form = form;
		this.unit = unit;
		this.formTypeId = formTypeId;
		this.setRepeats(false);
		this.setTimeoutTime(timeLeft);
	}

	@Override
	public void onFire(final CSimulation game) {
		if (!this.unit.isRemovedFromGame() && this.formTypeId.equals(this.unit.getTypeId())) {
			this.form.endFormWithoutBuff(game, this.unit);
		}
	}
}
