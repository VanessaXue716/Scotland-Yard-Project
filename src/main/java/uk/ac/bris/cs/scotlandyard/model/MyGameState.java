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
        this.availableMoves = calculateAvailableMoves();//change for winner logic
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




    // GameState API method advance
    // Purpose is to apply a move and return a NEW GameState
    @Nonnull @Override public GameState advance(Move move) {
        Objects.requireNonNull(move);

        if (!availableMoves.contains(move)) {
            throw new IllegalArgumentException("Illegal move: " + move);
        }

        // Single moves
        if (move instanceof Move.SingleMove) {
            Move.SingleMove single = (Move.SingleMove) move;

            // MrX single move
            if (single.commencedBy().isMrX()) {

                // Update MrX tickets/location
                Player newMrX = mrX.use(single.ticket).at(single.destination);

                // append 1 log entry (hidden/reveal)
                boolean reveal = setup.moves.get(mrXTravelLog.size());
                LogEntry newEntry = reveal
                        ? LogEntry.reveal(single.ticket, single.destination)
                        : LogEntry.hidden(single.ticket);

                ImmutableList<LogEntry> newLog = ImmutableList.<LogEntry>builder()
                        .addAll(mrXTravelLog)
                        .add(newEntry)
                        .build();

                // detectives to play next
                ImmutableSet.Builder<Piece> remB = ImmutableSet.builder();
                for (Player d : detectives) remB.add(d.piece());
                ImmutableSet<Piece> newRemaining = remB.build();

                return new MyGameState(setup, newMrX, detectives, newLog, newRemaining,
                        ImmutableSet.of(), ImmutableSet.of());
            }

            // Detective single move
            // spend ticket, move detective, give ticket to MrX
            Player detective = getDetectivePlayerByPiece(single.commencedBy());

            Player newDetective = detective.use(single.ticket).at(single.destination);
            Player newMrX = mrX.give(single.ticket); // detective ticket goes to MrX

            ImmutableList<Player> newDetectives = replaceDetective(newDetective);

            // Remove current detective from remaining
            ImmutableSet.Builder<Piece> remB = ImmutableSet.builder();
            for (Piece p : remaining) {
                if (!p.equals(single.commencedBy())) remB.add(p);
            }
            ImmutableSet<Piece> newRemaining = remB.build();

            // If all detectives have played, MrX to play next
            if (newRemaining.isEmpty()) newRemaining = ImmutableSet.of(MRX);

            return new MyGameState(setup, newMrX, newDetectives, mrXTravelLog, newRemaining,
                    ImmutableSet.of(), ImmutableSet.of());
        }

        // MrX double move
        if (move instanceof Move.DoubleMove) {
            Move.DoubleMove dm = (Move.DoubleMove) move;

            // use DOUBLE + two tickets at destination2
            Player newMrX = mrX
                    .use(Ticket.DOUBLE)
                    .use(dm.ticket1)
                    .use(dm.ticket2)
                    .at(dm.destination2);

            // append 2 log entries
            int idx1 = mrXTravelLog.size();
            int idx2 = mrXTravelLog.size() + 1;

            boolean reveal1 = setup.moves.get(idx1);
            boolean reveal2 = setup.moves.get(idx2);

            LogEntry e1 = reveal1
                    ? LogEntry.reveal(dm.ticket1, dm.destination1)
                    : LogEntry.hidden(dm.ticket1);

            LogEntry e2 = reveal2
                    ? LogEntry.reveal(dm.ticket2, dm.destination2)
                    : LogEntry.hidden(dm.ticket2);

            ImmutableList<LogEntry> newLog = ImmutableList.<LogEntry>builder()
                    .addAll(mrXTravelLog)
                    .add(e1)
                    .add(e2)
                    .build();

            // After MrX double move, go to detectives
            ImmutableSet.Builder<Piece> remB = ImmutableSet.builder();
            for (Player d : detectives) remB.add(d.piece());
            ImmutableSet<Piece> newRemaining = remB.build();

            return new MyGameState(setup, newMrX, detectives, newLog, newRemaining,
                    ImmutableSet.of(), ImmutableSet.of());
        }

        throw new UnsupportedOperationException("Unknown move type: " + move);
    }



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

    // Get detective player by piece, finds the detective player object when applying a detective move
    private Player getDetectivePlayerByPiece(Piece detectivePiece) {
        for (Player d : detectives) {
            if (d.piece().equals(detectivePiece)) return d;
        }
        throw new IllegalArgumentException("Detective not found: " + detectivePiece);
    }

    // Used when applying a detective move to create a new list of detectives with one detective replaced by an updated version
    private ImmutableList<Player> replaceDetective(Player updatedDetective) {
        ImmutableList.Builder<Player> b = ImmutableList.builder();
        for (Player d : detectives) {
            b.add(d.piece().equals(updatedDetective.piece()) ? updatedDetective : d);
        }
        return b.build();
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

       // make sure mrX meets all the condition for double move
        if(! mrXToPlay()){return ImmutableSet.of();}
        if(! mrX.has(Ticket.DOUBLE)){return ImmutableSet.of();}
        if(mrXTravelLog.size() + 2>setup.moves.size()){return ImmutableSet.of();}
        ImmutableSet.Builder<Move.DoubleMove> doubles = ImmutableSet.builder();

        for (Move.SingleMove first : generateSingleMoves(mrX, occupiedDetectiveLocations)) {
            // pay DOUBLE up-front, plus first leg ticket
            Player afterFirst = mrX.use(Ticket.DOUBLE).use(first.ticket).at(first.destination);
            for (Move.SingleMove second : generateSingleMoves(afterFirst, occupiedDetectiveLocations)) {
                doubles.add(new Move.DoubleMove(
                        mrX.piece(),
                        first.source(), first.ticket, first.destination,
                        second.ticket, second.destination
                ));
            }
        }
        return doubles.build();
    }

    private ImmutableSet<Move> remainingDetectiveMoves() {
        ImmutableSet.Builder<Move> moves = ImmutableSet.builder();

        for (Player d : detectives) {
            if (!remaining.contains(d.piece())) continue;

            ImmutableSet<Integer> occupiedByOthers = detectives.stream()
                    .filter(other -> !other.equals(d))
                    .map(Player::location)
                    .collect(ImmutableSet.toImmutableSet());

            moves.addAll(generateSingleMoves(d, occupiedByOthers));
        }

        return moves.build();
    }




    private ImmutableSet<Piece> calculateWinner() {
        // 1. Detectives catch MrX
        for (Player d : detectives) {
            if (d.location() == mrX.location()) {
                ImmutableSet.Builder<Piece> winners = ImmutableSet.builder();
                for (Player detective : detectives) winners.add(detective.piece());
                return winners.build();
            }
        }

        // 2. MrX survives all rounds
        if (mrXToPlay()&&mrXTravelLog.size() == setup.moves.size()) {
            return ImmutableSet.of(MRX);
        }

        // 3. Check whether all detectives in the whole game are stuck
        if (mrXToPlay()) {
            boolean mrXCanMove = !generateSingleMoves(mrX, detectiveLocations()).isEmpty() ||
                    !generateDoubleMoves(mrX, detectiveLocations()).isEmpty();
            if (!mrXCanMove) {
                return detectives.stream().map(Player::piece).collect(ImmutableSet.toImmutableSet());
            }
        }

        // 4. all detectives could not move, mrx wins
        boolean anyDetectiveCanMove = false;
        for (Player d : detectives) {
            ImmutableSet<Integer> occupiedByOthers = detectives.stream()
                    .filter(other -> !other.equals(d))
                    .map(Player::location)
                    .collect(ImmutableSet.toImmutableSet());

            //remain single move and not in other detectives node
            if (!generateSingleMoves(d, occupiedByOthers).isEmpty()) {
                anyDetectiveCanMove = true;
                break;// break from calculate
            }
        }
        if (!anyDetectiveCanMove) return ImmutableSet.of(MRX);// no detectives can move

        //4.Check whether it is effectively MrX's turn
        boolean effectiveMrXTurn = mrXToPlay() || remainingDetectiveMoves().isEmpty();

        if (effectiveMrXTurn) {
            boolean mrXCanMove =
                    !generateSingleMoves(mrX, detectiveLocations()).isEmpty() ||
                            !generateDoubleMoves(mrX, detectiveLocations()).isEmpty();

            if (!mrXCanMove) {
                return detectives.stream()
                        .map(Player::piece)
                        .collect(ImmutableSet.toImmutableSet());
            }
        }

        return ImmutableSet.of();
    }

    private ImmutableSet<Move> calculateAvailableMoves() {
        if (!winner.isEmpty()) return ImmutableSet.of();//if winner is available then game ends

        ImmutableSet<Integer> occupied = detectiveLocations();

        // Normal MrX turn
        if (mrXToPlay()) {
            ImmutableSet.Builder<Move> moves = ImmutableSet.builder();
            moves.addAll(generateSingleMoves(mrX, occupied));
            moves.addAll(generateDoubleMoves(mrX, occupied));
            return moves.build();
        }

        // Detectives' turn: try remaining detectives first
        ImmutableSet<Move> detectiveMoves = remainingDetectiveMoves();
        if (!detectiveMoves.isEmpty()) return detectiveMoves;

        // If remaining detectives are all stuck, skip to MrX
        ImmutableSet.Builder<Move> mrXMoves = ImmutableSet.builder();
        mrXMoves.addAll(generateSingleMoves(mrX, occupied));
        mrXMoves.addAll(generateDoubleMoves(mrX, occupied));
        return mrXMoves.build();
    }
}