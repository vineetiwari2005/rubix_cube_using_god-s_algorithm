import React, { useMemo, useRef, useState } from "https://esm.sh/react@18.3.1";
import { createRoot } from "https://esm.sh/react-dom@18.3.1/client";
import Cube from "https://esm.sh/cubejs@1.3.2";

const SOLVED = "UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB";
const TWO_PHASE_API = "http://127.0.0.1:5000/solve/two-phase";
const GOD_API = "http://127.0.0.1:8080/solve/god";
const REQUEST_TIMEOUT_MS = 30000;

function normalizeFacelets(value) {
  return value.toUpperCase().replace(/\s+/g, "");
}

function validateFacelets(facelets) {
  if (facelets.length !== 54) {
    return "Input must be exactly 54 characters.";
  }
  if (!/^[URFDLB]+$/.test(facelets)) {
    return "Use only letters U, R, F, D, L, B.";
  }
  const counts = { U: 0, R: 0, F: 0, D: 0, L: 0, B: 0 };
  for (const ch of facelets) counts[ch] += 1;
  for (const key of Object.keys(counts)) {
    if (counts[key] !== 9) {
      return `Face ${key} must appear exactly 9 times.`;
    }
  }
  return "";
}

function invertAlg(alg) {
  const tokens = alg.trim().split(/\s+/).filter(Boolean);
  const inverted = tokens.reverse().map((token) => {
    if (token.endsWith("2")) return token;
    if (token.endsWith("'")) return token.slice(0, -1);
    return `${token}'`;
  });
  return inverted.join(" ");
}

