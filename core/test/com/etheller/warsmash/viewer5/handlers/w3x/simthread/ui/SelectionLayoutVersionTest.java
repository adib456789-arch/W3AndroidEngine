package com.etheller.warsmash.viewer5.handlers.w3x.simthread.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.UiFrameState;

/**
 * The panel is laid out at once when the selection changes, from a frame that still describes the one before; only a
 * new layout version tells it that the frame with the new selection has come.
 */
class SelectionLayoutVersionTest {
	private static final int LEAD = 100;

	private final UiFrameWriter writer = TestObjects.allocate(UiFrameWriter.class);

	/** A frame of the units from LEAD on, all with the lead's card. */
	private int versionOf(final int... selected) {
		final UiFrameState ui = new UiFrameState();
		ui.activeUnit = LEAD;
		ui.commandCard.unitHandle = LEAD;
		ui.selectedCount = selected.length;
		for (int i = 0; i < selected.length; i++) {
			ui.selected[i] = selected[i];
			ui.selectedDetails[i].unitHandle = selected[i];
			ui.selectedDetails[i].typeId = 7;
		}
		this.writer.stampLayout(ui, 0);
		return ui.commandCard.layoutVersion;
	}

	@Test
	void fewerUnitsUnderTheSameLeadAreANewLayout() {
		final int many = versionOf(LEAD, 101, 102, 103);
		final int few = versionOf(LEAD, 101);
		final int one = versionOf(LEAD);
		assertNotEquals(many, few);
		assertNotEquals(few, one);
		assertNotEquals(one, versionOf(LEAD, 101, 102, 103));
	}

	@Test
	void anotherUnitInTheSamePlaceIsANewLayout() {
		assertNotEquals(versionOf(LEAD, 101), versionOf(LEAD, 102));
	}

	@Test
	void theSameSelectionKeepsItsLayout() {
		assertEquals(versionOf(LEAD, 101, 102), versionOf(LEAD, 101, 102));
	}

	@Test
	void aSelectedUnitThatChangesItsTypeIsANewLayout() {
		final int before = versionOf(LEAD, 101);
		final UiFrameState ui = new UiFrameState();
		ui.commandCard.unitHandle = LEAD;
		ui.selectedCount = 2;
		ui.selected[0] = LEAD;
		ui.selected[1] = 101;
		ui.selectedDetails[0].typeId = 7;
		ui.selectedDetails[1].typeId = 8;
		this.writer.stampLayout(ui, 0);
		assertNotEquals(before, ui.commandCard.layoutVersion);
	}
}
