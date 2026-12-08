package edu.usc.cis2103.poker;

public record Card(Rank rank, Suit suit) {
    @Override
    public String toString() {
        return rank.label() + " of " + suit.label();
    }
}
