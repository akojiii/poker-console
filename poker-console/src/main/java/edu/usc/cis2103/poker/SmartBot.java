package edu.usc.cis2103.poker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** A practical GTO-inspired bot. It samples a human-only, action-weighted range,
 * then combines estimated equity, pot odds, position, blockers, and mixed bluffs. */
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
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double equity = estimateEquity(view);
        int toCall = view.amountToCall();
        double potOdds = toCall / (double) Math.max(1, view.pot() + toCall);
        double futureMargin = view.communityCards().size() < 5 ? 0.025 : 0;
        double required = Math.min(0.95, potOdds + futureMargin);
        double aggression = settings.aggressionPercent() / 100.0;

        if (toCall == 0) {
            if (view.canRaise() && equity >= 0.70 - aggression * 0.08
                    && random.nextDouble() < 0.35 + aggression * 0.45) {
                return new PlayerAction(ActionType.RAISE, view.minimumRaise());
            }
            if (view.canRaise() && isFavorableBluff(view)
                    && random.nextDouble() < bluffChance(view, 0.75)) {
                return new PlayerAction(ActionType.RAISE, view.minimumRaise());
            }
            if (view.canAllIn() && equity >= 0.97 && random.nextDouble() < 0.04) {
                return PlayerAction.of(ActionType.ALL_IN);
            }
            return PlayerAction.of(ActionType.CHECK);
        }

        if (toCall >= view.playerChips()) {
            return view.canAllIn() && equity >= required
                    ? PlayerAction.of(ActionType.ALL_IN) : PlayerAction.of(ActionType.FOLD);
        }

        boolean draw = hasStrongDraw(view.holeCards(), view.communityCards());
        if (view.canRaise() && draw && isFavorableBluff(view)
                && random.nextDouble() < bluffChance(view, 0.35)) {
            return new PlayerAction(ActionType.RAISE, view.minimumRaise());
        }
        if (view.canRaise() && equity >= Math.max(0.74, required + 0.22)
                && random.nextDouble() < 0.30 + aggression * 0.45) {
            return new PlayerAction(ActionType.RAISE, view.minimumRaise());
        }
        if (equity >= required) return PlayerAction.of(ActionType.CALL);
        if (equity >= required - 0.04 && random.nextDouble() < 0.22) return PlayerAction.of(ActionType.CALL);
        return PlayerAction.of(ActionType.FOLD);
    }

    private double estimateEquity(GameView view) {
        Set<Card> known = new HashSet<>(view.holeCards());
        known.addAll(view.communityCards());
        List<Card> deck = freshDeck(known);
        List<WeightedHand> humanRange = view.humanRangeContext() == null || !settings.playerRangeEnabled()
                ? List.of() : buildHumanRange(view.humanRangeContext());
        int unknownBoard = 5 - view.communityCards().size();
        int opponents = Math.max(1, Math.min(view.opponentsRemaining(), (deck.size() - unknownBoard) / 2));
        int samples = settings.equitySamples();
        double equity = 0;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int trial = 0; trial < samples; trial++) {
            List<Card> remaining = new ArrayList<>(deck);
            List<List<Card>> opponentHands = new ArrayList<>();
            if (!humanRange.isEmpty()) {
                List<Card> human = sampleRangeHand(humanRange, known, random);
                if (human != null) {
                    opponentHands.add(human);
                    remaining.removeAll(human);
                }
            }
            Collections.shuffle(remaining, random);
            while (opponentHands.size() < opponents && remaining.size() >= 2) {
                opponentHands.add(List.of(remaining.remove(remaining.size() - 1), remaining.remove(remaining.size() - 1)));
            }
            List<Card> board = new ArrayList<>(view.communityCards());
            while (board.size() < 5 && !remaining.isEmpty()) board.add(remaining.remove(remaining.size() - 1));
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

    private List<WeightedHand> buildHumanRange(HumanRangeContext context) {
        List<WeightedHand> range = new ArrayList<>();
        double position = positionScore(context.dealerDistance(), context.tableSize());
        double tightness = settings.rangeTightnessPercent() / 100.0;
        for (int a = 0; a < 52; a++) {
            Card first = cardAt(a);
            for (int b = a + 1; b < 52; b++) {
                Card second = cardAt(b);
                double preflop = preflopScore(first, second);
                double exponent = 1.0 + tightness * (1.0 + (1.0 - position) * 2.5);
                double weight = 0.015 + Math.pow(preflop, exponent);
                for (HandActionObservation action : context.actions()) {
                    if (action.board().contains(first) || action.board().contains(second)) {
                        weight = 0;
                        break;
                    }
                    double quality = action.board().isEmpty()
                            ? preflop : postflopScore(first, second, action.board());
                    double likelihood = actionLikelihood(action, quality, first, second);
                    double sensitivity = settings.actionSensitivityPercent() / 100.0;
                    weight *= Math.max(0.02, 1.0 - sensitivity + sensitivity * likelihood);
                }
                if (weight > 1e-12) range.add(new WeightedHand(first, second, weight));
            }
        }
        return range;
    }

    private double actionLikelihood(HandActionObservation action, double quality, Card a, Card b) {
        double pressure = action.contribution() / (double) Math.max(1, action.potBefore() + action.contribution());
        double draw = hasStrongDraw(List.of(a, b), action.board()) ? 0.18 : 0;
        double blocker = blockerValue(a, b, action.board()) * 0.12;
        double likelihood = switch (action.action()) {
            case FOLD -> 0.10 + (1 - quality) * 0.85;
            case CHECK -> 0.18 + (1 - quality) * 0.62 + draw;
            case CALL -> 0.12 + quality * 0.62 + draw + blocker;
            case RAISE -> 0.08 + quality * (0.75 + Math.min(0.12, pressure)) + draw * 0.65 + blocker;
            case ALL_IN -> 0.05 + quality * 0.90 + draw * 0.45 + blocker * 0.5;
        };
        if (action.allIn()) likelihood *= 0.55 + quality * 0.65;
        return Math.min(1.5, Math.max(0.015, likelihood));
    }

    private double preflopScore(Card a, Card b) {
        int high = Math.max(a.rank().ordinal(), b.rank().ordinal());
        int low = Math.min(a.rank().ordinal(), b.rank().ordinal());
        double score = 0.12 + high * 0.055 + low * 0.025;
        if (a.rank() == b.rank()) score += 0.34 + high * 0.012;
        if (a.suit() == b.suit()) score += 0.08;
        int gap = high - low;
        if (gap == 1) score += 0.09;
        else if (gap == 2) score += 0.05;
        if (high >= Rank.JACK.ordinal() && low >= Rank.TEN.ordinal()) score += 0.10;
        return Math.min(0.99, score);
    }

    private double postflopScore(Card a, Card b, List<Card> board) {
        List<Card> cards = new ArrayList<>(board);
        cards.add(a); cards.add(b);
        HandValue value = EVALUATOR.evaluate(cards);
        double made = 0.08 + value.rank().ordinal() * 0.083;
        if (!value.tieBreakers().isEmpty()) made += value.tieBreakers().get(0) / 180.0;
        return Math.min(0.99, made + (hasStrongDraw(List.of(a, b), board) ? 0.11 : 0));
    }

    private boolean isFavorableBluff(GameView view) {
        HumanRangeContext context = view.humanRangeContext();
        if (!settings.bluffingEnabled() || context == null || view.communityCards().isEmpty() || context.actions().isEmpty()) return false;
        HandActionObservation last = context.actions().get(context.actions().size() - 1);
        boolean humanChecked = last.action() == ActionType.CHECK
                && last.board().size() == view.communityCards().size();
        boolean position = view.actorDealerDistance() == 0
                || view.actorDealerDistance() > context.dealerDistance();
        return humanChecked && position
                && (hasStrongDraw(view.holeCards(), view.communityCards())
                    || blockerValue(view.holeCards().get(0), view.holeCards().get(1), view.communityCards()) >= 0.45
                    || boardFavorsPreflopAggressor(view.communityCards()));
    }

    private boolean boardFavorsPreflopAggressor(List<Card> board) {
        if (board.isEmpty()) return false;
        int high = board.stream().mapToInt(card -> card.rank().ordinal()).max().orElse(0);
        long paired = board.stream().map(Card::rank).distinct().count();
        return high >= Rank.ACE.ordinal() || (board.size() >= 3 && paired <= board.size() - 1);
    }

    private double bluffChance(GameView view, double opportunity) {
        double base = settings.bluffFrequencyPercent() / 100.0;
        return Math.min(0.75, base * opportunity * (hasStrongDraw(view.holeCards(), view.communityCards()) ? 1.4 : 1.0));
    }

    private boolean hasStrongDraw(List<Card> hole, List<Card> board) {
        if (board.size() < 3 || board.size() >= 5) return false;
        List<Card> cards = new ArrayList<>(hole); cards.addAll(board);
        for (Suit suit : Suit.values()) {
            if (cards.stream().filter(card -> card.suit() == suit).count() == 4) return true;
        }
        Set<Integer> ranks = new HashSet<>();
        for (Card card : cards) ranks.add(card.rank().ordinal() + 2);
        if (ranks.contains(14)) ranks.add(1);
        for (int low = 1; low <= 10; low++) {
            int present = 0;
            for (int rank = low; rank < low + 5; rank++) if (ranks.contains(rank)) present++;
            if (present == 4) return true;
        }
        return false;
    }

    private double blockerValue(Card a, Card b, List<Card> board) {
        long maxSuit = board.stream().filter(card -> card.suit() == a.suit()).count();
        boolean ace = a.rank() == Rank.ACE || b.rank() == Rank.ACE;
        boolean king = a.rank() == Rank.KING || b.rank() == Rank.KING;
        return (maxSuit >= 3 && (a.suit() == b.suit() || maxSuit >= 4) ? 0.55 : 0)
                + (ace ? 0.25 : 0) + (king ? 0.12 : 0);
    }

    private double positionScore(int distance, int tableSize) {
        if (distance == 0) return 0.98;
        if (distance == 1) return 0.34; // Small blind: acts early and is out of position.
        if (distance == 2) return 0.56; // Big blind gets a price discount but remains out of position.
        if (tableSize <= 4) return 0.42; // The only non-blind seat in a short-handed table is relatively early.
        double nonBlindSeats = Math.max(1.0, tableSize - 4.0);
        double relativePosition = (tableSize - 1.0 - distance) / nonBlindSeats;
        return Math.max(0.28, Math.min(0.94, 0.38 + relativePosition * 0.54));
    }

    private List<Card> sampleRangeHand(List<WeightedHand> range, Set<Card> known, ThreadLocalRandom random) {
        double total = 0;
        for (WeightedHand hand : range) if (!known.contains(hand.a) && !known.contains(hand.b)) total += hand.weight;
        if (total <= 0) return null;
        double pick = random.nextDouble(total);
        for (WeightedHand hand : range) {
            if (known.contains(hand.a) || known.contains(hand.b)) continue;
            pick -= hand.weight;
            if (pick <= 0) return List.of(hand.a, hand.b);
        }
        return null;
    }

    private List<Card> freshDeck(Set<Card> known) {
        List<Card> deck = new ArrayList<>();
        for (int index = 0; index < 52; index++) {
            Card card = cardAt(index);
            if (!known.contains(card)) deck.add(card);
        }
        return deck;
    }

    private Card cardAt(int index) {
        return new Card(Rank.values()[index % Rank.values().length], Suit.values()[index / Rank.values().length]);
    }

    private HandValue evaluate(List<Card> hole, List<Card> board) {
        List<Card> cards = new ArrayList<>(hole); cards.addAll(board);
        return EVALUATOR.evaluate(cards);
    }

    private record WeightedHand(Card a, Card b, double weight) { }
}
