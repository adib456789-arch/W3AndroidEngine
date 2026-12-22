package com.etheller.warsmash.viewer5.handlers.mdx;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.hiveworkshop.rms.parsers.mdlx.MdlxGeoset;

class RigidPoseTest {
	/** Two triangles with corners of their own; each vertex is in the matrix group given for it. */
	private static MdlxGeoset geoset(final short[] vertexGroups, final long[] groupSizes, final long[] bones) {
		final MdlxGeoset geoset = new MdlxGeoset();
		geoset.setVertices(new float[18]);
		geoset.setFaces(new short[] { 0, 1, 2, 3, 4, 5 });
		geoset.setVertexGroups(vertexGroups);
		geoset.setMatrixGroups(groupSizes);
		geoset.setMatrixIndices(bones);
		return geoset;
	}

	@Test
	void oneBoneForAllTrianglesIsToldOnce() {
		assertArrayEquals(new int[] { 7 },
				RigidPose.faceBones(geoset(new short[6], new long[] { 1 }, new long[] { 7 })));
	}

	@Test
	void trianglesOnBonesOfTheirOwnArePieces() {
		assertArrayEquals(new int[] { 7, 9 }, RigidPose
				.faceBones(geoset(new short[] { 0, 0, 0, 1, 1, 1 }, new long[] { 1, 1 }, new long[] { 7, 9 })));
	}

	@Test
	void aTriangleAcrossTwoBonesHasNoPieces() {
		assertNull(RigidPose
				.faceBones(geoset(new short[] { 0, 0, 1, 1, 1, 1 }, new long[] { 1, 1 }, new long[] { 7, 9 })));
	}

	@Test
	void aVertexOnTwoBonesHasNoPieces() {
		assertNull(RigidPose.faceBones(geoset(new short[6], new long[] { 2 }, new long[] { 7, 9 })));
	}

	@Test
	void skinWeightsNameTheBone() {
		final MdlxGeoset geoset = geoset(new short[0], new long[0], new long[0]);
		final short[] skin = new short[6 * 8];
		for (int v = 0; v < 6; v++) {
			skin[v * 8] = (short) ((v < 3) ? 4 : 5);
			skin[(v * 8) + 4] = 255;
		}
		geoset.skin = skin;
		assertArrayEquals(new int[] { 4, 5 }, RigidPose.faceBones(geoset));
		skin[(1 * 8) + 1] = 6;
		skin[(1 * 8) + 5] = 100;
		assertNull(RigidPose.faceBones(geoset));
	}
}
