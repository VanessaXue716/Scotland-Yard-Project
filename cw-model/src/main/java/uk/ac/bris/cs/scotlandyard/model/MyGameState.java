package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
//Third party imports (Guava) used for lists,maps and sets that cannot be modified

import java.util.Objects;
import java.util.Optional;

import jakarta.annotation.Nonnull;
//Third party import (Jakarta) for @Nonnull to use in API method signatures

import uk.ac.bris.cs.scotlandyard.model.Board.GameState;
import uk.ac.bris.cs.scotlandyard.model.Piece.Detective;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Ticket;

import static uk.ac.bris.cs.scotlandyard.model.Piece.MrX.MRX;

//Create final class MyGameState that implements GameState interface from Board API
final class MyGameState implements GameState {

    // Creating immutable (private and final) snapshot fields stored by this GameState instance
    private final GameSetup setup;                 // Game setup, rules/map/rounds etc.
    private final Player mrX;                      // Mr X's current state (piece/location/tickets)
    private final ImmutableList<Player> detectives; // detectives' current states in turn order
    private final ImmutableList<LogEntry> mrXTravelLog; // MrX's travel log (hidden/revealed entries)

    // Turn tracking
    private final ImmutableSet<Piece> remaining;

    // Precomputed available moves and winner
    private final ImmutableSet<Move> availableMoves;
    private final ImmutableSet<Piece> winner;

    // Lookup maps for player information
    private final ImmutableMap<Piece, Player> playerByPiece;
    private final ImmutableMap<Detective, Player> detectiveByPiece;


    // Constructing a GameState
    MyGameState(
            @Nonnull GameSetup setup,
            @Nonnull Player mrX,
            @Nonnull ImmutableList<Player> detectives,
            @Nonnull ImmutableList<LogEntry> mrXTravelLog,
            @Nonnull ImmutableSet<Piece> remaining,
            @Nonnull ImmutableSet<Move> availableMoves,
            @Nonnull ImmutableSet<Piece> winner
    ) {
        // Stores information in final fields
        this.setup = Objects.requireNonNull(setup);
        this.mrX = Objects.requireNonNull(mrX);
        this.detectives = Objects.requireNonNull(detectives);
        this.mrXTravelLog = Objects.requireNonNull(mrXTravelLog);
        this.remaining = Objects.requireNonNull(remaining);
        this.availableMoves = Objects.requireNonNull(availableMoves);
        this.winner = Objects.requireNonNull(winner);

        // Build lookup maps
        // MrX is indexed by his piece, and detectives are indexed by their pieces and detective type
        ImmutableMap.Builder<Piece, Player>pBuilder = ImmutableMap.builder(); //Key: piece, Value: player
        ImmutableMap.Builder<Detective, Player>dBuilder = ImmutableMap.builder(); //Key: detective piece, Value: player

        // Maps pieces to players
        pBuilder.put(mrX.piece(), mrX); // index MrX by his piece
        for (Player d : detectives) {
            pBuilder.put(d.piece(), d);                // index detective by their piece
            dBuilder.put((Detective) d.piece(), d);
        }

        this.playerByPiece = pBuilder.build();
        this.detectiveByPiece = dBuilder.build();
    }



    // Implementation of all API methods using stored fields and lookup maps
    // We need nonnull and override annotations for all API methods to satisfy UI and ensure null safety

    // return stored setup
    @Nonnull @Override public GameSetup getSetup() {
        return setup;
    }

    // Build and return set of all player pieces (MrX & detectives)
    @Nonnull @Override public ImmutableSet<Piece> getPlayers() {
        ImmutableSet.Builder<Piece> b = ImmutableSet.builder();
        b.add(mrX.piece());
        for (Player d : detectives) b.add(d.piece());
        return b.build();
    }

    // Return location of detective using detectiveByPiece map lookup; if not found, return empty
    @Nonnull @Override public Optional<Integer> getDetectiveLocation(Detective detective) {
        Player d = detectiveByPiece.get(detective);
        return d == null ? Optional.empty() : Optional.of(d.location());
    }

    // Return TicketBoard with ticket counts by piece lookup; if piece not found, return empty
    @Nonnull @Override public Optional<TicketBoard> getPlayerTickets(Piece piece) {
        Player p = playerByPiece.get(piece);
        if (p == null) return Optional.empty();
        // Return tickets by looking up the player's ticket map and returning a lambda that gets the count for a given ticket
        return Optional.of((Ticket t) -> p.tickets().getOrDefault(t, 0));
    }

    // Return MrX's travel log
    @Nonnull @Override public ImmutableList<LogEntry> getMrXTravelLog() {
        return mrXTravelLog; // return stored travel log
    }

    // Return winner (empty if none)
    @Nonnull @Override public ImmutableSet<Piece> getWinner() {
        return winner; // return cached winner set (empty if none)
    }

    // Return available moves for current turn
    @Nonnull @Override public ImmutableSet<Move> getAvailableMoves() {
        return availableMoves; // return cached legal moves for the current turn/phase
    }




    // GameState API method
    // We will come back to this in later stages
    // Purpose is to apply a move and return a NEW GameState
    // First we must implement the logic to compute available moves and winner, then we can implement this method to apply moves and advance the game state
    @Nonnull @Override public GameState advance(Move move) {
        // Not implemented yet: eventually this should apply `move` and return a NEW MyGameState.
        throw new UnsupportedOperationException("Not implemented yet");
    }




    // Returns boolean: Method to check if it is MrX's turn
    boolean isMrXTurn() {
        // {MRX} means it's MrX's turn
        return remaining.equals(ImmutableSet.of(MRX));
    }

    // Method to check remaining players
    // We will use this to determine turn order
    @Nonnull ImmutableSet<Piece> remaining() {
        return remaining; // expose remaining set for package-internal logic
    }
}