function App() {
  const [faceletsInput, setFaceletsInput] = useState(SOLVED);
  const [selectedSimulationAlgo, setSelectedSimulationAlgo] = useState("kociemba");
  const [solution, setSolution] = useState("");
  const [simulationAlg, setSimulationAlg] = useState("");
  const [algoResults, setAlgoResults] = useState({
    kociemba: { moves: null, solution: "", label: "Kociemba Two-Phase" },
    gods: { moves: null, solution: "", label: "God's Algorithm (Optimal Solve / Korf's Algorithm)" }
  });
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [playerKey, setPlayerKey] = useState(0);
  const [setupAlg, setSetupAlg] = useState("");
  const playerRef = useRef(null);

  const normalized = useMemo(() => normalizeFacelets(faceletsInput), [faceletsInput]);

  async function solveViaApi(endpoint, facelets, timeoutMs = REQUEST_TIMEOUT_MS) {
    const controller = new AbortController();
    let timer = null;
    if (Number.isFinite(timeoutMs) && timeoutMs > 0) {
      timer = setTimeout(() => controller.abort(), timeoutMs);
    }
    const response = await fetch(endpoint, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ facelets }),
      signal: controller.signal
    });
    if (timer) clearTimeout(timer);
    let payload = {};
    try {
      payload = await response.json();
    } catch {
      payload = {};
    }
    if (!response.ok) {
      throw new Error(payload.error || `Request failed (${response.status})`);
    }
    return payload;
  }

  function getMoveCount(alg) {
    if (!alg || !alg.trim()) return 0;
    return alg.trim().split(/\s+/).filter(Boolean).length;
  }

  function setViewerFromSolution(solutionToSolved, shouldAutoPlay = false) {
    const setup = invertAlg(solutionToSolved);
    setSetupAlg(setup);
    setSimulationAlg(solutionToSolved);
    setPlayerKey((value) => value + 1);
    if (shouldAutoPlay) {
      setTimeout(() => {
        const player = playerRef.current;
        if (player) player.play();
      }, 180);
    }
  }

  function applyInputToViewer(solutionToSolved) {
    const setup = invertAlg(solutionToSolved);
    setSetupAlg(setup);
    setSimulationAlg("");
    setPlayerKey((value) => value + 1);
  }

  function loadInputIn3D() {
    setError("");
    setMessage("");

    const validation = validateFacelets(normalized);
    if (validation) {
      setError(validation);
      return;
    }

    try {
      setLoading(true);
      setMessage("Loading input state into 3D viewer...");
      let solutionToSolved = "";
      if (normalized !== SOLVED) {
        Cube.initSolver();
        const cube = Cube.fromString(normalized);
        solutionToSolved = cube.solve().replace(/\s+/g, " ").trim();
      }
      applyInputToViewer(solutionToSolved);
      setSolution("");
      setMessage("Input cube loaded in 3D. Now click Run Algo to solve and simulate.");
    } catch (viewerError) {
      setError(`Could not load input state: ${viewerError?.message || String(viewerError)}`);
    } finally {
      setLoading(false);
    }
  }

  async function solveCube() {
    setError("");
    setMessage("");
    setSolution("");

    const validation = validateFacelets(normalized);
    if (validation) {
      setError(validation);
      return;
    }

    try {
      setLoading(true);
      setMessage("Running selected algorithms...");

      if (normalized === SOLVED) {
        const solvedResults = {
          kociemba: { moves: 0, solution: "", label: "Kociemba Two-Phase" },
          gods: {
            moves: 0,
            solution: "",
            label: "God's Algorithm (Optimal Solve / Korf's Algorithm)"
          }
        };
        setAlgoResults(solvedResults);
        setSolution("Already solved (0 moves)");
        setSetupAlg("");
        setSimulationAlg("");
        setPlayerKey((value) => value + 1);
        setMessage("Cube is already solved. Both algorithms return 0 moves.");
        return;
      }

      const selectedEndpoint = selectedSimulationAlgo === "kociemba" ? TWO_PHASE_API : GOD_API;
      const secondaryEndpoint = selectedSimulationAlgo === "kociemba" ? GOD_API : TWO_PHASE_API;
      const selectedTimeout = selectedSimulationAlgo === "gods" ? 0 : REQUEST_TIMEOUT_MS;
      const selectedPayload = await solveViaApi(selectedEndpoint, normalized, selectedTimeout);

      const selectedSolution = (selectedPayload.moves || "").trim();
      const selectedMoves = Number.isInteger(selectedPayload.moveCount)
        ? selectedPayload.moveCount
        : getMoveCount(selectedSolution);

      const firstResults = {
        kociemba: { moves: null, solution: "", label: "Kociemba Two-Phase" },
        gods: { moves: null, solution: "", label: "God's Algorithm (Optimal Solve / Korf's Algorithm)" }
      };
      firstResults[selectedSimulationAlgo] = {
        moves: selectedMoves,
        solution: selectedSolution,
        label: selectedSimulationAlgo === "kociemba"
          ? "Kociemba Two-Phase"
          : "God's Algorithm (Optimal Solve / Korf's Algorithm)"
      };

      setAlgoResults(firstResults);
      const picked = firstResults[selectedSimulationAlgo] || firstResults.kociemba;
      if (!picked || picked.moves === null) {
        throw new Error(selectedSimulationAlgo === "gods"
          ? "God API failed. Check Java server and RubikOptimal installation."
          : "Two-phase API failed. Check Python server and kociemba installation.");
      }
      setSolution(picked.solution || "Already solved (0 moves)");
      setViewerFromSolution(picked.solution, true);
      setMessage("Selected algorithm solved. Fetching other algorithm in background...");

      solveViaApi(secondaryEndpoint, normalized, REQUEST_TIMEOUT_MS)
        .then((secondaryPayload) => {
          const secondaryAlgo = selectedSimulationAlgo === "kociemba" ? "gods" : "kociemba";
          const secondarySolution = (secondaryPayload.moves || "").trim();
          const secondaryMoves = Number.isInteger(secondaryPayload.moveCount)
            ? secondaryPayload.moveCount
            : getMoveCount(secondarySolution);

          setAlgoResults((prev) => ({
            ...prev,
            [secondaryAlgo]: {
              moves: secondaryMoves,
              solution: secondarySolution,
              label: secondaryAlgo === "kociemba"
                ? "Kociemba Two-Phase"
                : "God's Algorithm (Optimal Solve / Korf's Algorithm)"
            }
          }));
          setMessage("Solved selected algorithm and loaded both move counts.");
        })
        .catch(() => {
          setMessage("Selected algorithm solved. Other algorithm is unavailable or still computing.");
        });
    } catch (solveError) {
      const timeoutHint = solveError?.name === "AbortError" ? " (request timed out)" : "";
      setError(`Solve failed${timeoutHint}: ${solveError?.message || String(solveError)}`);
    } finally {
      setLoading(false);
    }
  }

  function loadSolvedExample() {
    setFaceletsInput(SOLVED);
    setError("");
    setSolution("");
    setSimulationAlg("");
    setSetupAlg("");
    setAlgoResults({
      kociemba: { moves: null, solution: "", label: "Kociemba Two-Phase" },
      gods: { moves: null, solution: "", label: "God's Algorithm (Optimal Solve / Korf's Algorithm)" }
    });
    setPlayerKey((value) => value + 1);
    setMessage("Loaded solved cube string format.");
  }

  function runSelectedSimulation() {
    const picked = algoResults[selectedSimulationAlgo];
    if (!picked) return;
    setSolution(picked.solution || "Already solved (0 moves)");
    setViewerFromSolution(picked.solution, true);
  }

  function playSimulation() {
    const player = playerRef.current;
    if (!player || !simulationAlg) return;
    player.play();
  }

  return (
    React.createElement("div", { className: "app" },
      React.createElement("h1", null, "Rubik's Cube Solver Web"),
      React.createElement("p", { className: "sub" }, "Input a 54-character facelet string, compute solution, and simulate it in 3D."),
      React.createElement("div", { className: "grid" },
        React.createElement("section", { className: "card" },
          React.createElement("label", null, "Cube Input (54 chars, U R F D L B)"),
          React.createElement("textarea", {
            value: faceletsInput,
            onChange: (e) => setFaceletsInput(e.target.value),
            placeholder: SOLVED
          }),
          React.createElement("label", null, "Algorithm"),
          React.createElement("select", {
            value: selectedSimulationAlgo,
            onChange: (e) => setSelectedSimulationAlgo(e.target.value)
          },
            React.createElement("option", { value: "kociemba" }, "Kociemba Two-Phase (short solutions, typically <= 23 moves)"),
            React.createElement("option", { value: "gods" }, "God's Algorithm (Optimal Solve / Korf's Algorithm)"),
          ),
          React.createElement("div", { className: "row" },
            React.createElement("button", { onClick: loadInputIn3D, disabled: loading }, loading ? "Loading..." : "Load Input In 3D"),
            React.createElement("button", { onClick: solveCube, disabled: loading }, loading ? "Solving..." : "Run Algo"),
            React.createElement("button", { onClick: runSelectedSimulation, disabled: loading || algoResults.kociemba.moves === null }, "Simulate Selected Algo"),
            React.createElement("button", { onClick: loadSolvedExample, disabled: loading }, "Load Example")
          ),
          React.createElement("p", { className: "helper" }, "Expected format example: UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB"),
          React.createElement("p", { className: "helper" }, `Kociemba moves: ${algoResults.kociemba.moves ?? "-"} | God's moves: ${algoResults.gods.moves ?? "-"}`),
          message && React.createElement("p", { className: "success" }, message),
          error && React.createElement("p", { className: "error" }, error),
          React.createElement("label", null, "Calculated Solution"),
          React.createElement("div", { className: "solution" }, solution || "No solution yet")
        ),
        React.createElement("section", { className: "card" },
          React.createElement("label", null, "3D Simulation"),
          React.createElement("twisty-player", {
            key: playerKey,
            ref: playerRef,
            puzzle: "3x3x3",
            "visualization": "3D",
            "control-panel": "bottom-row",
            "experimental-setup-alg": setupAlg,
            alg: simulationAlg,
            "background": "none"
          }),
          React.createElement("div", { className: "row" },
            React.createElement("button", { onClick: playSimulation, disabled: !simulationAlg }, "Play Simulation")
          ),
          React.createElement("p", { className: "helper" }, "The viewer starts from your input state and animates the computed algorithm.")
        )
      )
    )
  );
}

createRoot(document.getElementById("root")).render(React.createElement(App));
