package edu.usc.cis2103.poker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

public final class PokerGame {
    private static final int DEFAULT_SMALL_BLIND = 10;
    private static final int DEFAULT_BIG_BLIND = 20;
    private static final PokerGame INSTANCE = new PokerGame();

    private final PlayerRegistry<Player> playerRegistry = new PlayerRegistry<>();
    private Deck deck = new Deck();
    private HandEvaluator handEvaluator = new HoldemHandEvaluator();
    private final List<Card> communityCards = new ArrayList<>();
    private final Map<SeatRole, Player> roles = new EnumMap<>(SeatRole.class);
    private final Map<Player, Integer> roundBets = new LinkedHashMap<>();
    private final Map<Player, Integer> totalBets = new LinkedHashMap<>();
    private final Set<Player> foldedPlayers = new LinkedHashSet<>();
    private final Set<Player> allInPlayers = new LinkedHashSet<>();
    private final Set<Player> showdownHandsRevealed = new LinkedHashSet<>();
    private final Set<Player> raiseRights = new LinkedHashSet<>();
    private final List<HandActionObservation> humanActions = new ArrayList<>();
    private volatile Consumer<String> boardRevealHandler;
    private List<Player> handPlayers = new ArrayList<>();
    private int baseSmallBlind = DEFAULT_SMALL_BLIND;
    private int baseBigBlind = DEFAULT_BIG_BLIND;
    private int currentSmallBlind = DEFAULT_SMALL_BLIND;
    private int currentBigBlind = DEFAULT_BIG_BLIND;
    private boolean dynamicBlindsEnabled;
    private int handsPerBlindLevel = 5;
    private int blindIncreasePercent = 50;
    private int handsPlayed;
    private int pot;
    private int currentBet;
    private int minimumRaise = DEFAULT_BIG_BLIND;
    private int dealerIndex;

    private PokerGame() { }

    void resetForChecks() {
        playerRegistry.clearForChecks();
        deck = new Deck();
        handEvaluator = new HoldemHandEvaluator();
        communityCards.clear();
        roles.clear(); roundBets.clear(); totalBets.clear();
        foldedPlayers.clear(); allInPlayers.clear(); raiseRights.clear(); showdownHandsRevealed.clear(); handPlayers.clear();
        humanActions.clear();
        boardRevealHandler = null;
        baseSmallBlind = currentSmallBlind = DEFAULT_SMALL_BLIND;
        baseBigBlind = currentBigBlind = DEFAULT_BIG_BLIND;
        dynamicBlindsEnabled = false; handsPerBlindLevel = 5; blindIncreasePercent = 50; handsPlayed = 0;
        pot = 0; currentBet = 0; minimumRaise = DEFAULT_BIG_BLIND; dealerIndex = 0;
    }
    void useEvaluatorForChecks(HandEvaluator evaluator) { handEvaluator = evaluator; }

    public static PokerGame getInstance() { return INSTANCE; }
    void setBoardRevealHandler(Consumer<String> handler) { boardRevealHandler = handler; }
    void setBlindSettings(int smallBlind, int bigBlind, boolean dynamic, int handsPerLevel, int increasePercent) {
        if (smallBlind < 1 || bigBlind < smallBlind) {
            throw new IllegalArgumentException("The big blind must be at least the small blind.");
        }
        if (handsPerLevel < 1 || increasePercent < 10 || increasePercent > 200) {
            throw new IllegalArgumentException("Blind levels need 1+ hands and a 10–200% increase.");
        }
        baseSmallBlind = smallBlind;
        baseBigBlind = bigBlind;
        currentSmallBlind = smallBlind;
        currentBigBlind = bigBlind;
        dynamicBlindsEnabled = dynamic;
        handsPerBlindLevel = handsPerLevel;
        blindIncreasePercent = increasePercent;
        handsPlayed = 0;
    }

