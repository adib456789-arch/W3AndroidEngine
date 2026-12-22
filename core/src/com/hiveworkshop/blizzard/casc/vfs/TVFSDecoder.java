package com.hiveworkshop.blizzard.casc.vfs;

import java.io.IOException;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.hiveworkshop.blizzard.casc.Key;
import com.hiveworkshop.blizzard.casc.nio.MalformedCASCStructureException;

/**
 * Decodes file data for file value nodes.
 * <p>
 * This is done by collating together data. First the file is resolved from the
 * file buffer then the data describing its contents is resolved from the
 * contents buffer.
 */
public class TVFSDecoder {
	/**
	 * TVFS file identifier located at start of TVFS files.
	 */
	private static final ByteBuffer IDENTIFIER = ByteBuffer.wrap(new byte[] { 'T', 'V', 'F', 'S' });

	/**
	 * Flag for container values. If set inside a value then the value is a
	 * container of other nodes otherwise it is a file.
	 */
	private static final int VALUE_CONTAINER_FLAG = 0x80000000;

	/**
	 * Specifier for path node value. If path string length is this then value
	 * follows.
	 */
	private static final int VALUE_PATH_STRING_LENGTH = 0xFF;

	private byte version = 0;
	private int flags = 0;
	private int encodingKeySize = 0;
	private int patchKeySize = 0;
	private int pathOffset = 0;
	private int pathSize = 0;
	private int fileReferenceOffset = 0;
	private int fileReferenceSize = 0;
	private int cascReferenceOffset = 0;
	private int cascReferenceSize = 0;
	private int maximumPathDepth = 0;

	private int contentsOffsetSize = 0;
	private ByteBuffer pathBuffer = null;
	private ByteBuffer logicalBuffer = null;
	private ByteBuffer storageBuffer = null;

	/**
	 * The offset into the content buffer is a special type that uses the minimum
	 * number of bytes to hold the largest offset. Hence non-standard types such as
	 * 3 bytes long big-endian integer are possible so a special buffer is needed to
	 * decode these numbers.
	 */
	private final ByteBuffer contentsOffsetDecoder;
	
	/** The storage entries have no ESpec index byte unless the TVFS has write support (flags & 2). */
	private static final int WRITE_SUPPORT = 0x2;

	/** Forces entries without the ESpec byte whatever the flags say; the flags decide otherwise. */
	private final boolean old131Format;

	public TVFSDecoder(final boolean old131Format) {
		contentsOffsetDecoder = ByteBuffer.allocate(Integer.BYTES);
		this.old131Format = old131Format;
	}

	/** Checks every node of the file once, as they are read again when asked for. */
	private void checkContainer(final Paths paths, final int from, final int to) throws MalformedCASCStructureException {
		for (int position = from; position < to;) {
			position = checkNode(paths, position, to);
		}
	}

	private int checkNode(final Paths paths, final int from, final int to) throws MalformedCASCStructureException {
		int position = from;
		int pathStringLength;
		while ((position < to) && ((pathStringLength = paths.unsigned(position)) != VALUE_PATH_STRING_LENGTH)) {
			position += 1 + pathStringLength;
		}
		position += 1;
		if ((position + Integer.BYTES) > to) {
			throw new MalformedCASCStructureException("path stream goes beyond path container");
		}
		final int value = References.readInt(paths.bytes, position);
		if ((value & VALUE_CONTAINER_FLAG) == 0) {
			getFileReferences(value);
			return position + Integer.BYTES;
		}
		final int containerSize = value & ~VALUE_CONTAINER_FLAG;
		if ((containerSize < Integer.BYTES) || (containerSize > (to - position))) {
			throw new MalformedCASCStructureException("prefix node container extends beyond path container");
		}
		checkContainer(paths, position + Integer.BYTES, position + containerSize);
		return position + containerSize;
	}

	/** The path stream of one TVFS file, checked, from which its nodes are read. Any thread. */
	static final class Paths {
		static final int ANY_BYTE = -2;

		private final byte[] bytes;
		private final References references;

		Paths(final ByteBuffer pathBuffer, final References references) {
			this.bytes = References.wholeOf(pathBuffer);
			this.references = references;
		}

		private int unsigned(final int position) {
			return Byte.toUnsignedInt(this.bytes[position]);
		}

