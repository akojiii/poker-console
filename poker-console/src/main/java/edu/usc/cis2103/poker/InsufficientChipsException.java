package edu.usc.cis2103.poker;

public class InsufficientChipsException extends Exception {
    public InsufficientChipsException(String message) {
        super(message);
    }
}
