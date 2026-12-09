package edu.usc.cis2103.poker;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class PokerApplication {
    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);
        PokerGame game = PokerGame.getInstance();
        System.out.println("Console Texas Hold'em - simulated chips only");
        System.out.println("No-limit betting with 10/20 blinds. Choose fold, check, call, raise, or all-in when available.");
        String name;
        int startingChips = 500;
        List<String> botTypes;
        BotStrategySettings customBotSettings = BotStrategySettings.customDefault();
        if (args.length >= 4 && "--gui-setup".equals(args[0])) {
            name = args[1].isBlank() ? "Player" : args[1].trim();
            startingChips = Math.max(100, Integer.parseInt(args[2]));
            botTypes = parseBotTypes(args[3]);
            if (args.length >= 7) {
                customBotSettings = new BotStrategySettings(Integer.parseInt(args[4]), Integer.parseInt(args[5]),
                        Integer.parseInt(args[6]));
            }
        } else {
            if (!showMainMenu(input)) return;
            System.out.print("Enter your player name: ");
            if (!input.hasNextLine()) return;
            name = input.nextLine().trim();
            if (name.isBlank()) name = "Player";
            botTypes = defaultBotTypes(readTableSize(input));
        }

        game.addPlayer(new HumanPlayer("P1", name, startingChips, input));
        for (int index = 0; index < botTypes.size(); index++) {
            String type = botTypes.get(index);
            String id = "B" + (index + 1);
            String botName = uniqueBotName(game, type);
            Player bot = switch (type) {
                case "Cautious Bot" -> new CautiousBot(id, botName, startingChips);
                case "Smart Bot" -> new SmartBot(id, botName, startingChips, BotStrategySettings.standard());
                case "Custom Bot" -> new CustomBot(id, botName, startingChips, customBotSettings);
                default -> new RandomBot(id, botName, startingChips);
            };
            game.addPlayer(bot);
        }
        int dealerIndex = 0;
        while (true) {
            try {
                game.startHand(dealerIndex);
                game.playHand();
            } catch (IllegalStateException ex) {
                System.out.println("\nGame over: " + ex.getMessage());
                break;
            }

            System.out.println("\nChip stacks:");
            for (Player player : game.getPlayers()) {
                System.out.println("  " + player.getName() + ": " + player.getChips());
            }
            if (game.getPlayers().get(0).getChips() == 0) {
                System.out.println("You are out of chips, so the game has ended.");
                break;
            }
            boolean playNextHand = false;
            boolean keepRunning = true;
            while (keepRunning) {
                System.out.print("Next: (y) play another hand, (s) search a player, (n) quit: ");
                if (!input.hasNextLine()) {
                    keepRunning = false;
                    break;
                }
                String choice = input.nextLine().trim().toLowerCase();
                switch (choice) {
                    case "y" -> {
                        dealerIndex = (dealerIndex + 1) % game.getPlayers().size();
                        playNextHand = true;
                        keepRunning = false;
                    }
                    case "s" -> searchPlayer(input, game);
                    case "n", "" -> keepRunning = false;
                    default -> System.out.println("Enter y, s, or n.");
                }
            }
            if (!playNextHand) break;
        }
        System.out.println("\nThanks for playing. Chips have no real-world value.");
    }

    private static boolean showMainMenu(Scanner input) {
        while (true) {
            System.out.println("\n=== TEXAS HOLD'EM ===");
            System.out.println("1. Start game");
            System.out.println("2. How to play");
            System.out.println("3. Exit");
            System.out.print("Choose an option: ");
            if (!input.hasNextLine()) return false;
            switch (input.nextLine().trim()) {
                case "1" -> { return true; }
                case "2" -> printInstructions();
                case "3" -> { return false; }
                default -> System.out.println("Enter 1, 2, or 3.");
            }
        }
    }

    private static void printInstructions() {
        System.out.println("\nPlay Texas Hold'em with simulated chips only.");
        System.out.println("Choose fold, check, call, raise, or all-in when prompted.");
        System.out.println("The best five-card hand wins the pot at showdown.");
    }

    private static int readTableSize(Scanner input) {
        while (true) {
            System.out.print("Players at the table, including you (2-8) [4]: ");
            if (!input.hasNextLine()) return 4;
            String answer = input.nextLine().trim();
            if (answer.isEmpty()) return 4;
            try {
                int count = Integer.parseInt(answer);
                if (count >= 2 && count <= 8) return count;
            } catch (NumberFormatException ignored) {
                // Print the same prompt again for nonnumeric input.
            }
            System.out.println("Enter a whole number from 2 to 8.");
        }
    }

    private static List<String> parseBotTypes(String text) {
        List<String> bots = new ArrayList<>();
        for (String type : text.split(",")) {
            if (type.equals("Random Bot") || type.equals("Cautious Bot") || type.equals("Smart Bot") || type.equals("Custom Bot")) {
                bots.add(type);
            }
        }
        return bots.isEmpty() ? defaultBotTypes(4) : bots.subList(0, Math.min(7, bots.size()));
    }

    private static List<String> defaultBotTypes(int seats) {
        List<String> bots = new ArrayList<>();
        if (seats == 2) return List.of("Cautious Bot");
        bots.add("Random Bot");
        bots.add("Cautious Bot");
        if (seats >= 4) bots.add("Smart Bot");
        while (bots.size() < seats - 1) bots.add("Random Bot");
        return bots;
    }

    private static String uniqueBotName(PokerGame game, String baseName) {
        String candidate = baseName;
        int suffix = 2;
        while (isNameTaken(game, candidate)) {
            candidate = baseName + " " + suffix++;
        }
        return candidate;
    }

    private static boolean isNameTaken(PokerGame game, String name) {
        return game.getPlayers().stream().anyMatch(player -> player.getName().equalsIgnoreCase(name));
    }

    private static void searchPlayer(Scanner input, PokerGame game) {
        System.out.print("Player name to search: ");
        if (!input.hasNextLine()) return;
        String query = input.nextLine().trim();
        game.findPlayerByName(query).ifPresentOrElse(
                player -> System.out.println(player.getName() + " has " + player.getChips()
                        + " simulated chips" + (player.getChips() == 0 ? " and is out of the game." : ".")),
                () -> System.out.println("No player named " + query + " is at this table."));
    }
}