    private int blindAtLevel(int startingBlind, int level) {
        double scaled = startingBlind * Math.pow(1.0 + blindIncreasePercent / 100.0, level);
        return (int) Math.min(1_000_000_000L, Math.max(startingBlind, Math.round(scaled)));
    }
    public void addPlayer(Player player) { playerRegistry.add(player); }
    public List<Player> getPlayers() { return playerRegistry.getAll(); }
    public Optional<Player> findPlayerByName(String name) { return playerRegistry.findByName(name); }
    public List<Card> getCommunityCards() { return List.copyOf(communityCards); }
    public int getPot() { return pot; }
    public Map<SeatRole, Player> getRoles() { return Map.copyOf(roles); }

    public void startHand(int requestedDealerIndex) {
        List<Player> roster = playerRegistry.getAll();
        if (roster.size() < 2 || roster.size() > 8) {
            throw new IllegalStateException("A table needs between 2 and 8 players.");
        }
        if (roster.stream().filter(player -> player.getChips() > 0).count() < 2) {
            throw new IllegalStateException("At least two players need chips to start a hand.");
        }

        int blindLevel = dynamicBlindsEnabled ? handsPlayed / handsPerBlindLevel : 0;
        currentSmallBlind = blindAtLevel(baseSmallBlind, blindLevel);
        currentBigBlind = blindAtLevel(baseBigBlind, blindLevel);
        handPlayers = new ArrayList<>();
        humanActions.clear();
        int firstSeat = Math.floorMod(requestedDealerIndex, roster.size());
        for (int offset = 0; offset < roster.size(); offset++) {
            Player player = roster.get((firstSeat + offset) % roster.size());
            if (player.getChips() > 0) handPlayers.add(player);
        }
        dealerIndex = 0;

        deck.reset();
        deck.shuffle();
        communityCards.clear();
        showdownHandsRevealed.clear();
        roles.clear();
        roundBets.clear();
        totalBets.clear();
        foldedPlayers.clear();
        allInPlayers.clear();
        raiseRights.clear();
        pot = 0;
        currentBet = currentBigBlind;
        minimumRaise = currentBigBlind;
        for (Player player : handPlayers) {
            player.clearHand();
            roundBets.put(player, 0);
            totalBets.put(player, 0);
        }

        int smallBlindIndex = handPlayers.size() == 2 ? dealerIndex : (dealerIndex + 1) % handPlayers.size();
        int bigBlindIndex = (smallBlindIndex + 1) % handPlayers.size();
        roles.put(SeatRole.DEALER, handPlayers.get(dealerIndex));
        roles.put(SeatRole.SMALL_BLIND, handPlayers.get(smallBlindIndex));
        roles.put(SeatRole.BIG_BLIND, handPlayers.get(bigBlindIndex));

        int firstCardIndex = handPlayers.size() == 2 ? dealerIndex : smallBlindIndex;
        for (int round = 0; round < 2; round++) {
            for (int offset = 0; offset < handPlayers.size(); offset++) {
                handPlayers.get((firstCardIndex + offset) % handPlayers.size()).receiveCard(deck.draw());
            }
        }

        postBlind(handPlayers.get(smallBlindIndex), currentSmallBlind);
        postBlind(handPlayers.get(bigBlindIndex), currentBigBlind);
        for (Player player : handPlayers) {
            if (!allInPlayers.contains(player)) raiseRights.add(player);
        }
        System.out.println("\nBlinds posted: " + currentSmallBlind + " / " + currentBigBlind + " simulated chips.");
        handsPlayed++;
    }

