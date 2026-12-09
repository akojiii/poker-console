package edu.usc.cis2103.poker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Estimates hand equity from random opponent cards and compares it with pot odds. */
public class SmartBot extends Player {
    private static final HandEvaluator EVALUATOR = new HoldemHandEvaluator();
    private final BotStrategySettings settings;

    public SmartBot(String id, String name, int chips) {
        this(id, name, chips, BotStrategySettings.standard());
    }

    public SmartBot(String id, String name, int chips, BotStrategySettings settings) {
        super(id, name, chips);
        this.settings = settings;
    }

    @Override
    public PlayerAction chooseAction(GameView view) {
        if (view.holeCards().size() != 2) {
            return view.amountToCall() == 0 ? PlayerAction.of(ActionType.CHECK) : PlayerAction.of(ActionType.FOLD);
        }

        double equity = estimateEquity(view);
        int toCall = view.amountToCall();
        double potOdds = toCall / (double) Math.max(1, view.pot() + toCall);
        double riskAdjustment = (50 - settings.riskTolerancePercent()) / 1000.0;
        double requiredEquity = Math.max(0, Math.min(0.95, potOdds + riskAdjustment));
        double aggression = settings.aggressionPercent() / 100.0;
        ThreadLocalRandom random = ThreadLocalRandom.current();

        if (toCall == 0) {
            if (view.canRaise() && equity >= 0.70 - aggression * 0.08
                    && random.nextDouble() < 0.30 + aggression * 0.40) {
                return new PlayerAction(ActionType.RAISE, view.minimumRaise());
            }
            if (view.canAllIn() && equity >= 0.97 && random.nextDouble() < 0.04) {
                return PlayerAction.of(ActionType.ALL_IN);
            }
            return PlayerAction.of(ActionType.CHECK);
        }

        if (toCall >= view.playerChips()) {
            return view.canAllIn() && equity >= requiredEquity
                    ? PlayerAction.of(ActionType.ALL_IN) : PlayerAction.of(ActionType.FOLD);
        }
        if (view.canRaise() && equity >= Math.max(0.74, requiredEquity + 0.22)
                && random.nextDouble() < 0.25 + aggression * 0.40) {
            return new PlayerAction(ActionType.RAISE, view.minimumRaise());
        }
        if (equity >= requiredEquity) return PlayerAction.of(ActionType.CALL);
        if (equity >= requiredEquity - 0.04 && random.nextDouble() < 0.18) {
            return PlayerAction.of(ActionType.CALL);
        }
        return PlayerAction.of(ActionType.FOLD);
    }

    private double estimateEquity(GameView view) {
        Set<Card> known = new HashSet<>(view.holeCards());
        known.addAll(view.communityCards());
        List<Card> deck = freshDeck(known);
        int unknownBoard = 5 - view.communityCards().size();
        int opponents = Math.max(1, Math.min(view.opponentsRemaining(), (deck.size() - unknownBoard) / 2));
        int samples = settings.equitySamples();
        double equity = 0;
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (int trial = 0; trial < samples; trial++) {
            List<Card> remaining = new ArrayList<>(deck);
            Collections.shuffle(remaining, random);
            List<List<Card>> opponentHands = new ArrayList<>();
            for (int i = 0; i < opponents && remaining.size() >= 2; i++) {
                opponentHands.add(List.of(remaining.remove(remaining.size() - 1),
                        remaining.remove(remaining.size() - 1)));
            }
            List<Card> board = new ArrayList<>(view.communityCards());
            while (board.size() < 5 && !remaining.isEmpty()) {
                board.add(remaining.remove(remaining.size() - 1));
            }
            if (board.size() < 5) continue;

            HandValue hero = evaluate(view.holeCards(), board);
            HandValue best = hero;
            int winners = 1;
            for (List<Card> opponent : opponentHands) {
                HandValue value = evaluate(opponent, board);
                int result = value.compareTo(best);
                if (result > 0) { best = value; winners = 1; }
                else if (result == 0) winners++;
            }
            if (hero.compareTo(best) == 0) equity += 1.0 / winners;
        }
        return equity / Math.max(1, samples);
    }

    private List<Card> freshDeck(Set<Card> known) {
        List<Card> deck = new ArrayList<>();
        for (int index = 0; index < 52; index++) {
            Card card = new Card(Rank.values()[index % Rank.values().length],
                    Suit.values()[index / Rank.values().length]);
            if (!known.contains(card)) deck.add(card);
        }
        return deck;
    }

    private HandValue evaluate(List<Card> hole, List<Card> board) {
        List<Card> cards = new ArrayList<>(hole);
        cards.addAll(board);
        return EVALUATOR.evaluate(cards);
    }
}
