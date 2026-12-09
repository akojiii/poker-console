package edu.usc.cis2103.poker;

public interface TurnAnnouncer {
    String getName();

    default void announceTurn() {
        System.out.println(getName() + " is taking a turn.");
    }
}
