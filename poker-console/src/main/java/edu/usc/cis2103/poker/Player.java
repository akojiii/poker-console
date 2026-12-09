package edu.usc.cis2103.poker;

import java.util.ArrayList;
import java.util.List;

public abstract class Player implements Bettable {
    protected final String id;
    protected final String name;
    protected int chips;
    protected final List<Card> holeCards = new ArrayList<>();

    protected Player(String id, String name, int startingChips) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Player ID is required.");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Player name is required.");
        if (startingChips < 0) throw new IllegalArgumentException("Starting chips cannot be negative.");
        this.id = id;
        this.name = name;
        this.chips = startingChips;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    @Override
    public int getChips() { return chips; }
    public List<Card> getHoleCards() { return List.copyOf(holeCards); }
    public void receiveChips(int amount) {
        if (amount <= 0) throw new IllegalArgumentException("Amount must be positive.");
        chips += amount;
    }
    public void clearHand() { holeCards.clear(); }
    public void receiveCard(Card card) { holeCards.add(card); }

    @Override
    public void placeBet(int amount) throws InvalidBetException, InsufficientChipsException {
        if (amount <= 0) throw new InvalidBetException("A bet must be greater than zero.");
        if (amount > chips) throw new InsufficientChipsException(name + " does not have enough chips.");
        chips -= amount;
    }

    public abstract PlayerAction chooseAction(GameView view);
}
