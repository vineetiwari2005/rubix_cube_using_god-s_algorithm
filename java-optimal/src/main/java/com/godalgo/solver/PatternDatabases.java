package com.godalgo.solver;

public interface PatternDatabases {
    int cornerHeuristic(int cornerIdx);
    int edgeAHeuristic(int edgeAIdx);
    int edgeBHeuristic(int edgeBIdx);
}
