package com.etheller.warsmash.viewer5.handlers.w3x.simthread;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.IntMap;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.SimulationRenderComponentModel;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.SimulationRenderController;

/** What an id names is kept while it shows and can be ended, not after. */
class RenderEventPlayerFinishedTest {
	private static final class Effect implements SimulationRenderComponentModel {
		private boolean over;
		private int removed;
		private float height;

		@Override
		public void remove() {
			this.removed++;
		}

		@Override
		public void setHeight(final float height) {
			this.height = height;
		}

		@Override
		public boolean isOver() {
			return this.over;
		}
	}

	private final List<Effect> made = new ArrayList<>();
	private final RenderEventPlayer player = new RenderEventPlayer((SimulationRenderController) Proxy.newProxyInstance(
			getClass().getClassLoader(), new Class<?>[] { SimulationRenderController.class }, (proxy, method, args) -> {
				final Effect effect = new Effect();
				this.made.add(effect);
				return effect;
			}), null, null, null);

	private void play(final int code, final int id, final float f0) {
		final RenderEvent event = new RenderEvent();
		event.code = code;
		event.a = id;
		event.c = RenderEventPlayer.NO_ID;
		event.f0 = f0;
		this.player.play(event);
	}

	private int kept() {
		return ((IntMap<?>) TestObjects.get(this.player, "proxied")).size;
	}

	@Test
	void finishedEffectsAreDroppedAndOthersStillAnswer() {
		for (int i = 0; i < 5000; i++) {
			play(RenderCallCodes.EFFECT_ON_POINT, i, 0);
			this.made.get(i).over = (i % 100) != 0;
		}
		assertTrue(kept() < 260, "kept " + kept());
		for (int i = 0; i < 5000; i += 100) {
			play(RenderCallCodes.COMPONENT_SET_HEIGHT, i, 7);
			assertEquals(7, this.made.get(i).height);
			play(RenderCallCodes.COMPONENT_REMOVE, i, 0);
			play(RenderCallCodes.COMPONENT_REMOVE, i, 0);
			assertEquals(1, this.made.get(i).removed);
		}
	}
}
