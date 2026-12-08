package edu.usc.cis2103.poker;

import java.util.List;

/** A public action by the human player, saved with the state visible at that moment. */
public record HandActionObservation(ActionType action, int contribution, int potBefore,
                                    int currentBetBefore, int amountToCall,
                                    int currentBetAfter, boolean allIn,
                                    List<Card> board) {
    public HandActionObservation {
        board = List.copyOf(board);
    }
}
