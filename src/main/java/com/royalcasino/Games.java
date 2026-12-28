package com.royalcasino;

import java.util.Random;

/** Pure game rules: no Minecraft classes, so they can be tested with plain Java. */
public final class Games {
    private Games() {}

    /** multiplier = total returned per staked coin (0 = loss). */
    public record Result(String text, int multiplier) {}

    public static Result coinFlip(Random rng, boolean heads) {
        boolean landed = rng.nextBoolean();
        return new Result(landed ? "Орёл" : "Решка", landed == heads ? 2 : 0);
    }

    private static final int[] RED = {1,3,5,7,9,12,14,16,18,19,21,23,25,27,30,32,34,36};

    public static boolean isRed(int n) {
        for (int r : RED) if (r == n) return true;
        return false;
    }

    /** European wheel. bet: red, black, even, odd or a number 0..36. */
    public static int roulettePayout(int n, String bet) {
        return switch (bet) {
            case "red" -> isRed(n) ? 2 : 0;
            case "black" -> n != 0 && !isRed(n) ? 2 : 0;
            case "even" -> n != 0 && n % 2 == 0 ? 2 : 0;
            case "odd" -> n % 2 == 1 ? 2 : 0;
            default -> Integer.parseInt(bet) == n ? 36 : 0;
        };
    }

    public static boolean validRouletteBet(String bet) {
        return bet.matches("red|black|even|odd|[0-9]|[12][0-9]|3[0-6]");
    }

    private static final String[] SYMBOLS = {"Вишня", "Лимон", "Колокол", "Звезда", "Семёрка", "Корона"};
    private static final int[] TRIPLE = {5, 10, 15, 20, 30, 80};

    public static int slotPayout(int a, int b, int c) {
        if (a == b && b == c) return TRIPLE[a];
        return a == b ? 1 : 0;
    }

    public static Result slots(Random rng) {
        int a = rng.nextInt(6), b = rng.nextInt(6), c = rng.nextInt(6);
        return new Result(SYMBOLS[a] + " | " + SYMBOLS[b] + " | " + SYMBOLS[c], slotPayout(a, b, c));
    }
}
