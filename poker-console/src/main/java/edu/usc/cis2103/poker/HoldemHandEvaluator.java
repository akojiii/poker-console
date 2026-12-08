package edu.usc.cis2103.poker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HoldemHandEvaluator implements HandEvaluator {
    @Override
    public HandValue evaluate(List<Card> cards) {
        if (cards.size() < 5 || cards.size() > 7) {
            throw new IllegalArgumentException("A Hold'em hand must contain 5 to 7 cards.");
        }
        HandValue[] best = new HandValue[1];
        chooseFive(cards, 0, new ArrayList<>(), best);
        return best[0];
    }

    private void chooseFive(List<Card> cards, int start, List<Card> chosen, HandValue[] best) {
        if (chosen.size() == 5) {
            HandValue value = evaluateFive(chosen);
            if (best[0] == null || value.compareTo(best[0]) > 0) best[0] = value;
            return;
        }
        for (int i = start; i <= cards.size() - (5 - chosen.size()); i++) {
            chosen.add(cards.get(i));
            chooseFive(cards, i + 1, chosen, best);
            chosen.remove(chosen.size() - 1);
        }
    }

    private HandValue evaluateFive(List<Card> cards) {
        List<Integer> values = cards.stream().map(card -> card.rank().ordinal() + 2)
                .sorted(Comparator.reverseOrder()).toList();
        Map<Integer, Integer> counts = new HashMap<>();
        cards.forEach(card -> counts.merge(card.rank().ordinal() + 2, 1, Integer::sum));
        List<Map.Entry<Integer, Integer>> groups = counts.entrySet().stream()
                .sorted(Map.Entry.<Integer, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.<Integer, Integer>comparingByKey().reversed()))
                .toList();
        boolean flush = cards.stream().allMatch(card -> card.suit() == cards.get(0).suit());
        int straightHigh = straightHigh(values);

        if (flush && straightHigh > 0) {
            return value(straightHigh == 14 ? HandRank.ROYAL_FLUSH : HandRank.STRAIGHT_FLUSH, straightHigh);
        }
        if (groups.get(0).getValue() == 4) {
            return value(HandRank.FOUR_OF_A_KIND, groups.get(0).getKey(), groups.get(1).getKey());
        }
        if (groups.get(0).getValue() == 3 && groups.get(1).getValue() == 2) {
            return value(HandRank.FULL_HOUSE, groups.get(0).getKey(), groups.get(1).getKey());
        }
        if (flush) return new HandValue(HandRank.FLUSH, values);
        if (straightHigh > 0) return value(HandRank.STRAIGHT, straightHigh);
        if (groups.get(0).getValue() == 3) {
            List<Integer> kickers = groups.subList(1, groups.size()).stream().map(Map.Entry::getKey).toList();
            return value(join(groups.get(0).getKey(), kickers), HandRank.THREE_OF_A_KIND);
        }
        if (groups.get(0).getValue() == 2 && groups.get(1).getValue() == 2) {
            int highPair = Math.max(groups.get(0).getKey(), groups.get(1).getKey());
            int lowPair = Math.min(groups.get(0).getKey(), groups.get(1).getKey());
            return value(HandRank.TWO_PAIR, highPair, lowPair, groups.get(2).getKey());
        }
        if (groups.get(0).getValue() == 2) {
            List<Integer> kickers = groups.subList(1, groups.size()).stream().map(Map.Entry::getKey).toList();
            return value(join(groups.get(0).getKey(), kickers), HandRank.ONE_PAIR);
        }
        return new HandValue(HandRank.HIGH_CARD, values);
    }

    private int straightHigh(List<Integer> values) {
        List<Integer> unique = values.stream().distinct().sorted(Comparator.reverseOrder()).toList();
        List<Integer> sequence = new ArrayList<>(unique);
        if (sequence.contains(14)) sequence.add(1);
        for (int i = 0; i <= sequence.size() - 5; i++) {
            if (sequence.get(i) - sequence.get(i + 4) == 4) return sequence.get(i);
        }
        return 0;
    }

    private List<Integer> join(int first, List<Integer> rest) {
        List<Integer> result = new ArrayList<>();
        result.add(first);
        result.addAll(rest);
        return result;
    }

    private HandValue value(List<Integer> tieBreakers, HandRank rank) {
        return new HandValue(rank, tieBreakers);
    }

    private HandValue value(HandRank rank, int... tieBreakers) {
        return new HandValue(rank, java.util.Arrays.stream(tieBreakers).boxed().toList());
    }
}
