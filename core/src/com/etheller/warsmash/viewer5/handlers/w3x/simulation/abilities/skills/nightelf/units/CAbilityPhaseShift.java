package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.nightelf.units;

import com.etheller.warsmash.units.GameObject;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CReleaseCheats;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CWidget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.autocast.AutocastType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.autocast.CAutocastAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.CAbilityNoTargetSpellBase;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityPointTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.definitions.impl.AbstractCAbilityTypeDefinition;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CDamageFlags;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.attacks.listeners.CUnitAttackDamageTakenListener;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.COrderNoTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CDamageType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CEffectType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.AbilityTargetCheckReceiver;

/**
 * Phase Shift: while auto-cast is on, the first damage the unit takes casts it, and it can be cast by its order. The
 * unit is out of existence while the cast lasts: nothing can harm it, and any other order ends it.
 */
public class CAbilityPhaseShift extends CAbilityNoTargetSpellBase
		implements CAutocastAbility, CUnitAttackDamageTakenListener {
	private War3ID buffId;
	private boolean autoCastOn;
	private CUnit unit;

	public CAbilityPhaseShift(final int handleId, final War3ID alias) {
		super(handleId, alias);
	}

	@Override
	public int getBaseOrderId() {
		return OrderIds.phaseshift;
	}

	@Override
	public int getAutoCastOnOrderId() {
		return OrderIds.phaseshifton;
	}

	@Override
	public int getAutoCastOffOrderId() {
		return OrderIds.phaseshiftoff;
	}

	@Override
	public void populateData(final GameObject worldEditorAbility, final int level) {
		this.buffId = AbstractCAbilityTypeDefinition.getBuffId(worldEditorAbility, level);
	}

	@Override
	public void onAdd(final CSimulation game, final CUnit unit) {
		super.onAdd(game, unit);
		this.unit = unit;
		unit.addDamageTakenListener(this);
	}

	@Override
	public void onRemove(final CSimulation game, final CUnit unit) {
		unit.removeDamageTakenListener(this);
	}

	@Override
	public void onDamage(final CSimulation simulation, final CUnit attacker, final CUnit target,
			final CDamageFlags flags, final CDamageType weaponType, final float damage, final float bonusDamage,
			final float trueDamage) {
		if (this.autoCastOn && (trueDamage > 0) && !target.isDead() && canShift(simulation, target)) {
			target.order(simulation,
					new COrderNoTarget(target.getPlayerIndex(), getHandleId(), OrderIds.phaseshift, false), false);
		}
	}

	private boolean canShift(final CSimulation game, final CUnit caster) {
		final int manaCost = CReleaseCheats.manaCost(game, caster, getManaCost());
		return !isDisabled() && (getCooldownRemaining(game, caster) <= 0) && (caster.getMana() >= manaCost)
				&& (phaseBuffOn(caster) == null);
	}

	private static CBuffPhaseShift phaseBuffOn(final CUnit caster) {
		for (final CAbility ability : caster.getAbilities()) {
			if (ability instanceof CBuffPhaseShift) {
				return (CBuffPhaseShift) ability;
			}
		}
		return null;
	}

	/**
	 * Measured on 1.29: the cast is a channel. The unit is out of existence from the cast point until the duration is up
	 * or it is given another order, which ends the shift with the mana spent.
	 */
	@Override
	public boolean doEffect(final CSimulation simulation, final CUnit caster, final AbilityTarget target) {
		if (phaseBuffOn(caster) != null) {
			return false;
		}
		simulation.createTemporarySpellEffectOnUnit(caster, getAlias(), CEffectType.SPECIAL);
		caster.add(simulation, new CBuffPhaseShift(simulation.getHandleIdAllocator().createId(), this.buffId,
				getDurationForTarget(caster)));
		return true;
	}

	@Override
	public boolean doChannelTick(final CSimulation simulation, final CUnit caster, final AbilityTarget target) {
		return phaseBuffOn(caster) != null;
	}

	@Override
	public void doChannelEnd(final CSimulation game, final CUnit unit, final AbilityTarget target,
			final boolean interrupted) {
		final CBuffPhaseShift buff = phaseBuffOn(unit);
		if (buff != null) {
			unit.remove(game, buff);
		}
	}

	@Override
	public void setAutoCastOn(final CSimulation simulation, final CUnit caster, final boolean autoCastOn,
			final boolean notify) {
		this.autoCastOn = autoCastOn;
		if (notify) {
			caster.setAutocastAbility(simulation, autoCastOn ? this : null);
		}
	}

	@Override
	public boolean isAutoCastOn() {
		return this.autoCastOn;
	}

	@Override
	public AutocastType getAutocastType() {
		return AutocastType.NOAUTOCASTBEHAVIOR;
	}

	@Override
	public void checkCanAutoTarget(final CSimulation game, final CUnit unit, final int playerIndex, final int orderId,
			final CWidget target, final AbilityTargetCheckReceiver<CWidget> receiver) {
		receiver.orderIdNotAccepted();
	}

	@Override
	public void checkCanAutoTarget(final CSimulation game, final CUnit unit, final int playerIndex, final int orderId,
			final AbilityPointTarget target, final AbilityTargetCheckReceiver<AbilityPointTarget> receiver) {
		receiver.orderIdNotAccepted();
	}

	@Override
	public void checkCanAutoTargetNoTarget(final CSimulation game, final CUnit unit, final int playerIndex,
			final int orderId, final AbilityTargetCheckReceiver<Void> receiver) {
		receiver.orderIdNotAccepted();
	}
}
