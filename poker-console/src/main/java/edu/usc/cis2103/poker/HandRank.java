package edu.usc.cis2103.poker;

public enum HandRank {
    HIGH_CARD("High card"),
    ONE_PAIR("One pair"),
    TWO_PAIR("Two pair"),
    THREE_OF_A_KIND("Three of a kind"),
    STRAIGHT("Straight"),
    FLUSH("Flush"),
    FULL_HOUSE("Full house"),
    FOUR_OF_A_KIND("Four of a kind"),
    STRAIGHT_FLUSH("Straight flush"),
    ROYAL_FLUSH("Royal flush");

    private final String label;

    HandRank(String label) { this.label = label; }
    public String label() { return label; }
}
