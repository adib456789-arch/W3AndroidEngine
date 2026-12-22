package com.etheller.warsmash.viewer5.handlers.mdx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BoneVisibilityTest {
	@Test
	void aBoneFollowsTheGeosetAnimationItNames() {
		assertEquals(1, Bone.visibilityAnimation(0, 1, 3));
	}

	@Test
	void aBoneWithoutAGeosetOrAnAnimationIsAlwaysShown() {
		assertEquals(-1, Bone.visibilityAnimation(-1, -1, 3));
		assertEquals(-1, Bone.visibilityAnimation(2, -1, 3));
		assertEquals(-1, Bone.visibilityAnimation(-1, 1, 3));
	}

	@Test
	void anAnimationTheModelDoesNotHaveHidesNothing() {
		assertEquals(-1, Bone.visibilityAnimation(0, 3, 3));
	}
}
