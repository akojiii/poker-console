package edu.usc.cis2103.poker;

public interface Bettable {
    void placeBet(int amount) throws InvalidBetException, InsufficientChipsException;
    int getChips();
}
