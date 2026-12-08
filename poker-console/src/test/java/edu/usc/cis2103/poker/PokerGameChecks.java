package edu.usc.cis2103.poker;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;

/** Dependency-free checks for the poker rules and hand ranking. */
public final class PokerGameChecks {
    private PokerGameChecks() { }

    public static void main(String[] args) {
        checkDeck();
        checkEveryHandCategory();
        checkSidePotsAndUncalledRefunds();
        checkTiedPotAndOddChip();
        checkShortAllInRaiseRights();
        checkHeadsUpAllInShowsBoardAndOdds();
        checkHeadsUpRoles();
        checkEightSeatTableSkipsBustedPlayers();
        checkRandomizedHandsConserveChips();
        System.out.println("All poker checks passed.");
    }

    private static void checkDeck() {
        Deck deck = new Deck();
        deck.shuffle();
        Set<Card> cards = new HashSet<>();
        for (int i = 0; i < 52; i++) cards.add(deck.draw());
        require(cards.size() == 52, "Deck should contain 52 unique cards.");
        expectThrows(IllegalStateException.class, deck::draw, "Empty deck should report an error.");
    }

    private static void checkEveryHandCategory() {
        HandEvaluator evaluator = new HoldemHandEvaluator();
        require(rank(evaluator, c(Rank.TWO,Suit.CLUBS), c(Rank.FOUR,Suit.DIAMONDS), c(Rank.SIX,Suit.HEARTS), c(Rank.EIGHT,Suit.SPADES), c(Rank.TEN,Suit.CLUBS), c(Rank.JACK,Suit.DIAMONDS), c(Rank.QUEEN,Suit.CLUBS)) == HandRank.HIGH_CARD, "High card failed.");
        require(rank(evaluator, c(Rank.TWO,Suit.CLUBS), c(Rank.TWO,Suit.DIAMONDS), c(Rank.FIVE,Suit.HEARTS), c(Rank.EIGHT,Suit.SPADES), c(Rank.TEN,Suit.CLUBS), c(Rank.JACK,Suit.DIAMONDS), c(Rank.QUEEN,Suit.CLUBS)) == HandRank.ONE_PAIR, "Pair failed.");
        require(rank(evaluator, c(Rank.TWO,Suit.CLUBS), c(Rank.TWO,Suit.DIAMONDS), c(Rank.FIVE,Suit.HEARTS), c(Rank.FIVE,Suit.SPADES), c(Rank.TEN,Suit.CLUBS), c(Rank.JACK,Suit.DIAMONDS), c(Rank.QUEEN,Suit.CLUBS)) == HandRank.TWO_PAIR, "Two pair failed.");
        require(rank(evaluator, c(Rank.TWO,Suit.CLUBS), c(Rank.TWO,Suit.DIAMONDS), c(Rank.TWO,Suit.HEARTS), c(Rank.FIVE,Suit.SPADES), c(Rank.TEN,Suit.CLUBS), c(Rank.JACK,Suit.DIAMONDS), c(Rank.QUEEN,Suit.CLUBS)) == HandRank.THREE_OF_A_KIND, "Three of a kind failed.");
        require(rank(evaluator, c(Rank.TWO,Suit.CLUBS), c(Rank.THREE,Suit.DIAMONDS), c(Rank.FOUR,Suit.HEARTS), c(Rank.FIVE,Suit.SPADES), c(Rank.SIX,Suit.CLUBS), c(Rank.JACK,Suit.DIAMONDS), c(Rank.QUEEN,Suit.CLUBS)) == HandRank.STRAIGHT, "Straight failed.");
        require(rank(evaluator, c(Rank.TWO,Suit.HEARTS), c(Rank.FIVE,Suit.HEARTS), c(Rank.EIGHT,Suit.HEARTS), c(Rank.JACK,Suit.HEARTS), c(Rank.KING,Suit.HEARTS), c(Rank.TWO,Suit.CLUBS), c(Rank.NINE,Suit.DIAMONDS)) == HandRank.FLUSH, "Flush failed.");
        require(rank(evaluator, c(Rank.TWO,Suit.CLUBS), c(Rank.TWO,Suit.DIAMONDS), c(Rank.TWO,Suit.HEARTS), c(Rank.FIVE,Suit.CLUBS), c(Rank.FIVE,Suit.DIAMONDS), c(Rank.EIGHT,Suit.SPADES), c(Rank.NINE,Suit.HEARTS)) == HandRank.FULL_HOUSE, "Full house failed.");
        require(rank(evaluator, c(Rank.TWO,Suit.CLUBS), c(Rank.TWO,Suit.DIAMONDS), c(Rank.TWO,Suit.HEARTS), c(Rank.TWO,Suit.SPADES), c(Rank.FIVE,Suit.DIAMONDS), c(Rank.EIGHT,Suit.CLUBS), c(Rank.NINE,Suit.HEARTS)) == HandRank.FOUR_OF_A_KIND, "Four of a kind failed.");
        require(rank(evaluator, c(Rank.TWO,Suit.HEARTS), c(Rank.THREE,Suit.HEARTS), c(Rank.FOUR,Suit.HEARTS), c(Rank.FIVE,Suit.HEARTS), c(Rank.SIX,Suit.HEARTS), c(Rank.EIGHT,Suit.CLUBS), c(Rank.NINE,Suit.DIAMONDS)) == HandRank.STRAIGHT_FLUSH, "Straight flush failed.");
        require(rank(evaluator, c(Rank.ACE,Suit.HEARTS), c(Rank.KING,Suit.HEARTS), c(Rank.QUEEN,Suit.HEARTS), c(Rank.JACK,Suit.HEARTS), c(Rank.TEN,Suit.HEARTS), c(Rank.EIGHT,Suit.CLUBS), c(Rank.NINE,Suit.DIAMONDS)) == HandRank.ROYAL_FLUSH, "Royal flush failed.");

        HandValue wheel = evaluator.evaluate(List.of(c(Rank.ACE,Suit.CLUBS), c(Rank.TWO,Suit.DIAMONDS), c(Rank.THREE,Suit.HEARTS), c(Rank.FOUR,Suit.SPADES), c(Rank.FIVE,Suit.CLUBS), c(Rank.KING,Suit.DIAMONDS), c(Rank.QUEEN,Suit.CLUBS)));
        HandValue sixHigh = evaluator.evaluate(List.of(c(Rank.TWO,Suit.CLUBS), c(Rank.THREE,Suit.DIAMONDS), c(Rank.FOUR,Suit.HEARTS), c(Rank.FIVE,Suit.SPADES), c(Rank.SIX,Suit.CLUBS), c(Rank.KING,Suit.DIAMONDS), c(Rank.QUEEN,Suit.CLUBS)));
        require(sixHigh.compareTo(wheel) > 0, "A six-high straight should beat a wheel.");
        HandValue pairAces = evaluator.evaluate(List.of(c(Rank.ACE,Suit.CLUBS), c(Rank.ACE,Suit.DIAMONDS), c(Rank.THREE,Suit.HEARTS), c(Rank.FIVE,Suit.SPADES), c(Rank.SEVEN,Suit.CLUBS), c(Rank.NINE,Suit.DIAMONDS), c(Rank.JACK,Suit.CLUBS)));
        HandValue pairKings = evaluator.evaluate(List.of(c(Rank.KING,Suit.CLUBS), c(Rank.KING,Suit.DIAMONDS), c(Rank.THREE,Suit.HEARTS), c(Rank.FIVE,Suit.SPADES), c(Rank.SEVEN,Suit.CLUBS), c(Rank.NINE,Suit.DIAMONDS), c(Rank.JACK,Suit.CLUBS)));
        require(pairAces.compareTo(pairKings) > 0, "Pair rank tie breaker failed.");
    }

