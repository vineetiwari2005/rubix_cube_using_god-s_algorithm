package com.godalgo.solver;

public record SolveResult(String algorithmName, String moves, int moveCount, long elapsedMs, boolean optimal) {}