		PathNode[] read(final int from, final int to, final int nextByte) {
			final List<PathNode> nodes = new ArrayList<>(4);
			int position = from;
			while (position < to) {
				if ((nextByte != ANY_BYTE) && (unsigned(position) != VALUE_PATH_STRING_LENGTH)
						&& (unsigned(position) != 0) && (unsigned(position + 1) != nextByte)) {
					position = skip(position);
					continue;
				}
				final List<byte[]> pathFragments = new ArrayList<>(2);
				int pathStringLength;
				while ((pathStringLength = unsigned(position++)) != VALUE_PATH_STRING_LENGTH) {
					pathFragments.add(Arrays.copyOfRange(this.bytes, position, position + pathStringLength));
					position += pathStringLength;
				}
				final int value = References.readInt(this.bytes, position);
				if ((value & VALUE_CONTAINER_FLAG) != 0) {
					final int end = position + (value & ~VALUE_CONTAINER_FLAG);
					nodes.add(new PrefixNode(pathFragments, this, position + Integer.BYTES, end));
					position = end;
				}
				else {
					nodes.add(new FileNode(pathFragments, this.references, value));
					position += Integer.BYTES;
				}
			}
			return nodes.toArray(new PathNode[0]);
		}

		private int skip(final int from) {
			int position = from;
			int pathStringLength;
			while ((pathStringLength = unsigned(position++)) != VALUE_PATH_STRING_LENGTH) {
				position += pathStringLength;
			}
			final int value = References.readInt(this.bytes, position);
			return position + ((value & VALUE_CONTAINER_FLAG) != 0 ? value & ~VALUE_CONTAINER_FLAG : Integer.BYTES);
		}
	}

	private boolean hasEspecIndex() {
		return !old131Format && ((flags & WRITE_SUPPORT) != 0);
	}

	private StorageReference[] getFileReferences(final int fileOffset) throws MalformedCASCStructureException {
		if (fileOffset > logicalBuffer.limit()) {
			throw new MalformedCASCStructureException("logical offset beyond file reference chunk");
		}
		logicalBuffer.position(fileOffset);

		StorageReference[] references;

		try {
			final int referenceCount = Byte.toUnsignedInt(logicalBuffer.get());
			references = new StorageReference[referenceCount];
			for (int i = 0; i < referenceCount; i += 1) {
				final long offset = Integer.toUnsignedLong(logicalBuffer.getInt());
				final long size = Integer.toUnsignedLong(logicalBuffer.getInt());

				logicalBuffer.get(contentsOffsetDecoder.array(), Integer.BYTES - contentsOffsetSize,
						contentsOffsetSize);
				final int cascReferenceOffset = contentsOffsetDecoder.getInt(0);

				if (cascReferenceOffset > storageBuffer.limit()) {
					throw new MalformedCASCStructureException("storage offset beyond casc reference chunk");
				}
				storageBuffer.position(cascReferenceOffset);

				try {
					final byte[] encodingKeyDecoder = new byte[encodingKeySize];
					storageBuffer.get(encodingKeyDecoder);

					final int physicalSize = storageBuffer.getInt();
					if (hasEspecIndex()) {
						storageBuffer.get();
					}
					final int actualSize = storageBuffer.getInt();

					final StorageReference reference = new StorageReference(offset, size, new Key(encodingKeyDecoder),
							physicalSize, actualSize);
					references[i] = reference;
				} catch (final BufferUnderflowException e) {
					throw new MalformedCASCStructureException("storage goes out of bounds");
				}
			}
		} catch (final BufferUnderflowException e) {
			throw new MalformedCASCStructureException("logical reference goes out of bounds");
		}

		return references;
	}

