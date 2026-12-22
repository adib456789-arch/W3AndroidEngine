package com.etheller.warsmash.viewer5;

/**
 * Pictures laid on the ground of a map, over its slopes and bumps as the terrain is: the ubersplats a model's events
 * leave, such as the crater of a building that died.
 */
public interface GroundSplats {
	/** @return a handle for the other calls, or null when the scene of the model is not on this ground */
	Object add(Scene scene, Texture texture, float x, float y, float halfSize, int blendSrc, int blendDst);

	/** The colour multiplies the picture; each part from 0 to 1. */
	void setColor(Object splat, float red, float green, float blue, float alpha);

	void remove(Object splat);
}
