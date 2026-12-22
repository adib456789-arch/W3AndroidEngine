package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;
import com.etheller.warsmash.parsers.fdf.frames.SpriteFrame;
import com.etheller.warsmash.parsers.fdf.frames.TextureFrame;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.command.CommandCardCommandListener;

class CommandCardIconEmptyTest {
	private int clicks;

	private CommandCardIcon itemButton() {
		final CommandCardIcon icon = new CommandCardIcon("item", null, new CommandCardCommandListener() {
			@Override
			public void openMenu(final int orderId) {
				CommandCardIconEmptyTest.this.clicks++;
			}

			@Override
			public void onClick(final int abilityHandleId, final int orderId, final boolean rightClick) {
				CommandCardIconEmptyTest.this.clicks++;
			}
		});
		icon.set(new TextureFrame("icon", null, false, null), null, new SpriteFrame("cooldown", null, null, null), null,
				null, null);
		icon.setCommandButtonData(null, 0, OrderIds.itemuse00, 1, true, false, false, "Potion", "", '\0', 0, 0, 0, 0,
				false, 0, 0, -1);
		return icon;
	}

	@Test
	void anItemButtonPressesItsItem() {
		final CommandCardIcon icon = itemButton();
		assertTrue(icon.isUsable());
		icon.onClick(Input.Buttons.LEFT);
		icon.onClick(Input.Buttons.RIGHT);
		assertEquals(2, this.clicks);
	}

	@Test
	void anEmptiedButtonPressesNothing() {
		final CommandCardIcon icon = itemButton();
		icon.clear();
		assertFalse(icon.isUsable());
		assertFalse(icon.isVisible());
		icon.onClick(Input.Buttons.LEFT);
		icon.onClick(Input.Buttons.RIGHT);
		assertEquals(0, this.clicks);
	}
}
