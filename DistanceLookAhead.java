package uk.ac.bris.cs.scotlandyard.ui.ai;

import jakarta.annotation.Nonnull;
import uk.ac.bris.cs.scotlandyard.model.Board;
import uk.ac.bris.cs.scotlandyard.model.Move;

import java.util.ArrayList;

public final class DistanceLookAhead {

    // Interface for scoring moves, used by bestMove to evaluate each move
    public interface MoveScorer {
        double score(@Nonnull Board board, @Nonnull Move move);
    }

    // Evaluates available moves and returns the one with the highest score
    @Nonnull public static Move bestMove(
            @Nonnull Board board,
            int depth, // Never implemented, but could be used for minimax
            @Nonnull MoveScorer moveScorer) {

        var moves = new ArrayList<>(board.getAvailableMoves());
        if (moves.isEmpty())
            throw new IllegalStateException("No available moves");

        Move best = moves.get(0);
        double bestScore = Double.NEGATIVE_INFINITY;

        for (Move m : moves) {
            double s = moveScorer.score(board, m);
            if (s > bestScore) {
                bestScore = s;
                best = m;
            }
        }

        return best;
    }

}