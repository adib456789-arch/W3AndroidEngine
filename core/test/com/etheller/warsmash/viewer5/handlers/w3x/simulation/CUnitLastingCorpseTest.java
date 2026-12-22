package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.WarsmashConstants;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CRegenType;

/** A corpse its Graveyard keeps stays as it is; once the Graveyard lets it go it decays from that moment. */
class CUnitLastingCorpseTest {
	@Test
	void decaysOnlyAfterItIsLetGo() {
		final CGameplayConstants constants = TestObjects.allocate(CGameplayConstants.class);
		TestObjects.set(constants, "decayTime", 2f);
		final CSimulation game = TestObjects.allocate(CSimulation.class);
		TestObjects.set(game, "gameplayConstants", constants);
		TestObjects.set(game, "gameTurnTick", 700);
		final CUnitDeathState death = new CUnitDeathState();
		death.corpse = true;
		death.lastingCorpse = true;
		death.deathTurnTick = 10;
		final CUnit corpse = TestObjects.allocate(CUnit.class);
		TestObjects.set(corpse, "death", death);

		assertTrue(Float.isInfinite(corpse.getFleshDecayTime(game)));
		assertTrue(Float.isInfinite(corpse.getEndingDecayTime(game)));

		corpse.endLastingCorpse(game);

		assertEquals(2f, corpse.getFleshDecayTime(game));
		assertEquals(700, death.deathTurnTick);

		death.deathTurnTick = 5;
		corpse.endLastingCorpse(game);
		assertEquals(5, death.deathTurnTick);
	}

	@Test
	void aSuspendedCorpseIsHeldAndComesBackAsBones() {
		final CUnitDeathState death = new CUnitDeathState();
		final CSimulation game = TestObjects.allocate(CSimulation.class);
		TestObjects.set(game, "gameTurnTick", 300);
		final CUnit corpse = TestObjects.allocate(CUnit.class);
		TestObjects.set(corpse, "death", death);
		TestObjects.set(corpse, "unitType", TestObjects.allocate(CUnitType.class));

		corpse.suspendDecay(game, true);
		assertFalse(death.isDecayHeld(), "still falls");

		death.corpse = true;
		corpse.suspendDecay(game, true);
		assertTrue(death.isDecayHeld());

		corpse.suspendDecay(game, false);
		assertFalse(death.isDecayHeld());
		assertTrue(death.boneCorpse);
		assertEquals(300, death.deathTurnTick);
	}

	@Test
	void aUnitDeadBeforeTheGameStartsReadsJustAboveZeroOnceItStarts() {
		final CUnitDeathState death = new CUnitDeathState();
		death.diedTurnTick = 0;
		final CSimulation game = TestObjects.allocate(CSimulation.class);
		TestObjects.set(game, "gameTurnTick", 0);
		final CUnit corpse = deadFootman(death);

		assertEquals(0f, corpse.getScriptLife(game), "IsUnitDeadBJ holds in the map's main");
		TestObjects.set(game, "gameTurnTick", 1);
		assertEquals(0f, corpse.getScriptLife(game), "and at a 0 s timer");

		TestObjects.set(game, "gameTurnTick", 2);
		assertEquals(0.000025f, corpse.getScriptLife(game), 1e-9f, "a Footman, which regenerates 0.25 a second");
		assertFalse(corpse.getScriptLife(game) <= 0, "IsUnitDeadBJ no longer holds");
		assertTrue(corpse.getScriptLife(game) < 0.405f);

		TestObjects.set(corpse, "deadScriptLife", 0f);
		TestObjects.set(corpse, "deadScriptLifeTurnTick", 0);
		assertEquals(0.000025f, corpse.getScriptLife(game), 1e-9f, "the game sets its life over what main wrote");
		TestObjects.set(corpse, "deadScriptLifeTurnTick", 40);
		assertEquals(0f, corpse.getScriptLife(game), "what a script writes later is read back");
	}

	@Test
	void aUnitThatDiesInTheGameReadsZero() {
		final CUnitDeathState death = new CUnitDeathState();
		death.diedTurnTick = 40;
		final CSimulation game = TestObjects.allocate(CSimulation.class);
		TestObjects.set(game, "gameTurnTick", 400);
		final CUnit corpse = deadFootman(death);

		assertEquals(0f, corpse.getScriptLife(game));
		TestObjects.set(corpse, "deadScriptLife", 100f);
		TestObjects.set(corpse, "deadScriptLifeTurnTick", 40);
		assertEquals(100f, corpse.getScriptLife(game), "what a script writes is read back");
	}

	private static CUnit deadFootman(final CUnitDeathState death) {
		final CUnit corpse = TestObjects.allocate(CUnit.class);
		final CUnitType type = TestObjects.allocate(CUnitType.class);
		TestObjects.set(type, "lifeRegenType", CRegenType.ALWAYS);
		final CUnitStatsState stats = TestObjects.allocate(CUnitStatsState.class);
		stats.currentLifeRegenPerTick = 0.25f * WarsmashConstants.SIMULATION_STEP_TIME;
		TestObjects.set(corpse, "unitType", type);
		TestObjects.set(corpse, "stats", stats);
		TestObjects.set(corpse, "death", death);
		TestObjects.set(corpse, "deadScriptLife", Float.NaN);
		return corpse;
	}
}
