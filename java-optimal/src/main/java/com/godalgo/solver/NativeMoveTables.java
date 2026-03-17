package com.godalgo.solver;

public class NativeMoveTables implements MoveTables {
    @Override
    public int nextCorner(int cornerIdx, int move) {
        throw new UnsupportedOperationException("Load/generated corner move table required.");
    }

    @Override
    public int nextEdgeA(int edgeAIdx, int move) {
        throw new UnsupportedOperationException("Load/generated edgeA move table required.");
    }

    @Override
    public int nextEdgeB(int edgeBIdx, int move) {
        throw new UnsupportedOperationException("Load/generated edgeB move table required.");
    }
}
