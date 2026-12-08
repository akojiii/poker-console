package edu.usc.cis2103.poker;

import java.util.List;

public record HandValue(HandRank rank, List<Integer> tieBreakers) implements Comparable<HandValue> {
    public HandValue {
        tieBreakers = List.copyOf(tieBreakers);
    }

    @Override
    public int compareTo(HandValue other) {
        int rankResult = Integer.compare(rank.ordinal(), other.rank.ordinal());
        if (rankResult != 0) return rankResult;
        for (int i = 0; i < Math.min(tieBreakers.size(), other.tieBreakers.size()); i++) {
            int result = Integer.compare(tieBreakers.get(i), other.tieBreakers.get(i));
            if (result != 0) return result;
        }
        return Integer.compare(tieBreakers.size(), other.tieBreakers.size());
    }

    @Override
    public String toString() { return rank.label(); }
}
