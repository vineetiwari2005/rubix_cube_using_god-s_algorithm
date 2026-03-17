package com.godalgo.solver;

public final class FaceletValidator {
    private FaceletValidator() {}

    public static void validate(String facelets) {
        if (facelets == null || facelets.length() != 54) {
            throw new IllegalArgumentException("Facelets must be exactly 54 chars.");
        }
        int u = 0, r = 0, f = 0, d = 0, l = 0, b = 0;
        for (char c : facelets.toUpperCase().toCharArray()) {
            switch (c) {
                case 'U' -> u++;
                case 'R' -> r++;
                case 'F' -> f++;
                case 'D' -> d++;
                case 'L' -> l++;
                case 'B' -> b++;
                default -> throw new IllegalArgumentException("Invalid facelet char: " + c);
            }
        }
        if (u != 9 || r != 9 || f != 9 || d != 9 || l != 9 || b != 9) {
            throw new IllegalArgumentException("Each face letter U,R,F,D,L,B must appear exactly 9 times.");
        }
    }
}
