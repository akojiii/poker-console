package edu.usc.cis2103.poker;

/** Adjustable equity and decision settings for the Custom Bot. */
public record BotStrategySettings(int equitySamples, int aggressionPercent, int riskTolerancePercent) {
    public BotStrategySettings {
        if (equitySamples < 40 || equitySamples > 1200) {
            throw new IllegalArgumentException("Equity samples must be from 40 to 1200.");
        }
        checkPercent(aggressionPercent, "Aggression");
        checkPercent(riskTolerancePercent, "Risk tolerance");
    }

    public static BotStrategySettings standard() {
        return new BotStrategySettings(160, 55, 50);
    }

    public static BotStrategySettings customDefault() {
        return new BotStrategySettings(240, 55, 50);
    }

    private static void checkPercent(int value, String label) {
        if (value < 0 || value > 100) {
            throw new IllegalArgumentException(label + " must be from 0 to 100.");
        }
    }
}
