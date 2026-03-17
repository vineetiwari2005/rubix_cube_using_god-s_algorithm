package com.godalgo.solver;

public interface MoveTables {
    int nextCorner(int cornerIdx, int move);
    int nextEdgeA(int edgeAIdx, int move);
    int nextEdgeB(int edgeBIdx, int move);
}
