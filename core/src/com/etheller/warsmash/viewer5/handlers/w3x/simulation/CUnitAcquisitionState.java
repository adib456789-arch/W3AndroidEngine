package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import java.util.Set;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.neutral.creeps.ArrivalWatch;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.unit.StateModBuff;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.SimulationRenderComponentModel;

final class CUnitAcquisitionState {
	int nextIdleAutocastScanTick;
	int nextIdleAcquireScanTick;
	/** Measured on 1.29: a unit that gave up an attack on a unit it cannot reach looks again only after a while. */
	int idleLookHeldUntilTick;
	/** The unit no way was found to, with where both stood then; until that time it is not searched for again. */
	int unreachableUntilTick;
	int unreachableHandleId;
	float unreachableFromX;
	float unreachableFromY;
	float unreachableX;
	float unreachableY;
	int nextRetargetScanTick;
	int firstIdleAcquireScanTick;
	int nextCreepCastTick;
	boolean creepCastFighting;
	int creepCastOpeningTick = Integer.MIN_VALUE;
	boolean creepCastOpened;
	int creepCastBeatOrigin = Integer.MIN_VALUE;
	boolean creepCastAfterWhirl;
	int creepCastThinks;
	Set<Integer> creepCastOnce;
	ArrivalWatch creepCastWatch;
	StateModBuff naturalSleep;
	SimulationRenderComponentModel naturalSleepEffect;
	int lastWakeTick = Integer.MIN_VALUE / 2;
	int nextStructureScanTick;
	boolean structureHeld;
}
