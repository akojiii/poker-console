package edu.usc.cis2103.poker;

public class CautiousBot extends Player {
    public CautiousBot(String id, String name, int chips) { super(id, name, chips); }

    @Override
    public PlayerAction chooseAction(GameView view) {
        int toCall = view.amountToCall();
        if (toCall == 0) return PlayerAction.of(ActionType.CHECK);
        if (toCall >= chips) return view.canAllIn()
                ? PlayerAction.of(ActionType.ALL_IN) : PlayerAction.of(ActionType.FOLD);
        if (toCall <= Math.max(20, chips / 10)) return PlayerAction.of(ActionType.CALL);
        return PlayerAction.of(ActionType.FOLD);
    }
}