	public TVFSFile loadFile(final ByteBuffer fileBuffer) throws IOException {
		final ByteBuffer localBuffer = fileBuffer.slice();

		// check identifier

		if ((localBuffer.remaining() < IDENTIFIER.remaining())
				|| !localBuffer.limit(IDENTIFIER.remaining()).equals(IDENTIFIER)) {
			throw new MalformedCASCStructureException("missing TVFS identifier");
		}

		// decode header

		localBuffer.limit(localBuffer.capacity());
		localBuffer.position(IDENTIFIER.remaining());

		try {
			version = localBuffer.get();
			if (version != 1) {
				throw new UnsupportedOperationException("unsupported TVFS version: " + version);
			}
			final int headerSize = Byte.toUnsignedInt(localBuffer.get());
			if (headerSize > localBuffer.capacity()) {
				throw new MalformedCASCStructureException("TVFS header extends past end of file");
			}
			localBuffer.limit(headerSize);

			encodingKeySize = Byte.toUnsignedInt(localBuffer.get());
			patchKeySize = Byte.toUnsignedInt(localBuffer.get());
			flags = localBuffer.getInt();

			pathOffset = localBuffer.getInt();
			pathSize = localBuffer.getInt();
			if ((Integer.toUnsignedLong(pathOffset) + Integer.toUnsignedLong(pathSize)) > localBuffer.capacity()) {
				throw new MalformedCASCStructureException("path stream extends past end of file");
			}

			fileReferenceOffset = localBuffer.getInt();
			fileReferenceSize = localBuffer.getInt();
			if ((Integer.toUnsignedLong(fileReferenceOffset) + Integer.toUnsignedLong(fileReferenceSize)) > localBuffer
					.capacity()) {
				throw new MalformedCASCStructureException("logical data extends past end of file");
			}

			cascReferenceOffset = localBuffer.getInt();
			cascReferenceSize = localBuffer.getInt();
			if ((Integer.toUnsignedLong(cascReferenceOffset) + Integer.toUnsignedLong(cascReferenceSize)) > localBuffer
					.capacity()) {
				throw new MalformedCASCStructureException("storage data extends past end of file");
			}

			maximumPathDepth = Short.toUnsignedInt(localBuffer.getShort());
		} catch (final BufferUnderflowException e) {
			throw new MalformedCASCStructureException("header goes out of bounds");
		}

		contentsOffsetSize = Math.max(1, Integer.BYTES - (Integer.numberOfLeadingZeros(cascReferenceSize) / Byte.SIZE));
		contentsOffsetDecoder.putInt(0, 0);

		localBuffer.limit(pathOffset + pathSize);
		localBuffer.position(pathOffset);
		pathBuffer = localBuffer.slice();
		localBuffer.clear();

		localBuffer.limit(fileReferenceOffset + fileReferenceSize);
		localBuffer.position(fileReferenceOffset);
		logicalBuffer = localBuffer.slice();
		localBuffer.clear();

		localBuffer.limit(cascReferenceOffset + cascReferenceSize);
		localBuffer.position(cascReferenceOffset);
		storageBuffer = localBuffer.slice();
		localBuffer.clear();

		final Paths paths = new Paths(pathBuffer, new References(logicalBuffer, storageBuffer, encodingKeySize,
				contentsOffsetSize, hasEspecIndex()));
		checkContainer(paths, 0, paths.bytes.length);
		final List<PathNode> rootNodes = Arrays.asList(paths.read(0, paths.bytes.length, Paths.ANY_BYTE));
		// The decoder lives as long as the storage and would keep the whole file.
		pathBuffer = null;
		logicalBuffer = null;
		storageBuffer = null;
		final TVFSFile tvfsFile = new TVFSFile(version, flags, encodingKeySize, patchKeySize, maximumPathDepth,
				rootNodes);

		return tvfsFile;
	}

	/**
	 * The file reference and storage chunks of a TVFS file, which its file nodes read their storage references from.
	 * Only references checked by {@link TVFSDecoder#getFileReferences} are read, so reading them cannot fail.
	 */
	static final class References {
		private final byte[] logical;
		private final byte[] storage;
		private final int encodingKeySize;
		private final int contentsOffsetSize;
		private final boolean especIndex;

		References(final ByteBuffer logicalBuffer, final ByteBuffer storageBuffer, final int encodingKeySize,
				final int contentsOffsetSize, final boolean especIndex) {
			this.logical = wholeOf(logicalBuffer);
			this.storage = wholeOf(storageBuffer);
			this.encodingKeySize = encodingKeySize;
			this.contentsOffsetSize = contentsOffsetSize;
			this.especIndex = especIndex;
		}

		private static byte[] wholeOf(final ByteBuffer buffer) {
			final ByteBuffer whole = buffer.duplicate();
			whole.clear();
			final byte[] bytes = new byte[whole.remaining()];
			whole.get(bytes);
			return bytes;
		}

		int count(final int fileOffset) {
			return Byte.toUnsignedInt(this.logical[fileOffset]);
		}

		StorageReference get(final int fileOffset, final int index) {
			if ((index < 0) || (index >= count(fileOffset))) {
				throw new IndexOutOfBoundsException("file reference " + index);
			}
			int position = fileOffset + 1 + (index * (Integer.BYTES + Integer.BYTES + this.contentsOffsetSize));
			final long offset = Integer.toUnsignedLong(readInt(this.logical, position));
			position += Integer.BYTES;
			final long size = Integer.toUnsignedLong(readInt(this.logical, position));
			position += Integer.BYTES;
			int cascReferenceOffset = 0;
			for (int i = 0; i < this.contentsOffsetSize; i++) {
				cascReferenceOffset = (cascReferenceOffset << Byte.SIZE) | Byte.toUnsignedInt(this.logical[position++]);
			}

			int storagePosition = cascReferenceOffset;
			final byte[] encodingKey = new byte[this.encodingKeySize];
			System.arraycopy(this.storage, storagePosition, encodingKey, 0, this.encodingKeySize);
			storagePosition += this.encodingKeySize;
			final int physicalSize = readInt(this.storage, storagePosition);
			storagePosition += Integer.BYTES;
			if (this.especIndex) {
				storagePosition += 1;
			}
			final int actualSize = readInt(this.storage, storagePosition);
			return new StorageReference(offset, size, new Key(encodingKey), physicalSize, actualSize);
		}

		private static int readInt(final byte[] bytes, final int position) {
			return ((bytes[position] & 0xFF) << 24) | ((bytes[position + 1] & 0xFF) << 16)
					| ((bytes[position + 2] & 0xFF) << 8) | (bytes[position + 3] & 0xFF);
		}
	}
}