    private static void checkSidePotsAndUncalledRefunds() {
        PlayerRegistry<Player> registry = new PlayerRegistry<>();
        ScriptedPlayer shortStack = new ScriptedPlayer("S", "Short", 30,
                view -> PlayerAction.of(ActionType.ALL_IN));
        ScriptedPlayer middle = new ScriptedPlayer("M", "Middle", 100, view -> {
            if (view.communityCards().isEmpty()) return view.amountToCall() > 0
                    ? PlayerAction.of(ActionType.CALL) : PlayerAction.of(ActionType.CHECK);
            if (view.communityCards().size() == 3 && view.canRaise()) return new PlayerAction(ActionType.RAISE, 40);
            return view.amountToCall() > 0 ? PlayerAction.of(ActionType.ALL_IN) : PlayerAction.of(ActionType.CHECK);
        });
        ScriptedPlayer deep = new ScriptedPlayer("D", "Deep", 200, view -> {
            if (view.communityCards().isEmpty()) return view.amountToCall() > 0
                    ? PlayerAction.of(ActionType.CALL) : PlayerAction.of(ActionType.CHECK);
            if (view.communityCards().size() == 3 && view.amountToCall() > 0) return PlayerAction.of(ActionType.ALL_IN);
            return view.amountToCall() > 0 ? PlayerAction.of(ActionType.ALL_IN) : PlayerAction.of(ActionType.CHECK);
        });
        registry.add(shortStack);
        registry.add(middle);
        registry.add(deep);
        PokerGame game = gameWith(registry);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try {
            System.setOut(new PrintStream(output));
            game.startHand(0);
            game.playHand();
        } finally {
            System.setOut(original);
        }
        require(registry.getAll().stream().mapToInt(Player::getChips).sum() == 330,
                "Side-pot settlement must conserve all chips.");
        require(game.getCommunityCards().size() == 5, "All-in players should see the board run out to five cards.");
        require(game.getPot() == 0, "The pot should be cleared after payout.");
        require(output.toString().contains("Returned 100 unmatched chips"), "Uncalled excess should be returned.");
    }

