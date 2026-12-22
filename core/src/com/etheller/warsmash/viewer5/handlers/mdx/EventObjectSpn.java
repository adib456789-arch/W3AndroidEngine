package com.etheller.warsmash.viewer5.handlers.mdx;

import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import com.etheller.warsmash.viewer5.EmittedObject;
import com.etheller.warsmash.viewer5.Scene;

public class EventObjectSpn extends EmittedObject<MdxComplexInstance, EventObjectSpnEmitter> {
	private static final Vector3 worldLocationHeap = new Vector3();
	private static final Quaternion worldRotationHeap = new Quaternion();
	private static final Vector3 worldScaleHeap = new Vector3();
	private MdxComplexInstance internalInstance;

	public EventObjectSpn(final EventObjectSpnEmitter emitter) {
		super(emitter);

		this.internalInstance = createInstance(emitter);
	}

	private static MdxComplexInstance createInstance(final EventObjectSpnEmitter emitter) {
		return (MdxComplexInstance) emitter.emitterObject.internalModel.addInstance();
	}

	@Override
	protected void bind(final int flags) {
		final EventObjectSpnEmitter emitter = this.emitter;
		final MdxComplexInstance instance = emitter.instance;
		final Scene scene = instance.scene;
		final MdxNode node = instance.nodes[emitter.emitterObject.index];
		if (this.internalInstance == null) {
			this.internalInstance = createInstance(emitter);
		}
		final MdxComplexInstance internalInstance = this.internalInstance;

		internalInstance.setSequence(0);
		internalInstance.setTransformation(node.getWorldLocation(worldLocationHeap),
				node.getWorldRotation(worldRotationHeap), node.getWorldScale(worldScaleHeap));
		internalInstance.show();

		scene.addInstance(internalInstance);

		this.health = 1;
	}

	@Override
	public void update(final float dt) {
		final MdxComplexInstance instance = this.internalInstance;
		final MdxModel model = (MdxModel) instance.model;

		// Once the sequence finishes, this event object dies and lets go of the model that spawned it, which may be long
		// removed; a model without sequences has nothing to play. An animation played once stops a frame short of its end.
		if (model.getSequences().isEmpty() || instance.sequenceEnded) {
			this.health = 0;

			if ((instance.scene != null) && instance.scene.leaveParticles(instance)) {
				// The scene takes it away with its last particle.
				this.internalInstance = null;
			}
			else {
				instance.detach();
			}
		}
	}

}
