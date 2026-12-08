package edu.usc.cis2103.poker;

import java.util.List;

/** Position and betting history used only to estimate the human player's range. */
public record HumanRangeContext(int dealerDistance, int tableSize,
                                List<HandActionObservation> actions) {
    public HumanRangeContext {
        actions = List.copyOf(actions);
    }
}