    private static void checkShortAllInRaiseRights() {
        PlayerRegistry<Player> registry = new PlayerRegistry<>();
        ScriptedPlayer first = new ScriptedPlayer("A", "First", 500, view -> {
            if (view.communityCards().isEmpty() && view.amountToCall() > 0 && view.playerBet() == 0) return PlayerAction.of(ActionType.CALL);
            if (view.communityCards().isEmpty() && view.playerBet() == 20 && view.currentBet() == 30) {
                require(!view.canRaise(), "A short all-in should not reopen a prior player's raise rights.");
                return PlayerAction.of(ActionType.CALL);
            }
            return view.amountToCall() > 0 ? PlayerAction.of(ActionType.CALL) : PlayerAction.of(ActionType.CHECK);
        });
        ScriptedPlayer smallBlind = new ScriptedPlayer("B", "Small", 500, view -> {
            if (view.communityCards().isEmpty() && view.playerBet() == 10 && view.currentBet() == 20) return PlayerAction.of(ActionType.CALL);
            if (view.communityCards().isEmpty() && view.playerBet() == 20 && view.currentBet() == 30) {
                require(!view.canRaise(), "A short all-in should not reopen a prior player's raise rights.");
                return PlayerAction.of(ActionType.CALL);
            }
            return view.amountToCall() > 0 ? PlayerAction.of(ActionType.CALL) : PlayerAction.of(ActionType.CHECK);
        });
        ScriptedPlayer shortBigBlind = new ScriptedPlayer("C", "Short BB", 30,
                view -> view.currentBet() == 20 ? PlayerAction.of(ActionType.ALL_IN)
                        : view.amountToCall() > 0 ? PlayerAction.of(ActionType.CALL) : PlayerAction.of(ActionType.CHECK));
        registry.add(first);
        registry.add(smallBlind);
        registry.add(shortBigBlind);
        PokerGame game = gameWith(registry);
        PrintStream original = System.out;
        try {
            System.setOut(new PrintStream(new ByteArrayOutputStream()));
            game.startHand(0);
            game.playHand();
        } finally {
            System.setOut(original);
        }
        require(game.getCommunityCards().size() == 5, "The hand should finish after a short blind all-in.");
        require(registry.getAll().stream().mapToInt(Player::getChips).sum() == 1030,
                "Short blind all-in settlement must conserve chips.");
    }

    private static void checkHeadsUpAllInShowsBoardAndOdds() {
        PlayerRegistry<Player> registry = new PlayerRegistry<>();
        ScriptedPlayer shover = new ScriptedPlayer("A", "All-in Player", 100,
                view -> PlayerAction.of(ActionType.ALL_IN));
        ScriptedPlayer caller = new ScriptedPlayer("B", "Caller", 1000,
                view -> view.amountToCall() > 0 ? PlayerAction.of(ActionType.CALL) : PlayerAction.of(ActionType.CHECK));
        registry.add(shover);
        registry.add(caller);
        PokerGame game = gameWith(registry);
        List<String> reveals = new ArrayList<>();
        game.setBoardRevealHandler(reveals::add);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try {
            System.setOut(new PrintStream(output));
            game.startHand(0);
            game.playHand();
        } finally {
            System.setOut(original);
        }
        String log = output.toString();
        require(game.getCommunityCards().size() == 5, "A heads-up pre-flop all-in must run out all five community cards.");
        require(log.contains("--- FLOP ---") && log.contains("--- TURN ---") && log.contains("--- RIVER ---"),
                "The all-in showdown should reveal the flop, turn, and river.");
        require(log.split("Community cards:", -1).length - 1 >= 3,
                "Each runout street should publish the updated community cards.");
        require(log.contains("Showdown odds: All-in Player") && log.contains("Showdown odds: Caller"),
                "Showdown odds should be estimated for both all-in contenders.");
        require(log.contains("All-in Player has ") && log.contains("Caller has "),
                "Both contenders' hole cards should be revealed at showdown.");
        require(reveals.equals(List.of("FLOP", "TURN", "RIVER")),
                "An all-in runout should request each street reveal in order.");
    }

