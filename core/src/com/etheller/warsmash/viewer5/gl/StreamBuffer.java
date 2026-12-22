package com.etheller.warsmash.viewer5.gl;

import java.nio.ByteBuffer;
import java.util.Arrays;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.GL30;

/**
 * Vertex buffers written many times a frame, such as the particles of every model drawn. Each write gets its own
 * buffer, reused only some frames later when the GPU is done with it, so the driver neither gives it fresh storage
 * nor waits for draws still reading it.
 */
public final class StreamBuffer {
	private static final int FRAMES = 3;

	private final GL30 gl;
	private final int[][] buffers = new int[FRAMES][0];
	private final int[][] capacities = new int[FRAMES][0];
	private int frame = -1;
	private int slot;
	private int used;
	private int current;

	public StreamBuffer(final GL30 gl) {
		this.gl = gl;
	}

	/**
	 * Writes the first bytes of the data into a buffer of its own and leaves it bound.
	 */
	public void write(final ByteBuffer data, final int bytes, final int frame) {
		final GL30 gl = this.gl;
		if (frame != this.frame) {
			this.frame = frame;
			this.slot = Math.floorMod(frame, FRAMES);
			this.used = 0;
		}
		int[] buffers = this.buffers[this.slot];
		int[] capacities = this.capacities[this.slot];
		if (this.used == buffers.length) {
			final int size = Math.max(16, buffers.length * 2);
			buffers = this.buffers[this.slot] = Arrays.copyOf(buffers, size);
			capacities = this.capacities[this.slot] = Arrays.copyOf(capacities, size);
			for (int i = this.used; i < size; i++) {
				buffers[i] = gl.glGenBuffer();
			}
		}
		final int index = this.used++;
		this.current = buffers[index];
		gl.glBindBuffer(GL20.GL_ARRAY_BUFFER, this.current);
		data.position(0);
		data.limit(bytes);
		if (bytes > capacities[index]) {
			capacities[index] = Math.max(bytes, capacities[index] * 2);
			gl.glBufferData(GL20.GL_ARRAY_BUFFER, capacities[index], null, GL20.GL_DYNAMIC_DRAW);
		}
		gl.glBufferSubData(GL20.GL_ARRAY_BUFFER, 0, bytes, data);
		data.clear();
	}

	public void bind() {
		this.gl.glBindBuffer(GL20.GL_ARRAY_BUFFER, this.current);
	}

	public void dispose() {
		for (final int[] buffers : this.buffers) {
			for (final int buffer : buffers) {
				this.gl.glDeleteBuffer(buffer);
			}
		}
	}
}
