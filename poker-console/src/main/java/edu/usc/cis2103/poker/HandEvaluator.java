package edu.usc.cis2103.poker;

import java.util.List;

public interface HandEvaluator {
    HandValue evaluate(List<Card> cards);
}
