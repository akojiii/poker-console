package edu.usc.cis2103.poker;

import java.util.Scanner;

public class HumanPlayer extends Player implements TurnAnnouncer {
    private final Scanner input;

    public HumanPlayer(String id, String name, int chips, Scanner input) {
        super(id, name, chips);
        this.input = input;
    }

    @Override
    public PlayerAction chooseAction(GameView view) {
        while (true) {
            int amountToCall = view.amountToCall();
            System.out.println("Your cards: " + view.holeCards());
            System.out.println("Pot: " + view.pot() + " | Your chips: " + view.playerChips()
                    + " | To call: " + amountToCall);
            String options = amountToCall == 0 ? "fold, check" : "fold, call";
            if (view.canRaise()) options += ", raise";
            if (view.canAllIn()) options += ", all-in";
            System.out.print("Choose " + options + ": ");
            if (!input.hasNextLine()) return PlayerAction.of(ActionType.FOLD);
            String choice = input.nextLine().trim().toLowerCase();
            switch (choice) {
                case "fold" -> { return PlayerAction.of(ActionType.FOLD); }
                case "check" -> {
                    if (amountToCall == 0) return PlayerAction.of(ActionType.CHECK);
                    System.out.println("You cannot check while there is a bet to call.");
                }
                case "call" -> {
                    if (amountToCall > 0) return PlayerAction.of(ActionType.CALL);
                    System.out.println("There is no bet to call. Choose check instead.");
                }
                case "raise" -> {
                    if (!view.canRaise()) {
                        System.out.println("A raise is not available right now.");
                        break;
                    }
                    System.out.print("Raise by how many chips? Minimum raise: " + view.minimumRaise() + ": ");
                    if (!input.hasNextLine()) return PlayerAction.of(ActionType.FOLD);
                    try {
                        int amount = Integer.parseInt(input.nextLine().trim());
                        if (amount < view.minimumRaise()) {
                            System.out.println("The raise must be at least " + view.minimumRaise() + " chips.");
                            break;
                        }
                        return new PlayerAction(ActionType.RAISE, amount);
                    } catch (NumberFormatException ex) {
                        System.out.println("Enter a whole number for the raise.");
                    }
                }
                case "all-in", "allin" -> {
                    if (view.canAllIn()) return PlayerAction.of(ActionType.ALL_IN);
                    System.out.println("An all-in bet is not available right now.");
                }
                default -> System.out.println("Enter fold, check, call, or raise.");
            }
        }
    }
}