    private static void checkTiedPotAndOddChip() {
        PlayerRegistry<Player> registry = new PlayerRegistry<>();
        ScriptedPlayer dealer = new ScriptedPlayer("A", "Dealer", 500, view -> {
            if (view.communityCards().isEmpty()) return new PlayerAction(ActionType.RAISE, 21);
            if (view.communityCards().size() == 3 && view.amountToCall() > 0) return PlayerAction.of(ActionType.FOLD);
            return view.amountToCall() > 0 ? PlayerAction.of(ActionType.CALL) : PlayerAction.of(ActionType.CHECK);
        });
        ScriptedPlayer smallBlind = new ScriptedPlayer("B", "Small blind", 500, view -> {
            if (view.communityCards().isEmpty() && view.amountToCall() > 0) return PlayerAction.of(ActionType.CALL);
            if (view.communityCards().size() == 3 && view.amountToCall() == 0) return new PlayerAction(ActionType.RAISE, 21);
            return view.amountToCall() > 0 ? PlayerAction.of(ActionType.CALL) : PlayerAction.of(ActionType.CHECK);
        });
        ScriptedPlayer bigBlind = new ScriptedPlayer("C", "Big blind", 500, view ->
                view.amountToCall() > 0 ? PlayerAction.of(ActionType.CALL) : PlayerAction.of(ActionType.CHECK));
        registry.add(dealer);
        registry.add(smallBlind);
        registry.add(bigBlind);
        HandEvaluator tiedEvaluator = cards -> new HandValue(HandRank.HIGH_CARD, List.of(14, 12, 10, 8, 6));
        PokerGame game = gameWith(registry);
        game.useEvaluatorForChecks(tiedEvaluator);
        PrintStream original = System.out;
        try {
            System.setOut(new PrintStream(new ByteArrayOutputStream()));
            game.startHand(0);
            game.playHand();
        } finally {
            System.setOut(original);
        }
        require(smallBlind.getChips() == 521 && bigBlind.getChips() == 520,
                "A tied 123-chip pot should split evenly, with its odd chip going left of the dealer.");
        require(game.getPot() == 0, "A tied pot should be cleared after payout.");
        require(registry.getAll().stream().mapToInt(Player::getChips).sum() == 1500,
                "Tied pot payout should conserve the table's chips.");
    }

    private static void checkHeadsUpRoles() {
        PlayerRegistry<Player> registry = new PlayerRegistry<>();
        ScriptedPlayer dealer = new ScriptedPlayer("H", "Heads-up player", 500,
                view -> PlayerAction.of(ActionType.FOLD));
        ScriptedPlayer opponent = new ScriptedPlayer("B", "Opponent", 500,
                view -> PlayerAction.of(ActionType.CHECK));
        registry.add(dealer);
        registry.add(opponent);
        PokerGame game = gameWith(registry);
        PrintStream original = System.out;
        try {
            System.setOut(new PrintStream(new ByteArrayOutputStream()));
            game.startHand(0);
        } finally {
            System.setOut(original);
        }
        require(game.getRoles().get(SeatRole.DEALER) == dealer, "Heads-up dealer position failed.");
        require(game.getRoles().get(SeatRole.SMALL_BLIND) == dealer, "Heads-up dealer must also be the small blind.");
        require(game.getRoles().get(SeatRole.BIG_BLIND) == opponent, "Heads-up big blind position failed.");
    }

