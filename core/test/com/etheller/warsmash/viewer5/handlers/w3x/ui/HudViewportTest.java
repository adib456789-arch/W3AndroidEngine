package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;

class HudViewportTest {
	private GL20 oldGl;
	private Graphics oldGraphics;

	@BeforeEach
	void screen() {
		this.oldGl = Gdx.gl;
		this.oldGraphics = Gdx.graphics;
		Gdx.gl = stub(GL20.class);
		Gdx.graphics = stub(Graphics.class);
	}

	@AfterEach
	void restore() {
		Gdx.gl = this.oldGl;
		Gdx.graphics = this.oldGraphics;
	}

	private static <T> T stub(final Class<T> type) {
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] { type }, (proxy, method,
				args) -> {
			final Class<?> result = method.getReturnType();
			return result == int.class ? (Object) 0 : result == boolean.class ? (Object) false
					: result == float.class ? (Object) 0f : null;
		}));
	}

	private static HudViewport viewport(final boolean stretched, final float requested, final int width,
			final int height) {
		final HudViewport viewport = new HudViewport(1600, 1200, new OrthographicCamera() {
			@Override
			public void update(final boolean updateFrustum) {
				// The matrices need the native library.
			}
		});
		viewport.setStretched(stretched);
		viewport.setRequestedScale(requested);
		viewport.update(width, height, false);
		return viewport;
	}

	/** The stretched console is as wide as the screen at its own size, so a larger one would lose both its sides. */
	@Test
	void theWholeStretchedConsoleStaysOnTheScreen() {
		for (final int[] screen : new int[][] { { 1600, 720 }, { 1920, 1080 }, { 1024, 768 } }) {
			for (final float requested : new float[] { 1, 1.2f, 1.5f }) {
				final HudViewport viewport = viewport(true, requested, screen[0], screen[1]);
				assertEquals(1600, viewport.getWorldWidth(), 0.01f);
				assertEquals(1200, viewport.getWorldHeight(), 0.01f);
				assertEquals(1, viewport.getScale(), 0.0001f);
			}
		}
	}

	@Test
	void theCenteredConsoleGrowsAsFarAsTheScreenIsWide() {
		assertEquals(1.2f, viewport(false, 1.2f, 1600, 720).getScale(), 0.0001f);
		assertEquals(1, viewport(false, 1.2f, 1024, 768).getScale(), 0.0001f);
		assertTrue(viewport(false, 1.5f, 1920, 1080).getWorldWidth() >= 1600);
	}
}
