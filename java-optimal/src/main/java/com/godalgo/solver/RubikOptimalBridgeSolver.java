package com.godalgo.solver;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class RubikOptimalBridgeSolver {
    private final String pythonCmd;

    public RubikOptimalBridgeSolver(String pythonCmd) {
        this.pythonCmd = pythonCmd;
    }

    public SolveResult solve(String facelets) {
        FaceletValidator.validate(facelets);
        if (isSolved(facelets)) {
            return new SolveResult("God's Algorithm (RubikOptimal Bridge)", "", 0, 0L, true);
        }

        String script = "import optimal.solver as sv;" +
                "s=sv.solve('" + facelets + "');" +
                "print(s)";

        long start = System.currentTimeMillis();
        ProcessBuilder pb = new ProcessBuilder(pythonCmd, "-c", script);
        pb.redirectErrorStream(true);

        try {
            Process process = pb.start();
            String output;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                List<String> lines = new ArrayList<>();
                String line;
                while ((line = reader.readLine()) != null) {
                    lines.add(line);
                }
                output = String.join("\n", lines).trim();
            }
            int exit = process.waitFor();
            long end = System.currentTimeMillis();

            if (exit != 0) {
                throw new RuntimeException("RubikOptimal process failed with exit=" + exit + " output=\n" + output);
            }

            String clean = parseMoveSequence(output);
            int moves = clean.isBlank() ? 0 : clean.split("\\s+").length;
            return new SolveResult("God's Algorithm (RubikOptimal Bridge)", clean, moves, end - start, true);
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Failed to execute RubikOptimal bridge", e);
        }
    }

    private static String parseMoveSequence(String output) {
        String[] lines = output.split("\\n");
        for (int i = lines.length - 1; i >= 0; i--) {
            String candidate = lines[i].trim();
            if (candidate.contains("(") && candidate.contains("f")) {
                int idx = candidate.indexOf('(');
                return candidate.substring(0, idx).trim().replace("3", "'");
            }
            if (candidate.matches("[URFDLB123'\\s]+")) {
                return candidate.trim().replace("3", "'");
            }
        }
        return "";
    }

    private static boolean isSolved(String facelets) {
        return "UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB".equals(facelets);
    }
}
