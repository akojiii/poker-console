package edu.usc.cis2103.poker;

public enum Suit {
    CLUBS("Clubs"), DIAMONDS("Diamonds"), HEARTS("Hearts"), SPADES("Spades");

    private final String label;

    Suit(String label) { this.label = label; }
    public String label() { return label; }
}
