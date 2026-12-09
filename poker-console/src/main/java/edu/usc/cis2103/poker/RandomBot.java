package edu.usc.cis2103.poker;

import java.util.concurrent.ThreadLocalRandom;

public class RandomBot extends Player implements TurnAnnouncer {
    public RandomBot(String id, String name, int chips) { super(id, name, chips); }

    @Override
    public PlayerAction chooseAction(GameView view) {
        int toCall = view.amountToCall();
        if (toCall == 0) {
            if (view.canRaise() && ThreadLocalRandom.current().nextInt(5) == 0) {
                return new PlayerAction(ActionType.RAISE, view.minimumRaise());
            }
            if (view.canAllIn() && ThreadLocalRandom.current().nextInt(30) == 0) {
                return PlayerAction.of(ActionType.ALL_IN);
            }
            return PlayerAction.of(ActionType.CHECK);
        }
        if (toCall >= chips) {
            return view.canAllIn() ? PlayerAction.of(ActionType.ALL_IN) : PlayerAction.of(ActionType.FOLD);
        }
        if (ThreadLocalRandom.current().nextInt(5) == 0) {
            return PlayerAction.of(ActionType.FOLD);
        }
        if (view.canRaise() && ThreadLocalRandom.current().nextInt(8) == 0) {
            return new PlayerAction(ActionType.RAISE, view.minimumRaise());
        }
        return PlayerAction.of(ActionType.CALL);
    }
}
