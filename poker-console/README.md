# Console Texas Hold'em (CIS 2103)

A Java Texas Hold'em project for CIS 2103 using simulated chips only.

## Open in NetBeans

1. Choose **File → Open Project** and select this `poker-console` folder.
2. Run `edu.usc.cis2103.poker.PokerGuiApplication` for the graphical table and pregame setup, or `edu.usc.cis2103.poker.PokerApplication` for the console game.
3. The default table has four seats: you, Random Bot, Cautious Bot, and a second Random Bot. The setup screen lets you add or remove either bot type.

The project targets Java 17 or later.

## Game features

- Abstract `Player` with three subclasses: `HumanPlayer`, `RandomBot`, and `CautiousBot`.
- `Bettable` defines `placeBet` and `getChips`. `TurnAnnouncer` has a default method that prints a turn message; the human and Random Bot implement it, while Cautious Bot uses only `Bettable`.
- The console application has a menu to start, read instructions, or exit.
- Rotating dealer, small blind, and big blind roles are independent of player types.
- Singleton `PokerGame` manages the table, player collection, and deck.
- `PlayerRegistry<T>` demonstrates generics, and invalid bets use checked exceptions.
- No-limit betting supports fold, check, call, raise, and all-in across pre-flop, flop, turn, and river.
- The game handles short raises, side pots, unmatched-chip refunds, ties, and odd chips.
- Showdown compares standard hand categories and kickers. Players with no chips sit out; the game ends when fewer than two players have chips.
- No real money is involved.

The UML source drafts are in `uml/`; export them to PNG/PDF for submission.
