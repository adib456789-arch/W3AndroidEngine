package com.etheller.warsmash.viewer5.handlers.w3x.rendersim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxComplexInstance;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxModel;
import com.etheller.warsmash.viewer5.handlers.mdx.Sequence;
import com.etheller.warsmash.viewer5.handlers.w3x.AnimationTokens.PrimaryTag;
import com.etheller.warsmash.viewer5.handlers.w3x.SequenceUtils;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderWidget.UnitAnimationListenerImpl;
import com.hiveworkshop.rms.parsers.mdlx.MdlxSequence;

/** What a unit a script creates shows first: it stands, or shows its birth when its model has no way to stand. */
class UnitWithoutStandTest {
	private MdxComplexInstance instance;

	@BeforeEach
	void makeInstance() {
		this.instance = TestObjects.allocate(MdxComplexInstance.class);
		// allocate skips the field initializers that give these lists.
		this.instance.lights = new ArrayList<>();
		this.instance.attachments = new ArrayList<>();
		this.instance.particleEmitters = new ArrayList<>();
		this.instance.particleEmitters2 = new ArrayList<>();
		this.instance.ribbonEmitters = new ArrayList<>();
		this.instance.eventObjectEmitters = new ArrayList<>();
	}

	private UnitAnimationListenerImpl unitWith(final String... sequenceNames) {
		final List<Sequence> sequences = new ArrayList<>();
		for (final String name : sequenceNames) {
			final MdlxSequence sequence = new MdlxSequence();
			sequence.name = name;
			sequence.interval = new long[] { 0, 1000 };
			sequences.add(new Sequence(sequence));
		}
		final MdxModel model = TestObjects.allocate(MdxModel.class);
		model.sequences = sequences;
		TestObjects.set(model, "ok", true);
		TestObjects.set(this.instance, "model", model);
		this.instance.sequence = -1;
		return new UnitAnimationListenerImpl(this.instance, 1, 1);
	}

	@Test
	void standsWithoutItsBirth() {
		unitWith("Birth", "Stand").playAnimation(false, PrimaryTag.STAND, SequenceUtils.EMPTY, 1, true);
		assertEquals(1, this.instance.sequence);
	}

	@Test
	void effectModelShowsItsBirth() {
		unitWith("Death", "Birth").playAnimation(false, PrimaryTag.STAND, SequenceUtils.EMPTY, 1, true);
		assertEquals(1, this.instance.sequence);
	}

	@Test
	void standAskedForLaterDoesNotRepeatTheBirth() {
		final UnitAnimationListenerImpl unit = unitWith("Birth", "Death");
		unit.playAnimation(true, PrimaryTag.DEATH, SequenceUtils.EMPTY, 1, true);
		unit.playAnimation(true, PrimaryTag.STAND, SequenceUtils.EMPTY, 1, true);
		assertEquals(1, this.instance.sequence);
	}
}
