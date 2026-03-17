package com.godalgo.solver;

public class NativePatternDatabases implements PatternDatabases {
    @Override
    public int cornerHeuristic(int cornerIdx) {
        throw new UnsupportedOperationException("Load/generated corner PDB required.");
    }

    @Override
    public int edgeAHeuristic(int edgeAIdx) {
        throw new UnsupportedOperationException("Load/generated edgeA PDB required.");
    }

    @Override
    public int edgeBHeuristic(int edgeBIdx) {
        throw new UnsupportedOperationException("Load/generated edgeB PDB required.");
    }
}
