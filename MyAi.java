package uk.ac.bris.cs.scotlandyard.ui.ai;

import java.util.*;
import java.util.concurrent.TimeUnit;
import jakarta.annotation.Nonnull;
import io.atlassian.fugue.Pair;
import uk.ac.bris.cs.scotlandyard.model.*;

public class MyAi implements Ai {

	@Nonnull @Override public String name() { return "Ai (MrX)"; }

	// From move return destination node
	private int getDestination(Move move) {
		if (move instanceof Move.SingleMove) {
			return ((Move.SingleMove) move).destination;
		}
		if (move instanceof Move.DoubleMove) {
			return ((Move.DoubleMove) move).destination2;
		}
		throw new IllegalArgumentException("Unknown move type");
	}

	// Calculate distance from start to end
	private int getShortestDistance(
			com.google.common.graph.ImmutableValueGraph<Integer, ?> graph,
			int start, int end) {

		if (start == end) return 0;

		Queue<Integer> queue = new LinkedList<>();
		Map<Integer, Integer> visited = new HashMap<>();

		queue.add(start);
		visited.put(start, 0);

		while (!queue.isEmpty()) {
			int current = queue.poll();
			int currentDist = visited.get(current);

			for (int neighbour : graph.adjacentNodes(current)) {
				if (!visited.containsKey(neighbour)) {
					visited.put(neighbour, currentDist + 1);

					if (neighbour == end) return currentDist + 1;

					queue.add(neighbour);
				}
			}
		}
		return 999;
	}

	// Score moves based on distance from detectives and number of adjacent nodes
	@Nonnull @Override public Move pickMove(
			@Nonnull Board board,
			Pair<Long, TimeUnit> timeoutPair) {

		var graph = board.getSetup().graph;

		return DistanceLookAhead.bestMove(board, 1, (b, move) -> {
			int destination = getDestination(move);
			double currentScore = 0.0;

			for (Piece piece : b.getPlayers()) {
				if (piece.isDetective()) {
					Piece.Detective detective = (Piece.Detective) piece;
					Optional<Integer> detectiveLocation = b.getDetectiveLocation(detective);

					if (detectiveLocation.isPresent()) {
						int dist = getShortestDistance(graph, destination, detectiveLocation.get());

						if (dist <= 1) currentScore -= 1000.0;
						else currentScore += dist;
					}
				}
			}

			currentScore += graph.adjacentNodes(destination).size() * 0.5;
			return currentScore;
		});
	}
}