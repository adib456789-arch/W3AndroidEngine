package com.etheller.warsmash.viewer5.handlers.mdx;

import java.nio.CharBuffer;
import java.nio.FloatBuffer;

import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.math.collision.Ray;
import com.etheller.warsmash.util.RenderMathUtils;
import com.etheller.warsmash.viewer5.Bounds;
import com.etheller.warsmash.viewer5.GenericNode;
import com.hiveworkshop.rms.parsers.mdlx.MdlxCollisionShape;

public class CollisionShape extends GenericObject {
	private static final Vector3 intersectHeap = new Vector3();
	private static final Vector3 intersectHeap2 = new Vector3();
	private static final Matrix4 intersectMatrixHeap = new Matrix4();
	private static final Matrix4 worldMatrixHeap = new Matrix4();
	private static final Vector3 pieceHitHeap = new Vector3();
	private static final Vector3 modelOriginHeap = new Vector3();
	private static final Vector3 modelDirectionHeap = new Vector3();
	private static final Ray intersectRayHeap = new Ray();
	/** How far a ray may drift sideways on its way to the model for a grid cell to stand for all of it, in model units. */
	private static final float MAX_VERTICAL_DRIFT = PickGrid.MARGIN / 4;
	private Intersectable intersectable;

	public CollisionShape(final MdxModel model, final MdlxCollisionShape object, final int index) {
		super(model, object, index);
		final float[][] vertices = object.getVertices();

		switch (object.getType()) {
		case BOX:
			this.intersectable = new IntersectableBox(vertices[0], vertices[1]);
			break;
		case CYLINDER:
			this.intersectable = null; // TODO
			break;
		case PLANE:
			this.intersectable = null; // TODO
			break;
		case SPHERE:
			this.intersectable = new IntersectableSphere(vertices[0], object.getBoundsRadius());
			break;
		}
	}

	public boolean checkIntersect(final Ray ray, final MdxNode mdxNode, final Vector3 intersection) {
		if (this.intersectable != null) {
			return this.intersectable.checkIntersect(ray, mdxNode, intersection);
		}
		return false;
	}

	private static interface Intersectable {
		boolean checkIntersect(final Ray ray, final MdxNode mdxNode, final Vector3 intersection);
	}

	private static final class IntersectableBox implements Intersectable {
		private final BoundingBox boundingBox;

		public IntersectableBox(final float[] vertex1, final float[] vertex2) {
			this.boundingBox = new BoundingBox(new Vector3(vertex1), new Vector3(vertex2));
		}

		@Override
		public boolean checkIntersect(final Ray ray, final MdxNode mdxNode, final Vector3 intersection) {
			mdxNode.getWorldMatrix(intersectMatrixHeap);
			Matrix4.inv(intersectMatrixHeap.val);
			intersectHeap.set(ray.origin);
			intersectHeap2.set(ray.direction);
			intersectHeap2.add(ray.origin);
			intersectHeap.prj(intersectMatrixHeap);
			intersectHeap2.prj(intersectMatrixHeap);
			intersectHeap2.sub(intersectHeap);
			intersectRayHeap.set(intersectHeap, intersectHeap2);
			if (Intersector.intersectRayBounds(intersectRayHeap, this.boundingBox, intersection)) {
				intersection.prj(mdxNode.getWorldMatrix(worldMatrixHeap));
				return true;
			}
			return false;
		}
	}

	private static final class IntersectableSphere implements Intersectable {
		private final Vector3 center;
		private final float radius;

		public IntersectableSphere(final float[] center, final float radius) {
			this.center = new Vector3(center);
			this.radius = radius;
		}

		@Override
		public boolean checkIntersect(final Ray ray, final MdxNode mdxNode, final Vector3 intersection) {
			intersectHeap.set(this.center);
			intersectHeap.prj(mdxNode.getWorldMatrix(worldMatrixHeap));
			if (Intersector.intersectRaySphere(ray, intersectHeap, this.radius, intersection)) {
				return true;
			}
			return false;
		}
	}

