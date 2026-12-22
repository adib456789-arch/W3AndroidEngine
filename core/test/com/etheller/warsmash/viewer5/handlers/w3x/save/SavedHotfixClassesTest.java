package com.etheller.warsmash.viewer5.handlers.w3x.save;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

import org.junit.jupiter.api.Test;

class SavedHotfixClassesTest {
	private static final String ITERATOR = "com.badlogic.gdx.utils.Array$ArrayIterator";
	private static final String QUADTREE = "com.etheller.warsmash.util.Quadtree";

	private static byte[] table(final String[][] classes) throws IOException {
		final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(bytes)) {
			out.writeInt(1);
			out.writeInt(classes.length);
			for (final String[] saved : classes) {
				out.writeUTF(saved[0]);
				out.writeInt(saved.length - 1);
				for (int i = 1; i < saved.length; i++) {
					out.writeUTF(saved[i]);
				}
			}
		}
		return bytes.toByteArray();
	}

	@Test
	void aReleaseBuildsIteratorWithItsFieldTypeErasedByR8IsAccepted() throws IOException {
		SavedObjectGraph.checkClassesMatch(table(new String[][] { { ITERATOR, ITERATOR + "#$r8$classId#byte",
				ITERATOR + "#array#java.lang.Object", ITERATOR + "#index#int", ITERATOR + "#valid#boolean" } }));
	}

	@Test
	void quadtreeVisitorsOfAnOlderSaveAreRetired() throws IOException {
		SavedObjectGraph.checkClassesMatch(table(new String[][] {
				{ QUADTREE + "$NodeAdder", QUADTREE + "$NodeAdder#splitDepth#int",
						QUADTREE + "$NodeAdder#this$0#" + QUADTREE },
				{ QUADTREE + "$UniqueNodeAdder", QUADTREE + "$UniqueNodeAdder#this$0#" + QUADTREE } }));
	}
}
