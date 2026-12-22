package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.parsers.w3x.w3e.War3MapW3e;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.util.ParseUtils;
import com.etheller.warsmash.util.StringBundle;
import com.etheller.warsmash.util.War3ID;
import com.google.common.io.LittleEndianDataInputStream;
import com.google.common.io.LittleEndianDataOutputStream;

/**
 * Blight turns the ground it comes to into the tileset's tile of the lowest blight priority (measured on 1.29: grass
 * under a Necropolis reads as Rough Dirt while blighted and after the blight is dispelled, also on a map whose tile list
 * lacks Rough Dirt), keeping the corner's variation.
 */
class CBlightGroundTest {
	private static final int LGRS = War3ID.fromString("Lgrs").getValue();
	private static final int LDRT = War3ID.fromString("Ldrt").getValue();
	private static final int LDRO = War3ID.fromString("Ldro").getValue();

	private static DataTable terrainTable() throws IOException {
		final DataTable table = new DataTable(StringBundle.EMPTY);
		table.readSLK(new ByteArrayInputStream(String.join("\r\n", "ID;PWXL;N;E", "B;X2;Y8;D0", //
				"C;X1;Y1;K\"tileID\"", "C;X2;K\"blightPri\"", //
				"C;X1;Y2;K\"Ldrt\"", "C;X2;K2", //
				"C;X1;Y3;K\"Ldro\"", "C;X2;K1", //
				"C;X1;Y4;K\"Lgrs\"", "C;X2;K4", //
				"C;X1;Y5;K\"Adrt\"", "C;X2;K1", //
				"C;X1;Y6;K\"Adrd\"", "C;X2;K2", //
				"C;X1;Y7;K\"cCc2\"", "C;X2;K1", //
				"C;X1;Y8;K\"Cdrd\"", "C;X2;K1", //
				"E").getBytes(StandardCharsets.UTF_8)));
		return table;
	}

	/** Two by two corners of Lordaeron Summer whose tile list is Lgrs, Ldrt; each corner grass, variation 5 + column. */
	private static CTerrainData grass() throws IOException {
		final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (LittleEndianDataOutputStream out = new LittleEndianDataOutputStream(bytes)) {
			ParseUtils.writeWar3ID(out, War3ID.fromString("W3E!"));
			out.writeInt(11);
			out.write('L');
			out.writeInt(0);
			out.writeInt(2);
			ParseUtils.writeWar3ID(out, new War3ID(LGRS));
			ParseUtils.writeWar3ID(out, new War3ID(LDRT));
			out.writeInt(0);
			out.writeInt(2);
			out.writeInt(2);
			out.writeFloat(0);
			out.writeFloat(0);
			for (int row = 0; row < 2; row++) {
				for (int column = 0; column < 2; column++) {
					out.writeShort(8192);
					out.writeShort(8192);
					out.write(0);
					out.write(5 + column);
					out.write(0);
				}
			}
		}
		return new CTerrainData(new War3MapW3e(new LittleEndianDataInputStream(new ByteArrayInputStream(bytes.toByteArray()))),
				'L');
	}

	@Test
	void blightGroundIsTheTilesetsLowestBlightPriority() throws IOException {
		final DataTable table = terrainTable();
		assertEquals(LDRO, CTerrainData.findBlightGroundTile(table, 'L'));
		assertEquals(War3ID.fromString("Adrt").getValue(), CTerrainData.findBlightGroundTile(table, 'A'));
		assertEquals(0, CTerrainData.findBlightGroundTile(table, 'Q'));
		// Felwood: the cliff tile cCc2 of the same priority is not a ground tile.
		assertEquals(War3ID.fromString("Cdrd").getValue(), CTerrainData.findBlightGroundTile(table, 'C'));
	}

	@Test
	void blightedCornerTakesTheBlightGroundAndKeepsItsVariation() throws IOException {
		final CTerrainData terrain = grass();
		terrain.setBlightGroundTile(LDRO);
		assertEquals(LGRS, terrain.getTerrainType(128, 0));
		assertTrue(terrain.setBlightGround(1, 0));
		assertEquals(LDRO, terrain.getTerrainType(128, 0));
		assertEquals(6, terrain.getTerrainVariation(128, 0));
		assertEquals(LGRS, terrain.getTerrainType(0, 0));
		// Once it is that ground, more blight changes nothing.
		assertFalse(terrain.setBlightGround(1, 0));
		assertFalse(terrain.setBlightGround(2, 0));
	}

	@Test
	void withoutBlightGroundTheCornerKeepsItsType() throws IOException {
		final CTerrainData terrain = grass();
		assertFalse(terrain.setBlightGround(0, 0));
		assertEquals(LGRS, terrain.getTerrainType(0, 0));
	}
}