    private static void checkEightSeatTableSkipsBustedPlayers() {
        PlayerRegistry<Player> registry = new PlayerRegistry<>();
        ScriptedPlayer busted = new ScriptedPlayer("P0", "Busted", 0, view -> PlayerAction.of(ActionType.FOLD));
        registry.add(busted);
        for (int i = 1; i < 8; i++) {
            registry.add(new ScriptedPlayer("P" + i, "Seat " + i, 100,
                    view -> view.amountToCall() > 0 ? PlayerAction.of(ActionType.CALL) : PlayerAction.of(ActionType.CHECK)));
        }
        expectThrows(IllegalStateException.class,
                () -> registry.add(new ScriptedPlayer("P8", "Ninth seat", 100, view -> PlayerAction.of(ActionType.CHECK))),
                "The table must reject a ninth seat.");
        PokerGame game = gameWith(registry);
        PrintStream original = System.out;
        try {
            System.setOut(new PrintStream(new ByteArrayOutputStream()));
            game.startHand(0);
        } finally {
            System.setOut(original);
        }
        require(game.getRoles().get(SeatRole.DEALER).getName().equals("Seat 1"),
                "The dealer should skip a busted seat.");
        require(busted.getHoleCards().isEmpty(), "A busted player should not be dealt into the hand.");
        require(game.getPlayers().stream().filter(player -> !player.getHoleCards().isEmpty()).count() == 7,
                "All seven funded seats should receive hole cards.");
    }

    private static void checkRandomizedHandsConserveChips() {
        PrintStream original = System.out;
        try {
            System.setOut(new PrintStream(new ByteArrayOutputStream()));
            for (int round = 0; round < 150; round++) {
                Random random = new Random(7319L + round);
                int seats = 2 + random.nextInt(5);
                PlayerRegistry<Player> registry = new PlayerRegistry<>();
                int startingTotal = 0;
                for (int seat = 0; seat < seats; seat++) {
                    int chips = 1 + random.nextInt(250);
                    startingTotal += chips;
                    registry.add(new ScriptedPlayer("R" + seat, "Random " + seat, chips, view -> {
                        if (view.amountToCall() == 0) {
                            if (view.canRaise() && random.nextInt(8) == 0) {
                                return new PlayerAction(ActionType.RAISE, view.minimumRaise());
                            }
                            if (view.canAllIn() && random.nextInt(40) == 0) return PlayerAction.of(ActionType.ALL_IN);
                            return PlayerAction.of(ActionType.CHECK);
                        }
                        if (view.playerChips() <= view.amountToCall()) {
                            return view.canAllIn() ? PlayerAction.of(ActionType.ALL_IN) : PlayerAction.of(ActionType.FOLD);
                        }
                        int choice = random.nextInt(5);
                        if (choice == 0) return PlayerAction.of(ActionType.FOLD);
                        if (choice == 1 && view.canRaise()) return new PlayerAction(ActionType.RAISE, view.minimumRaise());
                        if (choice == 2 && view.canAllIn()) return PlayerAction.of(ActionType.ALL_IN);
                        return PlayerAction.of(ActionType.CALL);
                    }));
                }
                PokerGame game = gameWith(registry);
                game.startHand(round % seats);
                game.playHand();
                int endingTotal = registry.getAll().stream().mapToInt(Player::getChips).sum();
                require(endingTotal == startingTotal, "Randomized hand " + round + " did not conserve chips.");
                require(game.getPot() == 0, "Randomized hand " + round + " left chips in the pot.");
                require(registry.getAll().stream().allMatch(player -> player.getChips() >= 0),
                        "Randomized hand " + round + " produced a negative chip stack.");
            }
        } finally {
            System.setOut(original);
        }
    }

    private static HandRank rank(HandEvaluator evaluator, Card... cards) {
        return evaluator.evaluate(List.of(cards)).rank();
    }

    private static PokerGame gameWith(PlayerRegistry<Player> registry) {
        PokerGame game = PokerGame.getInstance();
        game.resetForChecks();
        registry.getAll().forEach(game::addPlayer);
        return game;
    }

    private static Card c(Rank rank, Suit suit) { return new Card(rank, suit); }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void expectThrows(Class<? extends Throwable> expected, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expected.isInstance(actual)) return;
            throw new AssertionError(message + " Got " + actual, actual);
        }
        throw new AssertionError(message);
    }

    private static final class ScriptedPlayer extends Player {
        private final Function<GameView, PlayerAction> policy;
        private ScriptedPlayer(String id, String name, int chips, Function<GameView, PlayerAction> policy) {
            super(id, name, chips);
            this.policy = policy;
        }
        @Override
        public PlayerAction chooseAction(GameView view) { return policy.apply(view); }
    }
}