	public static boolean intersectRayTriangles(final Ray ray, final GenericNode mdxNode, final float[] vertices,
			final char[] indices, final int vertexSize, final Vector3 intersection) {
		mdxNode.getWorldMatrix(intersectMatrixHeap);
		Matrix4.inv(intersectMatrixHeap.val);
		intersectHeap.set(ray.origin);
		intersectHeap2.set(ray.direction);
		intersectHeap2.add(ray.origin);
		intersectHeap.prj(intersectMatrixHeap);
		intersectHeap2.prj(intersectMatrixHeap);
		intersectHeap2.sub(intersectHeap);
		intersectRayHeap.set(intersectHeap, intersectHeap2);
		if (RenderMathUtils.intersectRayTriangles(intersectRayHeap, vertices, indices, vertexSize, intersection)) {
			intersection.prj(mdxNode.getWorldMatrix(worldMatrixHeap));
			return true;
		}
		return false;
	}

	/** The same for triangles kept in native buffers. */
	public static boolean intersectRayTriangles(final Ray ray, final GenericNode mdxNode, final FloatBuffer vertices,
			final CharBuffer indices, final int vertexSize, final Vector3 intersection) {
		mdxNode.getWorldMatrix(intersectMatrixHeap);
		Matrix4.inv(intersectMatrixHeap.val);
		intersectHeap.set(ray.origin);
		intersectHeap2.set(ray.direction);
		intersectHeap2.add(ray.origin);
		intersectHeap.prj(intersectMatrixHeap);
		intersectHeap2.prj(intersectMatrixHeap);
		intersectHeap2.sub(intersectHeap);
		intersectRayHeap.set(intersectHeap, intersectHeap2);
		if (RenderMathUtils.intersectRayTriangles(intersectRayHeap, vertices, indices, vertexSize, intersection)) {
			intersection.prj(mdxNode.getWorldMatrix(worldMatrixHeap));
			return true;
		}
		return false;
	}

	/**
	 * The ray against a geoset's triangles. A ray that is vertical in the model's own space (the height of the
	 * ground under a unit) only tests the triangles of the grid cell it passes through, any other ray those of the
	 * groups whose box it passes.
	 */
	public static boolean intersectRayTriangles(final Ray ray, final GenericNode mdxNode, final Geoset geoset,
			final Vector3 intersection) {
		toModelSpace(ray, mdxNode);
		if (hitsGeoset(geoset, intersection)) {
			intersection.prj(mdxNode.getWorldMatrix(worldMatrixHeap));
			return true;
		}
		return false;
	}

	/** Takes the ray into the space its geosets share, for the calls of {@link #intersectPosedTriangles} that follow. */
	static void beginPosedRay(final Ray ray, final GenericNode mdxNode) {
		toModelSpace(ray, mdxNode);
		modelOriginHeap.set(intersectHeap);
		modelDirectionHeap.set(intersectHeap2);
	}

	/**
	 * The ray of {@link #beginPosedRay} against the triangles where a frame of a sequence puts them, for a geoset its
	 * bones move in whole pieces.
	 */
	static boolean intersectPosedTriangles(final GenericNode mdxNode, final Geoset geoset, final int sequence,
			final int frame, final int counter, final Vector3 intersection) {
		if (geoset.isPickAtRest(sequence, frame, counter)) {
			intersectHeap2.set(modelDirectionHeap);
			intersectRayHeap.set(modelOriginHeap, modelDirectionHeap);
			if (hitsGeoset(geoset, intersection)) {
				intersection.mul(mdxNode.getWorldMatrix(worldMatrixHeap));
				return true;
			}
			return false;
		}
		final RigidPose[] pieces = geoset.pickPieces();
		if (pieces.length == 1) {
			final RigidPose piece = pieces[0];
			piece.moveTo(sequence, frame, counter);
			toPieceSpace(modelOriginHeap, modelDirectionHeap, piece);
			if (hitsGeoset(geoset, intersection)) {
				intersection.mul(piece.pose()).mul(mdxNode.getWorldMatrix(worldMatrixHeap));
				return true;
			}
			return false;
		}
		boolean hit = false;
		float nearest = Float.MAX_VALUE;
		for (final RigidPose piece : pieces) {
			final boolean moved = piece.moveTo(sequence, frame, counter);
			if (!piece.isNear(modelOriginHeap, modelDirectionHeap, moved)) {
				continue;
			}
			if (moved) {
				toPieceSpace(modelOriginHeap, modelDirectionHeap, piece);
			}
			else {
				intersectRayHeap.set(modelOriginHeap, modelDirectionHeap);
			}
			if (hitsPiece(geoset, piece)) {
				if (moved) {
					pieceHitHeap.mul(piece.pose());
				}
				final float distance = pieceHitHeap.dst2(modelOriginHeap);
				if (distance < nearest) {
					nearest = distance;
					intersection.set(pieceHitHeap);
					hit = true;
				}
			}
		}
		if (hit) {
			intersection.mul(mdxNode.getWorldMatrix(worldMatrixHeap));
		}
		return hit;
	}

