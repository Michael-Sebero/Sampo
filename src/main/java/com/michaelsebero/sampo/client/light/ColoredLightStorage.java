package com.michaelsebero.sampo.client.light;

import net.minecraft.util.math.ChunkPos;

import java.util.concurrent.ConcurrentHashMap;

/// The colored light value of every block in the loaded chunks, as packed 12-bit [LightColor]s.
///
/// Written by the client thread only ([ColoredLightEngine]). Read without locking by Embeddium Legacy's chunk
/// builder threads while they encode vertices: a reader may see a value that is a moment old, but every write that
/// changes a value also schedules the affected sections to be meshed again, so the screen catches up on its own.
public final class ColoredLightStorage {

	/// One chunk column: 16 sections of 4096 values, allocated when the first non-zero value is written.
	static final class Column {

		final short[][] sections = new short[16][];
	}

	private final ConcurrentHashMap<Long, Column> columns = new ConcurrentHashMap<>();

	private final ThreadLocal<Cursor> cursors = ThreadLocal.withInitial(Cursor::new);

	/// Remembers the last column a thread read, since one section build reads the same column thousands of times.
	private static final class Cursor {

		long key = Long.MIN_VALUE;
		Column column;
		int generation = -1;
	}

	/// Bumped whenever a column is removed, so cursors never keep reading a column that is gone.
	private volatile int generation;

	public void addColumn(final int chunkX, final int chunkZ) {
		columns.putIfAbsent(ChunkPos.asLong(chunkX, chunkZ), new Column());
	}

	public void removeColumn(final int chunkX, final int chunkZ) {
		if (columns.remove(ChunkPos.asLong(chunkX, chunkZ)) != null)
			generation++;
	}

	public boolean hasColumn(final int chunkX, final int chunkZ) {
		return columns.containsKey(ChunkPos.asLong(chunkX, chunkZ));
	}

	public void clear() {
		columns.clear();
		generation++;
	}

	Column column(final int chunkX, final int chunkZ) {
		return columns.get(ChunkPos.asLong(chunkX, chunkZ));
	}

	/// @return the packed light at a block, 0 outside the loaded columns. Safe from any thread.
	public int get(final int x, final int y, final int z) {
		if (y < 0 || y > 255)
			return 0;

		final Cursor cursor = cursors.get();
		final long key = ChunkPos.asLong(x >> 4, z >> 4);
		final int currentGeneration = generation;

		if (cursor.key != key || cursor.generation != currentGeneration) {
			cursor.key = key;
			cursor.column = columns.get(key);
			cursor.generation = currentGeneration;
		}

		final Column column = cursor.column;

		if (column == null)
			return 0;

		final short[] section = column.sections[y >> 4];
		return section == null ? 0 : section[index(x, y, z)];
	}

	/// Client thread only.
	///
	/// @return whether the stored value changed; false also when the column is not loaded
	boolean set(final int x, final int y, final int z, final int packed) {
		if (y < 0 || y > 255)
			return false;

		final Column column = columns.get(ChunkPos.asLong(x >> 4, z >> 4));

		if (column == null)
			return false;

		short[] section = column.sections[y >> 4];

		if (section == null) {
			if (packed == 0)
				return false;

			section = new short[4096];
			column.sections[y >> 4] = section;
		}

		final int index = index(x, y, z);

		if (section[index] == packed)
			return false;

		section[index] = (short) packed;
		return true;
	}

	static int index(final int x, final int y, final int z) {
		return (y & 15) << 8 | (z & 15) << 4 | (x & 15);
	}
}
