package edu.usc.cis2103.poker;

public record PlayerAction(ActionType type, int amount) {
    public PlayerAction {
        if (type == null) throw new IllegalArgumentException("An action type is required.");
        if (amount < 0) throw new IllegalArgumentException("An action amount cannot be negative.");
    }

    public static PlayerAction of(ActionType type) { return new PlayerAction(type, 0); }
}
