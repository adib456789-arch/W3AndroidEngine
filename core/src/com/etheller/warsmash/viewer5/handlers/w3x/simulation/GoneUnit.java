package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import java.lang.ref.WeakReference;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.save.SavedTransient;

/**
 * What the handle table keeps of a unit that left the game while a script's local variable still pointed at it: its
 * id stays taken for good, as in 1.29, and a script may still read the id back as a handle. The unit itself, with its
 * behaviors and abilities, is only kept while something else holds it. Once nothing does, no script can tell it from
 * another unit that is gone and has its id, since every native reads both as none; such a one is made when asked for.
 */
final class GoneUnit {
	private final int handleId;
	private final int playerIndex;
	private final War3ID typeId;
	private final CUnitType unitType;
	@SavedTransient
	private WeakReference<CUnit> unit;
	/** Set only while the game is written to a save, which holds the unit for the other objects that name it. */
	private CUnit saved;

	GoneUnit(final CUnit unit) {
		this.handleId = unit.getHandleId();
		this.playerIndex = unit.getPlayerIndex();
		this.typeId = unit.getTypeId();
		this.unitType = unit.getUnitType();
		this.unit = new WeakReference<>(unit);
	}

	/** Whether the id of the unit stays taken and nothing in the game is done with the unit any more. */
	static boolean isFor(final Object handle) {
		if (!(handle instanceof CUnit)) {
			return false;
		}
		final CUnit unit = (CUnit) handle;
		return unit.isRemovedFromGame() && unit.isHandleIdKept();
	}

	CUnit get() {
		CUnit held = this.saved != null ? this.saved : this.unit == null ? null : this.unit.get();
		if (held == null) {
			held = CUnit.gone(this.handleId, this.playerIndex, this.typeId, this.unitType);
			this.unit = new WeakReference<>(held);
		}
		return held;
	}

	void beginSave() {
		this.saved = this.unit == null ? null : this.unit.get();
	}

	/** After a save, and after a loaded game is whole. */
	void endSave() {
		if (this.saved != null) {
			this.unit = new WeakReference<>(this.saved);
			this.saved = null;
		}
	}
}