    public void playHand() {
        if (handPlayers.size() < 2 || roles.isEmpty()) {
            throw new IllegalStateException("Start a hand before playing it.");
        }
        System.out.println("\nDealer: " + roles.get(SeatRole.DEALER).getName());
        if (handPlayers.size() == 2 && roles.get(SeatRole.DEALER) == roles.get(SeatRole.SMALL_BLIND)) {
            System.out.println("Dealer is also the small blind.");
        }
        System.out.println("Small blind: " + roles.get(SeatRole.SMALL_BLIND).getName()
                + " | Big blind: " + roles.get(SeatRole.BIG_BLIND).getName());

        int bigBlindIndex = handPlayers.indexOf(roles.get(SeatRole.BIG_BLIND));
        if (bettingRound((bigBlindIndex + 1) % handPlayers.size())) return;
        if (noFurtherBettingPossible()) {
            runOutBoard();
            settleShowdown();
            return;
        }

        int firstPostFlopIndex = (dealerIndex + 1) % handPlayers.size();
        int[] cardsPerStreet = {3, 1, 1};
        String[] streetNames = {"FLOP", "TURN", "RIVER"};
        for (int street = 0; street < cardsPerStreet.length; street++) {
            if (activePlayers().size() == 1) {
                settleByFold(activePlayers().get(0));
                return;
            }
            deck.draw(); // Burn one card before revealing community cards.
            for (int i = 0; i < cardsPerStreet[street]; i++) communityCards.add(deck.draw());
            resetBettingRound();
            System.out.println("\n--- " + streetNames[street] + " ---");
            if (bettingRound(firstPostFlopIndex)) return;
            if (noFurtherBettingPossible()) {
                runOutBoard();
                settleShowdown();
                return;
            }
        }
        settleShowdown();
    }

    /** No side-pot betting can continue when at most one live player still has chips. */
    private boolean noFurtherBettingPossible() {
        List<Player> remaining = activePlayers();
        return remaining.size() > 1 && remaining.stream().filter(player -> !allInPlayers.contains(player)).count() <= 1;
    }

    /** Deals every outstanding street when no live player can make another decision. */
    private void runOutBoard() {
        if (communityCards.size() < 5) {
            System.out.println("\nNo more betting is possible. Dealing the rest of the board.");
            revealShowdownHands();
            printShowdownOdds();
        }
        while (communityCards.size() < 5) {
            int cardsToDeal = communityCards.size() < 3
                    ? 3 - communityCards.size() : 1;
            cardsToDeal = Math.min(cardsToDeal, 5 - communityCards.size());
            String upcomingStreet = communityCards.size() < 3 ? "FLOP"
                    : communityCards.size() == 3 ? "TURN" : "RIVER";
            Consumer<String> revealHandler = boardRevealHandler;
            if (revealHandler != null) revealHandler.accept(upcomingStreet);
            deck.draw(); // Burn one card only after the player asks to reveal this street.
            for (int i = 0; i < cardsToDeal; i++) communityCards.add(deck.draw());
            String street = switch (communityCards.size()) {
                case 3 -> "FLOP";
                case 4 -> "TURN";
                default -> "RIVER";
            };
            System.out.println("\n--- " + street + " ---");
            System.out.println("Community cards: " + communityCards);
            printShowdownOdds();
        }
    }

    /** Reveals the live players' hole cards as soon as an all-in showdown begins. */
    private void revealShowdownHands() {
        for (Player player : activePlayers()) {
            if (player.getHoleCards().size() == 2 && showdownHandsRevealed.add(player)) {
                System.out.println(player.getName() + " has showdown cards: " + player.getHoleCards());
            }
        }
    }

