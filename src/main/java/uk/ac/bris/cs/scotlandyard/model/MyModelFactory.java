package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;

import com.google.common.collect.ImmutableSet;
import jakarta.annotation.Nonnull;

import org.checkerframework.checker.nullness.qual.NonNull;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Factory;

/**
 * cw-model
 * Stage 2: Complete this class
 */
public final class MyModelFactory implements Factory<Model> {

	@Nonnull
	@Override
	public Model build(GameSetup setup,
					   Player mrX,
					   ImmutableList<Player> detectives) {

		return new Model() {
			//hold on current state
			private Board.GameState gameState = new MyGameStateFactory().build(setup, mrX, detectives);
			//observer list
			private final java.util.List<Observer> observers = new java.util.concurrent.CopyOnWriteArrayList<>();

			@Override
			@NonNull
			public  Board getCurrentBoard() {
				return gameState;
			}

			@Override

			public void registerObserver( @NonNull Observer observer) {
				if (observer == null) throw new NullPointerException();
				if (observers.contains(observer)) throw new IllegalArgumentException();
				observers.add(observer);

			}

			@Override
			public void unregisterObserver(@NonNull Observer observer) {
				if (observer == null) throw new NullPointerException();
				if (!observers.contains(observer)) throw new IllegalArgumentException();
				observers.remove(observer);

			}

			@Override
			@NonNull
			public  ImmutableSet<Observer> getObservers() {
				return ImmutableSet.copyOf(observers);
			}

			@Override
			public void chooseMove(@NonNull Move move) {
				gameState = gameState.advance(move);

				Observer.Event event = gameState.getWinner().isEmpty() ? Observer.Event.MOVE_MADE : Observer.Event.GAME_OVER;

				for (Observer o : observers) {
					o.onModelChanged(gameState, event);
				}
			}
		};
	}
}
