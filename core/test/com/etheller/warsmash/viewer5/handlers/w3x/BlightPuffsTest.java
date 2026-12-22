package com.etheller.warsmash.viewer5.handlers.w3x;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.viewer5.handlers.mdx.Sequence;
import com.hiveworkshop.rms.parsers.mdlx.MdlxSequence;

/** The puffs over blight: the data's numbers, which corners roll, and the life of one puff. */
class BlightPuffsTest {
	private static final String MISC_DATA = "[Blight]\n" + "Texture=TerrainArt\\Blight\\Blight\n"
			+ "PuffModel=Environment\\BlightDoodad\\BlightDoodad.mdl\n"
			+ "PuffDuration=3000 // Duration of a puff, in milliseconds\n"
			+ "PuffInterval=2500 // Interval between checks for new puffs, in milliseconds\n"
			+ "PuffChance=0.7 // Chance for a vertex to create a puff (per interval), in percent\n";

	private static DataTable table(final String text) throws IOException {
		final DataTable table = new DataTable(null);
		table.readTXT(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)), true);
		return table;
	}

	private static BlightPuffs puffs(final double roll) {
		return new BlightPuffs("puff", 2500, 3000, 0.007f, () -> roll);
	}

	/** A square ground of the given corners a side, blighted where asked, with the chunks in view that are asked. */
	private static BlightPuffs.Ground ground(final int corners, final boolean[][] blighted, final int... chunksInView) {
		return new BlightPuffs.Ground() {
			@Override
			public int columns() {
				return corners;
			}

			@Override
			public int rows() {
				return corners;
			}

			@Override
			public boolean isBlighted(final int x, final int y) {
				return (blighted == null) || blighted[x][y];
			}

			@Override
			public boolean isChunkInView(final int chunkX, final int chunkY) {
				for (int i = 0; i < chunksInView.length; i += 2) {
					if ((chunksInView[i] == chunkX) && (chunksInView[i + 1] == chunkY)) {
						return true;
					}
				}
				return false;
			}
		};
	}

	@Test
	void theNumbersComeFromTheBlightSectionWithTheChanceInPercent() throws IOException {
		final BlightPuffs puffs = BlightPuffs.fromData(table(MISC_DATA).get("Blight"));
		assertNotNull(puffs);
		assertEquals("Environment\\BlightDoodad\\BlightDoodad.mdl", puffs.modelPath);
		assertEquals(2500, puffs.intervalMillis);
		assertEquals(3000, puffs.durationMillis);
		assertEquals(0.007f, puffs.chance, 1e-6f);
	}

	@Test
	void noPuffModelMeansNoPuffs() throws IOException {
		assertNull(BlightPuffs.fromData(null));
		assertNull(BlightPuffs.fromData(table("[Blight]\nTexture=TerrainArt\\Blight\\Blight\n").get("Blight")));
		assertNull(BlightPuffs.fromData(table("[Blight]\nPuffModel=_\n").get("Blight")));
	}

	@Test
	void aRoundIsDueOnlyAfterTheWholeInterval() {
		final BlightPuffs puffs = puffs(0);
		assertFalse(puffs.rollDue(2500));
		assertTrue(puffs.rollDue(1));
		// the count starts again from nothing, whatever was over
		assertFalse(puffs.rollDue(2500));
		assertTrue(puffs.rollDue(16));
	}

	@Test
	void eachBlightedCornerOfTheChunksInViewRollsOnceAShared() {
		// 9 corners a side: 8 cells, two chunks of four cells each way; neighbours share their edge corners.
		final List<Integer> started = new ArrayList<>();
		final BlightPuffs puffs = puffs(0);
		assertEquals(81, puffs.roll(ground(9, null, 0, 0, 1, 0, 0, 1, 1, 1), started::add));
		assertEquals(81, started.stream().distinct().count());
		started.clear();
		assertEquals(25, puffs.roll(ground(9, null, 0, 0), started::add));
		for (final int corner : started) {
			assertTrue(((corner % 9) <= 4) && ((corner / 9) <= 4));
		}
		assertEquals(0, puffs.roll(ground(9, null), started::add));
	}

	@Test
	void onlyBlightedCornersRollAndOnlyUnderTheChance() {
		final boolean[][] blighted = new boolean[9][9];
		blighted[2][3] = true;
		blighted[7][7] = true;
		final List<Integer> started = new ArrayList<>();
		assertEquals(1, puffs(0.0069).roll(ground(9, blighted, 0, 0), started::add));
		assertEquals((3 * 9) + 2, (int) started.get(0));
		assertEquals(0, puffs(0.0071).roll(ground(9, blighted, 0, 0, 1, 1), corner -> {
		}));
	}

	private static List<Sequence> model() {
		final List<Sequence> sequences = new ArrayList<>();
		sequences.add(sequence("stand", 333, 2667));
		sequences.add(sequence("Death", 3333, 23333));
		return sequences;
	}

	private static Sequence sequence(final String name, final long start, final long end) {
		final MdlxSequence sequence = new MdlxSequence();
		sequence.name = name;
		sequence.interval[0] = start;
		sequence.interval[1] = end;
		return new Sequence(sequence);
	}

	@Test
	void aPuffStandsUntilItsTimeIsOverAtTheEndOfAStandThenDies() {
		final BlightPuffs puffs = puffs(0);
		final BlightPuffs.Puff puff = new BlightPuffs.Puff(0, model());
		assertFalse(puff.sequenceEnded(puffs));
		assertEquals(BlightPuffs.STATE_STANDING, puff.state);
		// the first stand (2334 ms) ends before the duration: another stand
		assertFalse(puff.step(puffs, 2334));
		assertEquals(BlightPuffs.STATE_STANDING, puff.state);
		assertFalse(puff.step(puffs, 2334));
		assertEquals(BlightPuffs.STATE_DYING, puff.state);
		assertFalse(puff.step(puffs, 19999));
		assertTrue(puff.step(puffs, 1));
	}

	@Test
	void aNewChanceStartsThePuffsTimeAgain() {
		final BlightPuffs puffs = puffs(0);
		final BlightPuffs.Puff puff = new BlightPuffs.Puff(0, model());
		puff.sequenceEnded(puffs);
		puff.step(puffs, 2000);
		puff.puffAgain();
		assertEquals(0, puff.elapsedMillis);
		assertEquals(BlightPuffs.STATE_STANDING, puff.state);
		puff.step(puffs, 334);
		puff.step(puffs, 2334);
		// 2668 ms since the new chance: still standing
		assertEquals(BlightPuffs.STATE_STANDING, puff.state);
		puff.step(puffs, 2334);
		assertEquals(BlightPuffs.STATE_DYING, puff.state);
		// a dying puff given a new chance stands up again once its death is over
		puff.puffAgain();
		assertEquals(BlightPuffs.STATE_NEW, puff.state);
		assertFalse(puff.step(puffs, 20000));
		assertEquals(BlightPuffs.STATE_STANDING, puff.state);
	}
}
