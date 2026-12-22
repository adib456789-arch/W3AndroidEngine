package com.etheller.warsmash.viewer5.handlers.w3x.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityPointTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;

class SavedAnonymousNamesTest {
	private static final String SIMULATION = "com.etheller.warsmash.viewer5.handlers.w3x.simulation.";
	private static final String BLIZZARD = SIMULATION + "abilities.skills.human.archmage.CAbilityBlizzard";

	@Test
	void anonymousClassesOfOlderSavesLoadAsTheirNamedClasses() {
		assertEquals(SIMULATION + "CTerrainData$SlkCliffTypes", SavedObjectGraph.loadedClassName(SIMULATION + "CTerrainData$1"));
		assertEquals(BLIZZARD + "$LateWave", SavedObjectGraph.loadedClassName(BLIZZARD + "$1"));
		assertEquals(SIMULATION + "abilities.skills.human.mountainking.CAbilityThunderBolt$BoltHit",
				SavedObjectGraph.loadedClassName(SIMULATION + "abilities.skills.human.mountainking.CAbilityThunderBolt$1"));
		assertEquals(SIMULATION + "CSimulation$RequirementUpdate",
				SavedObjectGraph.loadedClassName(SIMULATION + "CSimulation$RequirementUpdate"));
	}

	@Test
	void aLateBlizzardWaveOfAnOlderSaveKeepsItsTarget() throws Exception {
		final Class<?> lateWave = Class.forName(BLIZZARD + "$LateWave");
		final Constructor<?> make = lateWave.getDeclaredConstructors()[0];
		make.setAccessible(true);
		final Object wave = make.newInstance(null, null, new AbilityPointTarget(120, -64));
		final ByteArrayOutputStream bodyBytes = new ByteArrayOutputStream();
		final SavedObjectGraph.Writer writer;
		try (DataOutputStream bodies = new DataOutputStream(bodyBytes)) {
			writer = new SavedObjectGraph.Writer(new PlainRules(), bodies);
			writer.writeRoot(wave);
		}
		// The table an engine with the anonymous timer wrote.
		final byte[] table = renamed(writer.finishTable(), "$LateWave#ability#", "$1#this$0#", "$LateWave#caster#",
				"$1#val$unit#", "$LateWave#target#", "$1#val$target#", "$LateWave", "$1");
		SavedObjectGraph.checkClassesMatch(table);
		final Object loaded;
		try (DataInputStream bodies = new DataInputStream(new ByteArrayInputStream(bodyBytes.toByteArray()))) {
			loaded = new SavedObjectGraph.Reader(new PlainRules(), table, bodies).readRoot();
		}
		assertEquals(lateWave, loaded.getClass());
		final Field target = lateWave.getDeclaredField("target");
		target.setAccessible(true);
		final AbilityTarget point = (AbilityTarget) target.get(loaded);
		assertEquals(120, point.getX());
		assertEquals(-64, point.getY());
	}

	@Test
	void aClassWhoseNameOlderSavesGaveAnotherIsNotSaved() throws Exception {
		final String probe = SIMULATION + "CSimulation$1";
		assertNotEquals(probe, SavedObjectGraph.loadedClassName(probe));
		final Field unsafeField = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
		unsafeField.setAccessible(true);
		final Object unsafe = unsafeField.get(null);
		final Object instance = unsafe.getClass().getMethod("allocateInstance", Class.class).invoke(unsafe,
				Class.forName(probe));
		final SavedObjectGraph.Writer writer;
		try (DataOutputStream bodies = new DataOutputStream(new ByteArrayOutputStream())) {
			writer = new SavedObjectGraph.Writer(new PlainRules(), bodies);
			writer.writeRoot(instance);
		}
		assertThrows(IOException.class, writer::finishTable);
	}

	/** The table with its class and field names changed: each is stored with its length, so it is rewritten. */
	private static byte[] renamed(final byte[] table, final String... renames) throws IOException {
		final DataInputStream in = new DataInputStream(new ByteArrayInputStream(table));
		final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		final DataOutputStream out = new DataOutputStream(bytes);
		out.writeInt(in.readInt());
		final int classCount = in.readInt();
		out.writeInt(classCount);
		for (int i = 0; i < classCount; i++) {
			final String name = in.readUTF();
			out.writeUTF(renamed(name, renames));
			final int fieldCount = in.readInt();
			out.writeInt(fieldCount);
			for (int j = 0; j < fieldCount; j++) {
				final String key = in.readUTF();
				out.writeUTF(renamed(key, renames));
			}
		}
		in.transferTo(out);
		out.flush();
		return bytes.toByteArray();
	}

	private static String renamed(String name, final String... renames) {
		for (int i = 0; i < renames.length; i += 2) {
			name = name.replace(renames[i], renames[i + 1]);
		}
		return name;
	}

	private static final class PlainRules implements SavedObjectGraph.Rules {
		@Override
		public String externalName(final Object object) {
			return null;
		}

		@Override
		public boolean isInPlace(final Object object) {
			return false;
		}

		@Override
		public boolean isDropped(final Object object) {
			return false;
		}

		@Override
		public Object replace(final Object object) {
			return object;
		}

		@Override
		public Object resolveExternal(final String name) {
			return null;
		}

		@Override
		public void reportDropped(final Class<?> holder, final String field, final Object object) {
		}
	}
}
