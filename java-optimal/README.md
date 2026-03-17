# Java Optimal Solver Module

This module is added without modifying your existing frontend (`web/`) or Python GUI flow.

## What is implemented
- `KorfOptimalSolver` IDA* core in Java (`native` mode).
- Interfaces for coordinate conversion, move tables, and pattern databases:
  - `CoordinateCodec`
  - `MoveTables`
  - `PatternDatabases`
- A runnable **God/Optimal bridge mode** that calls installed `RubikOptimal` from Java:
  - `RubikOptimalBridgeSolver`

## Modes
- `--mode bridge` (works now): Uses Python `optimal.solver` for real optimal solves.
- `--mode native`: Uses Java IDA* core and expects full PDB/move-table implementation.

## Build
```bash
cd java-optimal
mvn -q -DskipTests package
```

## Run (bridge mode)
```bash
java -jar target/java-optimal-1.0.0.jar \
  --mode bridge \
  --python pypy3 \
  --facelets UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB
```

## Run (native mode skeleton)
```bash
java -jar target/java-optimal-1.0.0.jar \
  --mode native \
  --facelets UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB
```

## Notes
- Full native Korf requires implementing and loading large precomputed data:
  - coordinate conversion (facelets -> corner/edge indices)
  - move tables
  - corner/edge pattern databases
- Existing frontend remains unchanged.
