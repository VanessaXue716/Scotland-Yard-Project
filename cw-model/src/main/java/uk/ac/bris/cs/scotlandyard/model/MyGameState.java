package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
//Third party imports (Guava) used for lists,maps and sets that cannot be modified

import java.util.Objects;
import java.util.Optional;

import jakarta.annotation.Nonnull;
//Third party import (Jakarta) for @Nonnull to use in API method signatures

import javafx.scene.shape.MoveTo;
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

        // Build lookup maps
        // MrX is indexed by his piece, and detectives are indexed by their pieces and detective type
        ImmutableMap.Builder<Piece, Player> pBuilder = ImmutableMap.builder(); //Key: piece, Value: player
        ImmutableMap.Builder<Detective, Player> dBuilder = ImmutableMap.builder(); //Key: detective piece, Value: player

        // Maps pieces to players
        pBuilder.put(mrX.piece(), mrX); // index MrX by his piece
        for (Player d : detectives) {
            pBuilder.put(d.piece(), d);                // index detective by their piece
            dBuilder.put((Detective) d.piece(), d);
        }

        this.playerByPiece = pBuilder.build();
        this.detectiveByPiece = dBuilder.build();
        this.winner = calculateWinner();
        this.availableMoves = this.winner.isEmpty() ? calculateAvailableMoves() : ImmutableSet.of();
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
       Objects.requireNonNull(move);

       if(!availableMoves.contains(move)){
           throw new IllegalArgumentException("Illegal move: " + move);
       }

       if(move instanceof Move.SingleMove){
           Move.SingleMove single=(Move.SingleMove) move;

           if(single.commencedBy().isMrX()){
               Player newMrx = mrXPlayer().use(single.ticket).at(single.destination);
               boolean reveal = setup.moves.get(mrXTravelLog.size());
               LogEntry newEntry = reveal ? LogEntry.reveal(single.ticket, single.destination) : LogEntry.hidden(single.ticket);

               ImmutableList.Builder<LogEntry> logBuilder = ImmutableList.builder();
               logBuilder.addAll(mrXTravelLog);
               logBuilder.add(newEntry);
               ImmutableList<LogEntry> newLog = logBuilder.build();

               ImmutableSet.Builder<Piece> remainingBuilder = ImmutableSet.builder();
               for(Player d : detectives){remainingBuilder.add(d.piece());}
               ImmutableSet<Piece> newRemaining = remainingBuilder.build();
               return new MyGameState(setup, newMrx,detectives, newLog, newRemaining, ImmutableSet.of(), ImmutableSet.of());
           }

           for(Player d : detectives){
               Player newdetective = d.use(single.ticket).at(single.destination);
               ImmutableList.Builder

           }


       }
        throw new UnsupportedOperationException("Not implemented yet");
    }

    //CHANGES FROM HERE
    ImmutableSet<Integer> detectiveLocations(){
        ImmutableSet.Builder<Integer> locations = ImmutableSet.builder();
        for (Player d : detectives) {
            locations.add(d.location());
        }
        return locations.build();
    }

    boolean isDetectiveLocation(int node){
        return detectiveLocations().contains(node);
    }

    Optional<Player> detectiveByPiece(Detective d) {
        return Optional.ofNullable(this.detectiveByPiece.get(d));
    }

    Player mrXPlayer() {
        return mrX;
    }

    // Returns boolean: Method to check if it is MrX's turn
    boolean mrXToPlay() {
        // {MRX} means it's MrX's turn
        return remaining.equals(ImmutableSet.of(MRX));
    }

    ImmutableSet<Piece> detectivesRemaining() {
        if (mrXToPlay()) return ImmutableSet.of();

        ImmutableSet.Builder<Piece> pieces = ImmutableSet.builder();
        for (Piece p : remaining) {
            if (p.isDetective()) pieces.add(p);
        }
        return pieces.build();
    }

    private ImmutableSet<Move.SingleMove> generateSingleMoves(
            Player p,
            ImmutableSet<Integer> occupiedDetectiveLocations) {

        ImmutableSet.Builder<Move.SingleMove> moves = ImmutableSet.builder();
        int source = p.location();

        for (int destination : setup.graph.adjacentNodes(source)) {

            // goal place don't have detectives
            if (occupiedDetectiveLocations.contains(destination)) continue;

            for (var transport : setup.graph.edgeValueOrDefault(source, destination, ImmutableSet.of())) {
                Ticket required = transport.requiredTicket();

                // normal tickets
                if (p.has(required)) {
                    moves.add(new Move.SingleMove(p.piece(), source, required, destination));
                }

                // MrX can use SECRET for normal ways
                if (p.isMrX() && required != Ticket.SECRET && p.has(Ticket.SECRET)) {
                    moves.add(new Move.SingleMove(p.piece(), source, Ticket.SECRET, destination));
                }
            }
        }

        return moves.build();
    }

    //double moves
    private ImmutableSet<Move.DoubleMove> generateDoubleMoves(
            Player mrX,
            ImmutableSet<Integer> occupiedDetectiveLocations){

        ImmutableSet.Builder<Move.DoubleMove> doubles = ImmutableSet.builder();
       // make sure mrX meets all the condition for double move
        if(! mrXToPlay()){return doubles.build();}
        if(! mrX.has(Ticket.DOUBLE)){return doubles.build();}
        if(setup.moves.size() - mrXTravelLog.size()<2){return doubles.build();}
        // double move= two single moves
        for (Move.SingleMove first : generateSingleMoves(mrX , occupiedDetectiveLocations)){
            Player afterFirst = mrX.use(first.ticket).at(first.destination);

            for(Move.SingleMove second : generateSingleMoves(afterFirst, occupiedDetectiveLocations)){

                doubles.add(new Move.DoubleMove(
                        mrX.piece(), first.source(), first.ticket, first.destination,
                        second.ticket, second.destination
                ));
            }
        }
        return doubles.build();

    }

    private ImmutableSet<Move> calculateAvailableMoves() {
        ImmutableSet.Builder<Move> moves = ImmutableSet.builder();
        ImmutableSet<Integer> occupied = detectiveLocations();

        if (mrXToPlay()) {
            moves.addAll(generateSingleMoves(mrX, occupied));
            moves.addAll(generateDoubleMoves(mrX, occupied));
        } else {
            for (Player d : detectives) {
                if (remaining.contains(d.piece())) {
                    moves.addAll(generateSingleMoves(d, occupied));
                }
            }
        }

        return moves.build();
    }

    private ImmutableSet<Piece> calculateWinner() {

        // 1. detective catch MrX
        for (Player d : detectives) {
            if (d.location() == mrX.location()) {
                ImmutableSet.Builder<Piece> winners = ImmutableSet.builder();
                for (Player detective : detectives) winners.add(detective.piece());
                return winners.build();
            }
        }

        // 2. no avaliable moves
        ImmutableSet<Move> moves = calculateAvailableMoves();
        if (moves.isEmpty()) {
            if (mrXToPlay()) {
                ImmutableSet.Builder<Piece> winners = ImmutableSet.builder();
                for (Player detective : detectives) winners.add(detective.piece());
                return winners.build();
            } else {
                return ImmutableSet.of(MRX);
            }
        }

        // 3. rounds to 0，and MrX wins
        if (mrXTravelLog.size() == setup.moves.size()) {
            return ImmutableSet.of(MRX);
        }

        return ImmutableSet.of();
    }
    //CHANGES TO HERE





    // Method to check remaining players
    // We will use this to determine turn order
    @Nonnull ImmutableSet<Piece> remaining() {
        return remaining; // expose remaining set for package-internal logic
    }
}