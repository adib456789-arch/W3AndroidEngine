package com.etheller.warsmash.viewer5.handlers.mdx;

import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.etheller.warsmash.viewer5.EmittedObject;
import com.etheller.warsmash.viewer5.GroundSplats;
import com.etheller.warsmash.viewer5.Texture;

public class EventObjectUbr
		extends EmittedObject<MdxComplexInstance, EventObjectEmitter<EventObjectEmitterObject, EventObjectUbr>> {
	private static final Matrix4 worldMatrixHeap = new Matrix4();
	private static final Vector3 vertexHeap = new Vector3();

	public final float[] vertices = new float[12];
	/** The splat on the map's ground that shows this one, or null when it is drawn as a flat quad. */
	Object groundSplat;

	public EventObjectUbr(final EventObjectEmitter<EventObjectEmitterObject, EventObjectUbr> emitter) {
		super(emitter);
	}

	@Override
	protected void bind(final int flags) {
		final EventObjectEmitter<EventObjectEmitterObject, EventObjectUbr> emitter = this.emitter;
		final MdxComplexInstance instance = emitter.instance;
		final EventObjectEmitterObject emitterObject = emitter.emitterObject;
		final float[] vertices = this.vertices;
		final float scale = emitterObject.scale;
		final MdxNode node = instance.nodes[emitterObject.index];
		final Matrix4 worldMatrix = node.getWorldMatrix(worldMatrixHeap);
		final Vector3 pivot = node.pivot;

		this.health = emitterObject.lifeSpan;

		vertexHeap.x = pivot.x + scale;
		vertexHeap.y = pivot.y + scale;
		vertexHeap.z = 1;
		vertexHeap.prj(worldMatrix);
		vertices[0] = vertexHeap.x;
		vertices[1] = vertexHeap.y;
		vertices[2] = vertexHeap.z;

		vertexHeap.x = pivot.x - scale;
		vertexHeap.y = pivot.y + scale;
		vertexHeap.z = 1;
		vertexHeap.prj(worldMatrix);
		vertices[3] = vertexHeap.x;
		vertices[4] = vertexHeap.y;
		vertices[5] = vertexHeap.z;

		vertexHeap.x = pivot.x - scale;
		vertexHeap.y = pivot.y - scale;
		vertexHeap.z = 1;
		vertexHeap.prj(worldMatrix);
		vertices[6] = vertexHeap.x;
		vertices[7] = vertexHeap.y;
		vertices[8] = vertexHeap.z;

		vertexHeap.x = pivot.x + scale;
		vertexHeap.y = pivot.y - scale;
		vertexHeap.z = 1;
		vertexHeap.prj(worldMatrix);
		vertices[9] = vertexHeap.x;
		vertices[10] = vertexHeap.y;
		vertices[11] = vertexHeap.z;

		layOnGround(instance, emitterObject);
	}

	/**
	 * A flat quad at the height of the model's node is cut by the ground where it slopes up and floats where it falls;
	 * the game lays an ubersplat on the terrain as it lies, so it is handed to the map's ground when there is one.
	 */
	private void layOnGround(final MdxComplexInstance instance, final EventObjectEmitterObject emitterObject) {
		final GroundSplats ground = emitterObject.model.viewer.groundSplats;
		final Texture texture = emitterObject.internalTexture;
		if ((ground == null) || (texture == null)) {
			return;
		}
		Texture finalTexture = instance.textureMapper.get(texture);
		if (finalTexture == null) {
			finalTexture = texture;
		}
		final float[] vertices = this.vertices;
		final float x = (vertices[0] + vertices[6]) / 2;
		final float y = (vertices[1] + vertices[7]) / 2;
		final float halfSize = Math.max(Math.abs(vertices[0] - vertices[6]), Math.abs(vertices[1] - vertices[7])) / 2;
		this.groundSplat = ground.add(instance.scene, finalTexture, x, y, halfSize, emitterObject.blendSrc,
				emitterObject.blendDst);
		if (this.groundSplat != null) {
			// The emitter still draws its quads; this one has no area.
			for (int i = 0; i < 12; i += 3) {
				vertices[i] = x;
				vertices[i + 1] = y;
				vertices[i + 2] = vertices[2];
			}
			applyColor(ground, emitterObject);
		}
	}

	/** The colour of the particle shader's ubersplat: in, held, out over the three intervals. */
	private void applyColor(final GroundSplats ground, final EventObjectEmitterObject emitterObject) {
		final float[] times = emitterObject.intervalTimes;
		final float[][] colors = emitterObject.colors;
		final float age = emitterObject.lifeSpan - this.health;
		final float[] from;
		final float[] to;
		final float mix;
		if (age < times[0]) {
			from = colors[0];
			to = colors[1];
			mix = times[0] > 0 ? age / times[0] : 1;
		}
		else if (age < (times[0] + times[1])) {
			from = colors[1];
			to = colors[1];
			mix = 0;
		}
		else {
			from = colors[1];
			to = colors[2];
			mix = times[2] > 0 ? Math.min(1, (age - times[0] - times[1]) / times[2]) : 1;
		}
		ground.setColor(this.groundSplat, channel(from, to, 0, mix), channel(from, to, 1, mix),
				channel(from, to, 2, mix), channel(from, to, 3, mix));
	}

	private static float channel(final float[] from, final float[] to, final int i, final float mix) {
		return Math.max(0, Math.min(1, (from[i] + ((to[i] - from[i]) * mix)) / 255f));
	}

	@Override
	public void update(final float dt) {
		this.health -= dt;
		if (this.groundSplat != null) {
			applyColor(this.emitter.instance.model.viewer.groundSplats, this.emitter.emitterObject);
		}
	}

	void removeFromGround() {
		if (this.groundSplat != null) {
			final GroundSplats ground = this.emitter.emitterObject.model.viewer.groundSplats;
			if (ground != null) {
				ground.remove(this.groundSplat);
			}
			this.groundSplat = null;
		}
	}
}
