# Console Texas Hold'em (CIS 2103)

A Java console Texas Hold'em project for CIS 2103 using simulated chips only.

## Open in NetBeans

1. Choose **File → Open Project** and select this `poker-console` folder.
2. Run `edu.usc.cis2103.poker.PokerGuiApplication` for the graphical table and pregame setup.
3. The setup starts with four seats (you plus Random, Cautious, and Smart bots). Edit your name and starting stack, add or remove bots, then start the hand. At least one bot is required; up to seven bots are supported. Use **Strategy settings** to tune Custom Bot.

To run the console version instead, run `edu.usc.cis2103.poker.PokerApplication`. Its blank seat-count answer defaults to four seats.

The project targets Java 17 or later. The local computer has Java 24, so it can compile the starter directly with `javac` even if Maven is not installed.

## Website preview

Open a terminal in the `website` folder and run `node server.js`, then visit `http://127.0.0.1:8765`. This is a local visual preview; it is not uploaded to the university server. The web page currently deals preview hands in the browser, while betting and the Java game connection are future stages.

## Console game features

- Abstract `Player` with `HumanPlayer`, `RandomBot`, `CautiousBot`, `SmartBot`, and `CustomBot` player types.
- `Bettable` defines both `placeBet` and `getChips`. `TurnAnnouncer` provides a default turn message; `HumanPlayer` and `RandomBot` implement it, while `CautiousBot` uses only the betting interface.
- The console application opens with a menu to start, read instructions, or exit.
- The Smart Bot estimates equity with Monte Carlo hand runouts against randomly sampled opponent cards, then compares its equity with the pot odds to choose whether to check, call, raise, go all-in, or fold.
- **Custom Bot** uses the same first-iteration decision model, with adjustable equity samples, aggression, and risk tolerance. These settings apply only to Custom Bot.
- This is a simplified classroom strategy, not a GTO solver. It samples unseen opponent cards, estimates equity with Monte Carlo runouts, and compares equity with pot odds; it does not infer opponents' ranges or use bluff logic.
- Rotating dealer, small blind, and big blind roles are represented separately from player types.
- A Singleton `PokerGame` owns the deck and tracks players and table cards.
- `Bettable`, a generic `PlayerRegistry<T>`, and checked bet exceptions are in place.
- The game posts rotating 10/20 simulated-chip blinds and supports fold, check, call, raise, and all-in.
- No-limit betting runs pre-flop, flop, turn, and river. The game handles short raises, raise rights, side pots, unmatched-chip refunds, ties, and odd chips.
- Showdown compares all standard hand categories, including a royal flush, and uses kickers to break ties.
- Players with no chips sit out. The game ends when fewer than two players have chips.
- No real money is involved.

## Run the checks

In NetBeans, right-click `PokerGameChecks.java` under **Test Packages** and choose **Run File**. The dependency-free checks cover the deck, all hand categories, side pots, all-in rules, chip conservation, tied pots, odd-chip order, heads-up roles, and eight-seat setup.

The website in `website/` is an optional visual preview and is not connected to the Java classes. The UML source drafts are in `uml/`; export them to PNG/PDF for submission.
