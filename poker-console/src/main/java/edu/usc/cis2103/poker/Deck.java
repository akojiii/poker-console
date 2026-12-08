package edu.usc.cis2103.poker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Deck {
    private final List<Card> cards = new ArrayList<>();

    public Deck() { reset(); }

    public void reset() {
        cards.clear();
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) cards.add(new Card(rank, suit));
        }
    }

    public void shuffle() { Collections.shuffle(cards); }

    public Card draw() {
        if (cards.isEmpty()) throw new IllegalStateException("The deck is empty.");
        return cards.remove(cards.size() - 1);
    }
}