    /** Reports estimated win chance and tie-adjusted equity before an all-in runout. */
    private void printShowdownOdds() {
        List<Player> contenders = activePlayers();
        if (contenders.size() < 2 || contenders.stream().anyMatch(player -> player.getHoleCards().size() != 2)) return;
        Set<Card> known = new LinkedHashSet<>(communityCards);
        for (Player player : contenders) known.addAll(player.getHoleCards());
        List<Card> remainingDeck = new ArrayList<>();
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) {
                Card card = new Card(rank, suit);
                if (!known.contains(card)) remainingDeck.add(card);
            }
        }
        int missing = 5 - communityCards.size();
        if (remainingDeck.size() < missing) return;
        final int samples = 1200;
        Map<Player, Double> wins = new LinkedHashMap<>();
        Map<Player, Double> equity = new LinkedHashMap<>();
        contenders.forEach(player -> { wins.put(player, 0.0); equity.put(player, 0.0); });
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int sample = 0; sample < samples; sample++) {
            Collections.shuffle(remainingDeck, random);
            List<Card> board = new ArrayList<>(communityCards);
            board.addAll(remainingDeck.subList(0, missing));
            Map<Player, HandValue> values = new LinkedHashMap<>();
            HandValue best = null;
            for (Player player : contenders) {
                List<Card> seven = new ArrayList<>(player.getHoleCards());
                seven.addAll(board);
                HandValue value = handEvaluator.evaluate(seven);
                values.put(player, value);
                if (best == null || value.compareTo(best) > 0) best = value;
            }
            HandValue winningValue = best;
            List<Player> winners = contenders.stream().filter(player -> winningValue.equals(values.get(player))).toList();
            double share = 1.0 / winners.size();
            for (Player winner : winners) {
                equity.merge(winner, share, Double::sum);
                if (winners.size() == 1) wins.merge(winner, 1.0, Double::sum);
            }
        }
        System.out.println("Estimated showdown odds (" + samples + " simulated runouts):");
        for (Player player : contenders) {
            double winPercent = 100.0 * wins.get(player) / samples;
            double equityPercent = 100.0 * equity.get(player) / samples;
            System.out.printf("Showdown odds: %s — %.1f%% win, %.1f%% equity%n",
                    player.getName(), winPercent, equityPercent);
        }
    }

    private void postBlind(Player player, int blind) {
        int amount = Math.min(blind, player.getChips());
        commit(player, amount);
        if (player.getChips() == 0) allInPlayers.add(player);
    }

    private void commit(Player player, int amount) {
        try {
            player.placeBet(amount);
        } catch (InvalidBetException | InsufficientChipsException ex) {
            throw new IllegalStateException("Could not collect chips: " + ex.getMessage(), ex);
        }
        roundBets.merge(player, amount, Integer::sum);
        totalBets.merge(player, amount, Integer::sum);
        pot += amount;
    }

    private boolean bettingRound(int firstPlayerIndex) {
        if (activePlayers().size() == 1) {
            settleByFold(activePlayers().get(0));
            return true;
        }
        Set<Player> pending = new LinkedHashSet<>();
        for (Player player : handPlayers) {
            if (!foldedPlayers.contains(player) && !allInPlayers.contains(player)) pending.add(player);
        }
        if (pending.size() < 2 && pending.stream().allMatch(player -> roundBets.get(player) >= currentBet)) {
            return false; // No opponent with chips can respond, so deal the rest of the board.
        }
        int nextIndex = firstPlayerIndex;

        while (activePlayers().size() > 1 && !pending.isEmpty()) {
            int actorIndex = findNextPending(pending, nextIndex);
            if (actorIndex < 0) break;
            Player actor = handPlayers.get(actorIndex);
            nextIndex = (actorIndex + 1) % handPlayers.size();
            printTable(actor);

            boolean accepted = false;
            while (!accepted) {
                int callAmount = Math.max(0, currentBet - roundBets.get(actor));
                boolean canRaise = raiseRights.contains(actor) && hasOpponentWhoCanRespond(actor)
                        && actor.getChips() >= callAmount + minimumRaise;
                int allInTarget = roundBets.get(actor) + actor.getChips();
                int allInIncrease = allInTarget - currentBet;
                boolean canAllIn = actor.getChips() > 0 && (allInIncrease <= 0
                        || (hasOpponentWhoCanRespond(actor)
                            && (allInIncrease < minimumRaise || raiseRights.contains(actor))));
                GameView view = new GameView(pot, currentBet, roundBets.get(actor), minimumRaise,
                        actor.getChips(), canRaise, canAllIn, communityCards, actor.getHoleCards(),
                        Math.max(1, activePlayers().size() - 1),
                        Math.floorMod(actorIndex - dealerIndex, handPlayers.size()),
                        humanRangeContextFor(actor));
                PlayerAction action = actor.chooseAction(view);
                try {
                    applyAction(actor, action, pending);
                    accepted = true;
                } catch (InvalidBetException | InsufficientChipsException ex) {
                    System.out.println(ex.getMessage());
                }
            }
        }
        if (activePlayers().size() == 1) {
            settleByFold(activePlayers().get(0));
            return true;
        }
        return false;
    }

    private int findNextPending(Set<Player> pending, int startIndex) {
        for (int offset = 0; offset < handPlayers.size(); offset++) {
            int index = (startIndex + offset) % handPlayers.size();
            if (pending.contains(handPlayers.get(index))) return index;
        }
        return -1;
    }

    private void applyAction(Player player, PlayerAction action, Set<Player> pending)
            throws InvalidBetException, InsufficientChipsException {
        int amountToCall = Math.max(0, currentBet - roundBets.get(player));
        int potBefore = pot;
        int currentBetBefore = currentBet;
        int chipsBefore = player.getChips();
        switch (action.type()) {
            case FOLD -> {
                foldedPlayers.add(player);
                pending.remove(player);
                raiseRights.remove(player);
                System.out.println(player.getName() + " folds.");
            }
            case CHECK -> {
                if (amountToCall > 0) throw new InvalidBetException("There is a bet to call; choose call, all-in, or fold.");
                pending.remove(player);
                raiseRights.remove(player);
                System.out.println(player.getName() + " checks.");
            }
            case CALL -> {
                if (amountToCall <= 0) throw new InvalidBetException("There is no bet to call; choose check or bet.");
                int contribution = Math.min(amountToCall, player.getChips());
                commit(player, contribution);
                pending.remove(player);
                raiseRights.remove(player);
                if (player.getChips() == 0) allInPlayers.add(player);
                System.out.println(player.getName() + " calls " + contribution
                        + (contribution < amountToCall ? " all-in." : "."));
            }
            case RAISE -> raise(player, action.amount(), pending);
            case ALL_IN -> goAllIn(player, pending);
        }
        if (player instanceof HumanPlayer) {
            humanActions.add(new HandActionObservation(action.type(), chipsBefore - player.getChips(),
                    potBefore, currentBetBefore, amountToCall, currentBet,
                    allInPlayers.contains(player), communityCards));
        }
    }

    private HumanRangeContext humanRangeContextFor(Player actor) {
        for (int index = 0; index < handPlayers.size(); index++) {
            Player player = handPlayers.get(index);
            if (player instanceof HumanPlayer && player != actor && !foldedPlayers.contains(player)) {
                return new HumanRangeContext(Math.floorMod(index - dealerIndex, handPlayers.size()),
                        handPlayers.size(), humanActions);
            }
        }
        return null;
    }

    private void raise(Player player, int raiseBy, Set<Player> pending)
            throws InvalidBetException, InsufficientChipsException {
        int amountToCall = Math.max(0, currentBet - roundBets.get(player));
        if (!raiseRights.contains(player)) {
            throw new InvalidBetException("Your raise rights have not reopened. You may call or fold.");
        }
        if (!hasOpponentWhoCanRespond(player)) {
            throw new InvalidBetException("There is no player with chips who can respond to a raise.");
        }
        if (raiseBy < minimumRaise) throw new InvalidBetException("The minimum raise is " + minimumRaise + " chips.");
        int totalCost = amountToCall + raiseBy;
        if (totalCost > player.getChips()) throw new InsufficientChipsException("That raise is more than your chip stack.");

        commit(player, totalCost);
        currentBet += raiseBy;
        minimumRaise = raiseBy;
        boolean allIn = player.getChips() == 0;
        if (allIn) allInPlayers.add(player);
        reopenForFullRaise(player, pending);
        System.out.println(player.getName() + " raises by " + raiseBy + " to " + currentBet
                + (allIn ? " and is all-in." : "."));
    }

    private void goAllIn(Player player, Set<Player> pending)
            throws InvalidBetException, InsufficientChipsException {
        int chips = player.getChips();
        if (chips <= 0) throw new InsufficientChipsException("This player has no chips left to bet.");
        int totalAfterBet = roundBets.get(player) + chips;
        int increase = totalAfterBet - currentBet;
        if (increase > 0) {
            if (!hasOpponentWhoCanRespond(player)) {
                throw new InvalidBetException("There is no player with chips who can respond to an all-in raise.");
            }
            boolean fullRaise = increase >= minimumRaise;
            if (fullRaise && !raiseRights.contains(player)) {
                throw new InvalidBetException("Your raise rights have not reopened; this all-in would be a full raise.");
            }
            commit(player, chips);
            allInPlayers.add(player);
            currentBet = totalAfterBet;
            raiseRights.remove(player);
            if (fullRaise) {
                minimumRaise = increase;
                reopenForFullRaise(player, pending);
                System.out.println(player.getName() + " goes all-in, raising by " + increase + " to " + currentBet + ".");
            } else {
                pending.clear();
                pending.addAll(playersWhoMustRespond(player));
                System.out.println(player.getName() + " makes a short all-in raise to " + currentBet + ".");
            }
        } else {
            commit(player, chips);
            allInPlayers.add(player);
            pending.remove(player);
            raiseRights.remove(player);
            System.out.println(player.getName() + " calls all-in for " + chips + " chips.");
        }
    }

    private void reopenForFullRaise(Player raiser, Set<Player> pending) {
        raiseRights.clear();
        for (Player player : handPlayers) {
            if (player != raiser && !foldedPlayers.contains(player) && !allInPlayers.contains(player)) {
                raiseRights.add(player);
            }
        }
        pending.clear();
        pending.addAll(playersWhoMustRespond(raiser));
    }

    private List<Player> playersWhoMustRespond(Player raiser) {
        return handPlayers.stream().filter(player -> player != raiser
                && !foldedPlayers.contains(player) && !allInPlayers.contains(player)
                && roundBets.get(player) < currentBet).toList();
    }

    private boolean hasOpponentWhoCanRespond(Player player) {
        return handPlayers.stream().anyMatch(other -> other != player
                && !foldedPlayers.contains(other) && !allInPlayers.contains(other)
                && other.getChips() > 0);
    }

    private void resetBettingRound() {
        roundBets.replaceAll((player, amount) -> 0);
        currentBet = 0;
        minimumRaise = currentBigBlind;
        raiseRights.clear();
        for (Player player : handPlayers) {
            if (!foldedPlayers.contains(player) && !allInPlayers.contains(player)) raiseRights.add(player);
        }
    }

    private List<Player> activePlayers() {
        return handPlayers.stream().filter(player -> !foldedPlayers.contains(player)).toList();
    }

    private void printTable(Player actor) {
        System.out.println("\nCommunity cards: " + (communityCards.isEmpty() ? "(none yet)" : communityCards));
        System.out.println("Pot: " + pot + " | Bet to match: " + currentBet);
        for (Player player : playerRegistry.getAll()) {
            String status = !handPlayers.contains(player) ? " [out of chips]"
                    : foldedPlayers.contains(player) ? " [folded]"
                    : allInPlayers.contains(player) ? " [ALL-IN]" : "";
            System.out.println("  " + player.getName() + ": " + player.getChips() + " chips" + status);
        }
        if (actor instanceof HumanPlayer) System.out.println("Your cards: " + actor.getHoleCards());
        else System.out.println(actor.getName() + " is thinking...");
    }

    private void settleByFold(Player winner) {
        System.out.println("\nEveryone else folded. " + winner.getName() + " wins the pot.");
        List<PotLayer> pots = buildSidePots();
        int awarded = 0;
        for (PotLayer sidePot : pots) {
            List<Player> eligible = sidePot.eligible().contains(winner) ? sidePot.eligible() : List.of(winner);
            awardLayer(sidePot.amount(), eligible);
            awarded += sidePot.amount();
        }
        System.out.println(winner.getName() + " collects " + awarded + " chips.");
        pot = 0;
    }

    private void settleShowdown() {
        // Safety net: a showdown always evaluates the complete five-card board,
        // even if a future betting path accidentally ends a street early.
        runOutBoard();
        Map<Player, HandValue> values = new LinkedHashMap<>();
        for (Player player : activePlayers()) {
            List<Card> sevenCards = new ArrayList<>(player.getHoleCards());
            sevenCards.addAll(communityCards);
            values.put(player, handEvaluator.evaluate(sevenCards));
        }

        System.out.println("\n--- SHOWDOWN ---");
        revealShowdownHands();
        printFinalShowdownOdds(values);
        for (PotLayer sidePot : buildSidePots()) {
            List<Player> eligible = sidePot.eligible().isEmpty() ? activePlayers() : sidePot.eligible();
            HandValue best = eligible.stream().map(values::get).filter(value -> value != null)
                    .max(HandValue::compareTo).orElseThrow();
            List<Player> winners = eligible.stream().filter(player -> best.equals(values.get(player))).toList();
            awardLayer(sidePot.amount(), winners);
            String winnerNames = String.join(" and ", winners.stream().map(Player::getName).toList());
            if (winners.size() == 1) {
                System.out.println(winnerNames + " wins " + sidePot.amount() + " chips with " + best + ".");
            } else {
                System.out.println(winnerNames + " split " + sidePot.amount() + " chips with " + best + ".");
            }
        }
        pot = 0;
    }

    /** Reports the realized win chance and split-pot equity on the completed board. */
    private void printFinalShowdownOdds(Map<Player, HandValue> values) {
        if (values.isEmpty()) return;
        HandValue best = values.values().stream().max(HandValue::compareTo).orElseThrow();
        List<Player> winners = values.entrySet().stream()
                .filter(entry -> best.equals(entry.getValue()))
                .map(Map.Entry::getKey).toList();
        System.out.println("Final showdown odds (completed board):");
        for (Player player : values.keySet()) {
            boolean outrightWinner = winners.size() == 1 && winners.contains(player);
            double winPercent = outrightWinner ? 100.0 : 0.0;
            double equityPercent = winners.contains(player) ? 100.0 / winners.size() : 0.0;
            System.out.printf(java.util.Locale.ROOT, "Showdown odds: %s — %.1f%% win, %.1f%% equity%n",
                    player.getName(), winPercent, equityPercent);
        }
    }

    private record PotLayer(int amount, List<Player> eligible) { }

    private List<PotLayer> buildSidePots() {
        List<Integer> levels = totalBets.values().stream().filter(amount -> amount > 0)
                .distinct().sorted().toList();
        List<PotLayer> pots = new ArrayList<>();
        int previousLevel = 0;
        for (int level : levels) {
            List<Player> contributors = handPlayers.stream()
                    .filter(player -> totalBets.get(player) >= level).toList();
            int amount = (level - previousLevel) * contributors.size();
            if (contributors.size() == 1) {
                Player unmatchedPlayer = contributors.get(0);
                unmatchedPlayer.receiveChips(amount);
                pot -= amount;
                System.out.println("Returned " + amount + " unmatched chips to " + unmatchedPlayer.getName() + ".");
            } else if (amount > 0) {
                List<Player> eligible = contributors.stream().filter(player -> !foldedPlayers.contains(player)).toList();
                pots.add(new PotLayer(amount, eligible));
            }
            previousLevel = level;
        }
        return pots;
    }

    private void awardLayer(int amount, List<Player> contenders) {
        List<Player> winners = new ArrayList<>(contenders);
        winners.sort(Comparator.comparingInt(player -> Math.floorMod(
                handPlayers.indexOf(player) - dealerIndex - 1, handPlayers.size())));
        int share = amount / winners.size();
        int oddChips = amount % winners.size();
        for (int i = 0; i < winners.size(); i++) {
            int award = share + (i < oddChips ? 1 : 0);
            if (award > 0) winners.get(i).receiveChips(award);
        }
    }
}
