package com.godalgo.solver;

import java.util.Arrays;

public class KorfOptimalSolver {
    private static final int[] ALL_MOVES = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17};
    private static final String[] MOVE_STRINGS = {
            "U", "U2", "U'", "D", "D2", "D'", "R", "R2", "R'", "L", "L2", "L'", "F", "F2", "F'", "B", "B2", "B'"
    };

    private final CoordinateCodec coordinateCodec;
    private final MoveTables moveTables;
    private final PatternDatabases pdb;
    private final int maxDepth;
    private final int[] solutionMoves;

    public KorfOptimalSolver(CoordinateCodec coordinateCodec, MoveTables moveTables, PatternDatabases pdb) {
        this(coordinateCodec, moveTables, pdb, 20);
    }

    public KorfOptimalSolver(CoordinateCodec coordinateCodec, MoveTables moveTables, PatternDatabases pdb, int maxDepth) {
        this.coordinateCodec = coordinateCodec;
        this.moveTables = moveTables;
        this.pdb = pdb;
        this.maxDepth = maxDepth;
        this.solutionMoves = new int[maxDepth + 1];
    }

    public SolveResult solve(String scrambleFacelets) {
        long start = System.currentTimeMillis();
        CubeState initial = coordinateCodec.faceletsToCoordinates(scrambleFacelets);

        for (int depthLimit = 0; depthLimit <= maxDepth; depthLimit++) {
            Arrays.fill(solutionMoves, -1);
            if (dfs(initial, depthLimit, 18, 0)) {
                long end = System.currentTimeMillis();
                String moves = formatSolution(depthLimit);
                int moveCount = moves.isBlank() ? 0 : moves.split("\\s+").length;
                return new SolveResult("Korf IDA* (Native)", moves, moveCount, end - start, true);
            }
        }

        long end = System.currentTimeMillis();
        return new SolveResult("Korf IDA* (Native)", "", -1, end - start, false);
    }

    private boolean dfs(CubeState current, int movesRemaining, int lastMove, int depth) {
        int h = getHeuristic(current);
        if (h == 0) {
            return true;
        }
        if (h > movesRemaining) {
            return false;
        }

        int currentFace = lastMove / 3;
        for (int move : ALL_MOVES) {
            int moveFace = move / 3;
            if (moveFace == currentFace) {
                continue;
            }
            if ((moveFace == 1 && currentFace == 0)
                    || (moveFace == 3 && currentFace == 2)
                    || (moveFace == 5 && currentFace == 4)) {
                if (moveFace < currentFace) {
                    continue;
                }
            }

            CubeState next = new CubeState(
                    moveTables.nextCorner(current.cornerIdx(), move),
                    moveTables.nextEdgeA(current.edgeAIdx(), move),
                    moveTables.nextEdgeB(current.edgeBIdx(), move)
            );

            if (dfs(next, movesRemaining - 1, move, depth + 1)) {
                solutionMoves[depth] = move;
                return true;
            }
        }
        return false;
    }

    private int getHeuristic(CubeState state) {
        int hCorner = pdb.cornerHeuristic(state.cornerIdx());
        int hEdgeA = pdb.edgeAHeuristic(state.edgeAIdx());
        int hEdgeB = pdb.edgeBHeuristic(state.edgeBIdx());
        return Math.max(hCorner, Math.max(hEdgeA, hEdgeB));
    }

    private String formatSolution(int depth) {
        if (depth == 0) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < depth; i++) {
            if (solutionMoves[i] < 0) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(MOVE_STRINGS[solutionMoves[i]]);
        }
        return out.toString();
    }
}
