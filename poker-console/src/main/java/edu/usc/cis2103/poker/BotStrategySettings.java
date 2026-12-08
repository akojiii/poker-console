package edu.usc.cis2103.poker;

/** Adjustable strategy mix for Smart Bot and Custom Bot. Percentage fields use 0..100. */
public record BotStrategySettings(int equitySamples, int aggressionPercent,
                                  int bluffFrequencyPercent, int rangeTightnessPercent,
                                  int actionSensitivityPercent, boolean playerRangeEnabled,
                                  boolean bluffingEnabled) {
    public BotStrategySettings {
        if (equitySamples < 40 || equitySamples > 1200) {
            throw new IllegalArgumentException("Equity samples must be from 40 to 1200.");
        }
        checkPercent(aggressionPercent, "Aggression");
        checkPercent(bluffFrequencyPercent, "Bluff frequency");
        checkPercent(rangeTightnessPercent, "Range tightness");
        checkPercent(actionSensitivityPercent, "Action sensitivity");
    }

    public static BotStrategySettings standard() {
        return new BotStrategySettings(160, 55, 14, 55, 70, true, true);
    }

    public static BotStrategySettings customDefault() {
        return new BotStrategySettings(240, 55, 18, 60, 75, true, true);
    }

    private static void checkPercent(int value, String label) {
        if (value < 0 || value > 100) {
            throw new IllegalArgumentException(label + " must be from 0 to 100.");
        }
    }
}
