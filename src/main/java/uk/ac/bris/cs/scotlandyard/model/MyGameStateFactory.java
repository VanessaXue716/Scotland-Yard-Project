package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
//Imports

import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import jakarta.annotation.Nonnull;
//Imports

import uk.ac.bris.cs.scotlandyard.model.Board.GameState;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Factory;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Ticket;

import static uk.ac.bris.cs.scotlandyard.model.Piece.MrX.MRX;

/**
 * cw-model
 * Stage 1: Complete this class
 */
public final class MyGameStateFactory implements Factory<GameState> {

	@Nonnull @Override public GameState build(
			GameSetup setup,
			Player mrX,
			ImmutableList<Player> detectives
	) {
		// TODO
		// Check NonNull for all parameters and fields that will be used in the GameState
		Objects.requireNonNull(setup, "setup");
		Objects.requireNonNull(mrX, "mrX");
		Objects.requireNonNull(detectives, "detectives");
		Objects.requireNonNull(setup.graph, "setup.graph");
		Objects.requireNonNull(setup.moves, "setup.moves");

		// Check game length is at least 1 round
		if (setup.moves.isEmpty())
			throw new IllegalArgumentException("Game must have at least 1 round");

		// Check graph is not empty (must have at least 1 node)
		if (setup.graph.nodes().isEmpty())
			throw new IllegalArgumentException("setup.graph must not be empty");

		// Check that the first player is Mr X and has the correct piece
		if (!mrX.piece().isMrX())
			throw new IllegalArgumentException("First player must be Mr X");

		// Check that all detectives have the correct piece and are unique
		for (Player d : detectives) {
			Objects.requireNonNull(d, "detective player");
			if (!d.piece().isDetective())
				throw new IllegalArgumentException("All detectives must have detective pieces");
		}

		// Check no duplicate detective pieces
		Set<Piece> detectivePieces = new HashSet<>();
		for (Player d : detectives) {
			if (!detectivePieces.add(d.piece()))
				throw new IllegalArgumentException("Duplicate detective piece: " + d.piece());

		}

		// Check that all players start at valid locations on the graph
		// 1. Check no duplicate detective locations
		Set<Integer> detectiveLocations = new HashSet<>();
		for (Player d : detectives) {
			if (!detectiveLocations.add(d.location()))
				throw new IllegalArgumentException("Two detectives cannot start at the same location: " + d.location());
		}
		// 2. Check MrX's starting location not occupied by a detective
		if (detectiveLocations.contains(mrX.location()))
			throw new IllegalArgumentException("Mr X cannot start at the same location as a detective: ");

		// 3.check if location really exists in graph.nodes()
		if (!setup.graph.nodes().contains(mrX.location()))
			throw new IllegalArgumentException("Mr X location not in graph: " + mrX.location());

		for (Player d : detectives) {
			if (!setup.graph.nodes().contains(d.location()))
				throw new IllegalArgumentException("Detective location not in graph: " + d.location());
		}


		// Check tickets are valid and non-negative for all players
		for (Player p : ImmutableList.<Player>builder().add(mrX).addAll(detectives).build()) {
			Map<Ticket, Integer> tickets = p.tickets();
			Objects.requireNonNull(tickets, "tickets for player " + p);

			for (Map.Entry<Ticket, Integer> entry : tickets.entrySet()) {
				Ticket ticket = entry.getKey();
				Integer count = entry.getValue();

				if (ticket == null)
					throw new IllegalArgumentException("Null ticket key for player " + p);

				if (count == null || count < 0)
					throw new IllegalArgumentException(
							"Ticket counts must be non-negative for player " + p + ", ticket " + ticket);

				// Detectives must have 0 secret/double (not necessarily absent)
				if (p.piece().isDetective() && (ticket == Ticket.SECRET || ticket == Ticket.DOUBLE) && count != 0)
					throw new IllegalArgumentException(
							"Detectives must have 0 SECRET and 0 DOUBLE tickets: player " + p + ", ticket " + ticket);
			}
		}

		// If all checks pass, create and return a new MyGameState with the provided parameters and empty log, remaining, available moves, and winner
		ImmutableList<LogEntry> log = ImmutableList.of(); // Initial log
		ImmutableSet<Piece> remaining = ImmutableSet.of(MRX); //MrX starts first, so only MRX in the remaining set
		ImmutableSet<Move> availableMoves = ImmutableSet.of(); // Available moves will be computed later start with empty set
		ImmutableSet<Piece> winner = ImmutableSet.of(); // No winner at the start, so empty set
		return new MyGameState(setup, mrX, detectives, log, remaining, availableMoves, winner);
	}
}
