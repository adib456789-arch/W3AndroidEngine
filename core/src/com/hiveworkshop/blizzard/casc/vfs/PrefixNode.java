package com.hiveworkshop.blizzard.casc.vfs;

import java.util.List;

/**
 * Prefix nodes generate a path prefix for other nodes.
 */
public class PrefixNode extends PathNode {
	private final TVFSDecoder.Paths paths;
	private final int nodesOffset;
	private final int nodesEnd;

	/**
	 * @param paths       the path stream of the TVFS file the node is in
	 * @param nodesOffset where the nodes it is a prefix of start in it
	 */
	protected PrefixNode(final List<byte[]> pathFragments, final TVFSDecoder.Paths paths, final int nodesOffset,
			final int nodesEnd) {
		super(pathFragments);
		this.paths = paths;
		this.nodesOffset = nodesOffset;
		this.nodesEnd = nodesEnd;
	}

	/**
	 * The nodes this node forms a prefix of, read from the path stream at each call: they differ in their first byte,
	 * so they are few, while a tree of all of them took several times the memory of the stream for as long as the
	 * storage was open.
	 */
	public PathNode[] readNodes() {
		return this.paths.read(this.nodesOffset, this.nodesEnd, TVFSDecoder.Paths.ANY_BYTE);
	}

	/**
	 * The nodes, in their order, that a path can go on to whose next byte is the given one: those that start with it and
	 * those that add nothing to the path.
	 *
	 * @param nextByte the byte, or -1 when the fragment of the path ends here
	 */
	public PathNode[] readNodes(final int nextByte) {
		return this.paths.read(this.nodesOffset, this.nodesEnd, nextByte);
	}
}
