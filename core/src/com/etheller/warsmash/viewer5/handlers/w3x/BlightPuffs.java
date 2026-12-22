package com.etheller.warsmash.viewer5.handlers.w3x;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;

import com.etheller.warsmash.units.Element;
import com.etheller.warsmash.util.RenderMathUtils;
import com.etheller.warsmash.util.Vector4;
import com.etheller.warsmash.viewer5.WorldScene.FogFilter;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxComplexInstance;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxModel;
import com.etheller.warsmash.viewer5.handlers.mdx.Sequence;
import com.etheller.warsmash.viewer5.handlers.mdx.SequenceLoopMode;
import com.etheller.warsmash.viewer5.handlers.w3x.AnimationTokens.PrimaryTag;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.Terrain;

/**
 * The puffs of green mist over blight, as the data's [Blight] section has them: every PuffInterval each blighted
 * corner of the ground in view starts one with a chance of PuffChance percent; a puff stands for at least
 * PuffDuration, then plays its death and goes. They are only something to see: the simulation knows nothing of them
 * and a saved game does not keep them.
 */
public final class BlightPuffs {
	/** The ground is looked at in squares of this many cells a side, each one in view or not as a whole. */
	static final int CHUNK_CELLS = 4;
	/** Room around a square's lowest and highest corner for the puff's own size. */
	private static final float CHUNK_HEIGHT_MARGIN = 128;

	static final int STATE_NEW = 0;
	static final int STATE_STANDING = 1;
	static final int STATE_DYING = 2;

	/** What the puffs need to know of the ground, apart from the terrain so the rules can be tested alone. */
	interface Ground {
		int columns();

		int rows();

		boolean isBlighted(int x, int y);

		boolean isChunkInView(int chunkX, int chunkY);
	}

	final String modelPath;
	final int intervalMillis;
	final int durationMillis;
	final float chance;
	private final DoubleSupplier random;
	private int sinceRollMillis;
	private int round;
	private int[] rolledInRound = new int[0];
	private final List<Puff> puffs = new ArrayList<>();
	private MdxModel model;
	private boolean modelAsked;
	private float[] chunkLowest;
	private float[] chunkHighest;
	private final TerrainGround terrainGround = new TerrainGround();
	private War3MapViewer viewer;

	BlightPuffs(final String modelPath, final int intervalMillis, final int durationMillis, final float chance,
			final DoubleSupplier random) {
		this.modelPath = modelPath;
		this.intervalMillis = intervalMillis;
		this.durationMillis = durationMillis;
		this.chance = chance;
		this.random = random;
	}

	/** The puffs the data asks for, or null when its [Blight] section names no puff model. */
	static BlightPuffs fromData(final Element blight) {
		if (blight == null) {
			return null;
		}
		final String model = blight.getField("PuffModel");
		if ((model == null) || model.isEmpty() || MapViewerEffects.isNoModelPath(model)) {
			return null;
		}
		final Random random = new Random();
		// The data gives the chance in percent.
		return new BlightPuffs(model, blight.getFieldValue("PuffInterval"), blight.getFieldValue("PuffDuration"),
				blight.getFieldFloatValue("PuffChance") * 0.01f, random::nextDouble);
	}

	int getPuffCount() {
		return this.puffs.size();
	}

	/** Steps the puffs on and, once an interval has passed, starts new ones on the blight in view. */
	void update(final War3MapViewer viewer, final float deltaTime) {
		// Time is counted in whole milliseconds per frame, as the timers of the original are.
		final int deltaMillis = (int) (deltaTime * 1000);
		this.viewer = viewer;
		final FogFilter fog = viewer.worldScene.fogFilter;
		for (int i = this.puffs.size() - 1; i >= 0; i--) {
			final Puff puff = this.puffs.get(i);
			// A puff the fog hides waits as it is, and goes on once it is seen again.
			if ((fog != null) && (puff.instance != null)
					&& !fog.isVisible(puff.instance.worldLocation.x, puff.instance.worldLocation.y)) {
				continue;
			}
			if (puff.step(this, deltaMillis)) {
				final int last = this.puffs.size() - 1;
				this.puffs.set(i, this.puffs.get(last));
				this.puffs.remove(last);
			}
		}
		if (!this.modelAsked) {
			this.modelAsked = true;
			this.model = MapViewerEffects.loadWaitingModelMdx(viewer, this.modelPath);
		}
		if (rollDue(deltaMillis)) {
			if ((this.model == null) || !this.model.ok) {
				return;
			}
			final Terrain terrain = viewer.terrain;
			this.terrainGround.set(terrain, viewer.worldScene.camera.planes);
			roll(this.terrainGround, this::start);
		}
	}

	/** Counts the time to the next round of chances; true when one is due (the count then starts again at zero). */
	boolean rollDue(final int deltaMillis) {
		this.sinceRollMillis += deltaMillis;
		if (this.intervalMillis < this.sinceRollMillis) {
			this.sinceRollMillis = 0;
			return true;
		}
		return false;
	}

