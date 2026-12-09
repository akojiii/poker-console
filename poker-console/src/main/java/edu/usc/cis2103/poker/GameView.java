package edu.usc.cis2103.poker;

import java.util.List;

public record GameView(int pot, int currentBet, int playerBet, int minimumRaise,
                       int playerChips, boolean canRaise, boolean canAllIn,
                       List<Card> communityCards, List<Card> holeCards, int opponentsRemaining) {
    public GameView(int pot, int currentBet, int playerBet, int minimumRaise,
                    int playerChips, boolean canRaise, boolean canAllIn,
                    List<Card> communityCards, List<Card> holeCards) {
        this(pot, currentBet, playerBet, minimumRaise, playerChips, canRaise, canAllIn,
                communityCards, holeCards, 1);
    }

    public GameView {
        communityCards = List.copyOf(communityCards);
        holeCards = List.copyOf(holeCards);
        opponentsRemaining = Math.max(1, opponentsRemaining);
    }

    public int amountToCall() {
        return Math.max(0, currentBet - playerBet);
    }
}