	private static boolean hitsPiece(final Geoset geoset, final RigidPose piece) {
		final int near = piece.findNearFaces(intersectRayHeap.origin, intersectRayHeap.direction);
		return RenderMathUtils.intersectRayTriangles(intersectRayHeap, geoset.pickVertices, geoset.pickFaces, 3,
				piece.nearFaces(), 0, near, pieceHitHeap);
	}

	/** Leaves the ray in the model's own space in the heaps, the direction as long as the model's scale makes it. */
	private static void toModelSpace(final Ray ray, final GenericNode mdxNode) {
		mdxNode.getWorldMatrix(intersectMatrixHeap);
		Matrix4.inv(intersectMatrixHeap.val);
		intersectHeap.set(ray.origin).mul(intersectMatrixHeap);
		intersectHeap2.set(ray.direction).rot(intersectMatrixHeap);
		intersectRayHeap.set(intersectHeap, intersectHeap2);
	}

	private static void toPieceSpace(final Vector3 origin, final Vector3 direction, final RigidPose piece) {
		intersectHeap.set(origin).mul(piece.inversePose());
		intersectHeap2.set(direction).rot(piece.inversePose());
		intersectRayHeap.set(intersectHeap, intersectHeap2);
	}

	/**
	 * Whether a ray that starts far above the model comes down on it where it started, seen from above. Its direction may
	 * be of any length, so the way down to the model is what the sideways part is measured over.
	 */
	static boolean staysInItsCell(final Vector3 origin, final Vector3 direction) {
		final float drift = Math.max(Math.abs(direction.x), Math.abs(direction.y)) * Math.abs(origin.z) * 2;
		return drift <= (MAX_VERTICAL_DRIFT * Math.abs(direction.z));
	}

	/** The ray in the heap, which is in the geoset's own space, against its triangles. */
	private static boolean hitsGeoset(final Geoset geoset, final Vector3 intersection) {
		if (staysInItsCell(intersectRayHeap.origin, intersectHeap2) && (geoset.pickGrid() != null)) {
			final PickGrid grid = geoset.pickGrid();
			final int cell = grid.cellAt(intersectRayHeap.origin.x, intersectRayHeap.origin.y);
			return (cell >= 0) && RenderMathUtils.intersectRayTriangles(intersectRayHeap, geoset.pickVertices,
					geoset.pickFaces, 3, grid.faces(), grid.start(cell), grid.end(cell), intersection);
		}
		else {
			final PickChunks chunks = geoset.pickChunks();
			return (chunks != null)
					? RenderMathUtils.intersectRayTriangles(intersectRayHeap, geoset.pickVertices, geoset.pickFaces, 3,
							chunks.total(), chunks.bounds(), chunks.chunkStart(), chunks.faces(), intersection)
					: RenderMathUtils.intersectRayTriangles(intersectRayHeap, geoset.pickVertices, geoset.pickFaces, 3,
							intersection);
		}
	}

	public static boolean intersectRayBounds(final Bounds bounds, final Matrix4 worldMatrix, final Ray ray,
			final Vector3 intersection) {
		intersectMatrixHeap.set(worldMatrix);
		Matrix4.inv(intersectMatrixHeap.val);
		intersectHeap.set(ray.origin);
		intersectHeap2.set(ray.direction);
		intersectHeap2.add(ray.origin);
		intersectHeap.prj(intersectMatrixHeap);
		intersectHeap2.prj(intersectMatrixHeap);
		intersectHeap2.sub(intersectHeap);
		intersectRayHeap.set(intersectHeap, intersectHeap2);
		if (bounds.intersectRay(intersectRayHeap, intersection)) {
			intersection.prj(worldMatrix);
			return true;
		}
		return false;
	}
}