	/**
	 * One round of chances: each blighted corner of the squares in view rolls once, also a corner two squares
	 * share; returns how many puffs were asked for.
	 */
	int roll(final Ground ground, final IntConsumer startPuff) {
		final int columns = ground.columns();
		final int rows = ground.rows();
		if (this.rolledInRound.length != (columns * rows)) {
			this.rolledInRound = new int[columns * rows];
			this.round = 0;
		}
		this.round++;
		if (this.round == 0) {
			java.util.Arrays.fill(this.rolledInRound, 0);
			this.round = 1;
		}
		final int lastColumn = columns - 1;
		final int lastRow = rows - 1;
		final int chunksX = (lastColumn + CHUNK_CELLS - 1) / CHUNK_CELLS;
		final int chunksY = (lastRow + CHUNK_CELLS - 1) / CHUNK_CELLS;
		int started = 0;
		for (int chunkY = 0; chunkY < chunksY; chunkY++) {
			for (int chunkX = 0; chunkX < chunksX; chunkX++) {
				if (!ground.isChunkInView(chunkX, chunkY)) {
					continue;
				}
				final int x0 = chunkX * CHUNK_CELLS;
				final int y0 = chunkY * CHUNK_CELLS;
				final int x1 = Math.min(x0 + CHUNK_CELLS, lastColumn);
				final int y1 = Math.min(y0 + CHUNK_CELLS, lastRow);
				for (int y = y0; y <= y1; y++) {
					for (int x = x0; x <= x1; x++) {
						final int corner = (y * columns) + x;
						if (this.rolledInRound[corner] == this.round) {
							continue;
						}
						this.rolledInRound[corner] = this.round;
						if (ground.isBlighted(x, y) && (this.random.getAsDouble() < this.chance)) {
							startPuff.accept(corner);
							started++;
						}
					}
				}
			}
		}
		return started;
	}

	private void start(final int corner) {
		for (int i = 0, n = this.puffs.size(); i < n; i++) {
			final Puff puff = this.puffs.get(i);
			if (puff.corner == corner) {
				puff.puffAgain();
				return;
			}
		}
		final Puff puff = new Puff(corner, this.model.getSequences());
		this.puffs.add(puff);
		puff.sequenceEnded(this);
	}

	/** The model of a puff standing on the corner, or null with no world to show it in. */
	private MdxComplexInstance show(final int corner) {
		if ((this.viewer == null) || (this.model == null)) {
			return null;
		}
		final Terrain terrain = this.viewer.terrain;
		final float x = terrain.centerOffset[0] + ((corner % terrain.columns) * 128f);
		final float y = terrain.centerOffset[1] + ((corner / terrain.columns) * 128f);
		final MdxComplexInstance instance = (MdxComplexInstance) this.model.addInstance();
		instance.setLocation(x, y, terrain.getGroundHeight(x, y));
		// A puff the fog covers is not seen any more.
		instance.hiddenInFog = true;
		instance.setScene(this.viewer.worldScene);
		return instance;
	}

	/**
	 * The death of the puff model only stops its mist (a fraction of a second in) and waits for the last of it to
	 * fade; the mist it made fades the same without the model, which then costs nothing more.
	 */
	private void fade(final MdxComplexInstance instance) {
		if ((this.viewer != null) && !this.viewer.worldScene.leaveParticles(instance)) {
			this.viewer.worldScene.removeInstance(instance);
		}
	}

	/** One puff: the state it is in, the time since it was started, and the animation it plays. */
	static final class Puff {
		final int corner;
		MdxComplexInstance instance;
		private final List<Sequence> sequences;
		int state = STATE_NEW;
		int elapsedMillis;
		private int sequenceMillis;
		private int sequenceLength;

		Puff(final int corner, final List<Sequence> sequences) {
			this.corner = corner;
			this.sequences = sequences;
		}

		/** A new chance on a corner that has a puff starts its time again; one already dying stands up again. */
		void puffAgain() {
			this.elapsedMillis = 0;
			this.state = (this.state != STATE_DYING) ? STATE_STANDING : STATE_NEW;
		}

		/** True once the puff is gone. */
		boolean step(final BlightPuffs puffs, final int deltaMillis) {
			this.elapsedMillis += deltaMillis;
			this.sequenceMillis += deltaMillis;
			if (this.sequenceMillis >= this.sequenceLength) {
				return sequenceEnded(puffs);
			}
			return false;
		}

