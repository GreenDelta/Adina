package com.greendelta.bioheating.io.citygml;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.openlca.commons.Res;

public record OsmStreet(
	String type,
	long id,
	OsmBounds bounds,
	List<Long> nodes,
	List<OsmCoordinate> geometry,
	Map<String, String> tags
) {
	public static Res<List<OsmStreet>> allFrom(
		JsonNode array,
		ObjectMapper mapper
	) {
		if (array == null || !array.isArray()) return Res.error(
			"provided JSON is not an array"
		);

		var streets = new ArrayList<OsmStreet>(array.size());
		for (var e : array) {
			try {
				var street = mapper.treeToValue(e, OsmStreet.class);
				streets.add(street);
			} catch (Exception ex) {
				return Res.error("failed to parse street");
			}
		}
		return Res.ok(streets);
	}

	/// Splits the given ways at their junctions, so that each piece of a way
	/// between two junctions is a separate street. A junction is an inner node
	/// of a way that is used more than once in the given ways. The pieces have
	/// the ID, tags, and bounds of their way; the node of a junction is the
	/// last node of a piece and the first node of the next piece.
	public static List<OsmStreet> splitAtJunctions(List<OsmStreet> ways) {
		var usages = new HashMap<Long, Integer>();
		for (var way : ways) {
			if (way.nodes == null) continue;
			for (var node : way.nodes) {
				usages.merge(node, 1, Integer::sum);
			}
		}
		var pieces = new ArrayList<OsmStreet>(ways.size());
		for (var way : ways) {
			way.splitInto(pieces, usages);
		}
		return pieces;
	}

	private void splitInto(List<OsmStreet> pieces, Map<Long, Integer> usages) {
		// without a node for each point of the geometry, the way is not split
		if (nodes == null || geometry == null || nodes.size() != geometry.size()) {
			pieces.add(this);
			return;
		}
		int last = nodes.size() - 1;
		int start = 0;
		for (int i = 1; i < last; i++) {
			if (usages.getOrDefault(nodes.get(i), 0) > 1) {
				pieces.add(pieceOf(start, i));
				start = i;
			}
		}
		pieces.add(start == 0 ? this : pieceOf(start, last));
	}

	/// The piece of this way from the node at `start` to the node at `end`,
	/// both inclusive.
	private OsmStreet pieceOf(int start, int end) {
		return new OsmStreet(
			type,
			id,
			bounds,
			List.copyOf(nodes.subList(start, end + 1)),
			List.copyOf(geometry.subList(start, end + 1)),
			tags
		);
	}

	public record OsmBounds(
		double minlat,
		double minlon,
		double maxlat,
		double maxlon
	) {}

	public record OsmCoordinate(double lat, double lon) {}
}