		/**
		 * The puff's own clock decides when an animation is over, so one out of view, whose model is not stepped,
		 * goes away in time all the same.
		 */
		boolean sequenceEnded(final BlightPuffs puffs) {
			switch (this.state) {
			case STATE_NEW:
				if (this.instance == null) {
					this.instance = puffs.show(this.corner);
				}
				if (!play(puffs, PrimaryTag.BIRTH)) {
					play(puffs, PrimaryTag.STAND);
				}
				this.state = STATE_STANDING;
				return false;
			case STATE_STANDING:
				if (puffs.durationMillis < this.elapsedMillis) {
					play(puffs, PrimaryTag.DEATH);
					this.state = STATE_DYING;
				}
				else {
					play(puffs, PrimaryTag.STAND);
				}
				return false;
			default:
				return true;
			}
		}

		private boolean play(final BlightPuffs puffs, final PrimaryTag tag) {
			final IndexedSequence sequence = SequenceUtils.selectSequence(tag, SequenceUtils.EMPTY, this.sequences,
					true, puffs.random);
			if ((sequence == null) || (sequence.index == -1) || !sequence.sequence.getPrimaryTags().contains(tag)) {
				if (tag != PrimaryTag.BIRTH) {
					// A model without the animation ends it at once.
					this.sequenceMillis = 0;
					this.sequenceLength = 0;
				}
				if ((tag == PrimaryTag.DEATH) && (this.instance != null)) {
					puffs.fade(this.instance);
					this.instance = null;
				}
				return false;
			}
			final long[] interval = sequence.sequence.getInterval();
			this.sequenceMillis = 0;
			this.sequenceLength = (int) (interval[1] - interval[0]);
			if ((tag == PrimaryTag.DEATH) && (this.instance != null)) {
				puffs.fade(this.instance);
				this.instance = null;
			}
			else if (this.instance != null) {
				this.instance.setSequenceLoopMode(SequenceLoopMode.NEVER_LOOP);
				this.instance.setSequence(sequence.index);
			}
			return true;
		}
	}

	/** The terrain as the puffs see it: the blight the viewer was shown, and the squares the camera has in view. */
	private final class TerrainGround implements Ground {
		private Terrain terrain;
		private Vector4[] planes;

		void set(final Terrain terrain, final Vector4[] planes) {
			this.terrain = terrain;
			this.planes = planes;
		}

		@Override
		public int columns() {
			return this.terrain.columns;
		}

		@Override
		public int rows() {
			return this.terrain.rows;
		}

		@Override
		public boolean isBlighted(final int x, final int y) {
			// The water hides a puff that rises under it.
			return this.terrain.isBlightShown(x, y) && !this.terrain.isCornerUnderWater(x, y);
		}

		@Override
		public boolean isChunkInView(final int chunkX, final int chunkY) {
			final Terrain terrain = this.terrain;
			final int chunksX = ((terrain.columns - 1) + CHUNK_CELLS - 1) / CHUNK_CELLS;
			final int chunksY = ((terrain.rows - 1) + CHUNK_CELLS - 1) / CHUNK_CELLS;
			if ((BlightPuffs.this.chunkLowest == null) || (BlightPuffs.this.chunkLowest.length != (chunksX * chunksY))) {
				BlightPuffs.this.chunkLowest = new float[chunksX * chunksY];
				BlightPuffs.this.chunkHighest = new float[chunksX * chunksY];
				java.util.Arrays.fill(BlightPuffs.this.chunkLowest, Float.NaN);
			}
			final int chunk = (chunkY * chunksX) + chunkX;
			final int x0 = chunkX * CHUNK_CELLS;
			final int y0 = chunkY * CHUNK_CELLS;
			final int x1 = Math.min(x0 + CHUNK_CELLS, terrain.columns - 1);
			final int y1 = Math.min(y0 + CHUNK_CELLS, terrain.rows - 1);
			final float left = terrain.centerOffset[0] + (x0 * 128f);
			final float bottom = terrain.centerOffset[1] + (y0 * 128f);
			final float right = terrain.centerOffset[0] + (x1 * 128f);
			final float top = terrain.centerOffset[1] + (y1 * 128f);
			if (Float.isNaN(BlightPuffs.this.chunkLowest[chunk])) {
				float lowest = Float.MAX_VALUE;
				float highest = -Float.MAX_VALUE;
				for (int y = y0; y <= y1; y++) {
					for (int x = x0; x <= x1; x++) {
						final float height = terrain.getGroundHeight(terrain.centerOffset[0] + (x * 128f),
								terrain.centerOffset[1] + (y * 128f));
						lowest = Math.min(lowest, height);
						highest = Math.max(highest, height);
					}
				}
				BlightPuffs.this.chunkLowest[chunk] = lowest - CHUNK_HEIGHT_MARGIN;
				BlightPuffs.this.chunkHighest[chunk] = highest + CHUNK_HEIGHT_MARGIN;
			}
			return RenderMathUtils.testCell(this.planes, left, right, bottom, top, BlightPuffs.this.chunkLowest[chunk],
					BlightPuffs.this.chunkHighest[chunk], -1) == -1;
		}
	}
}
