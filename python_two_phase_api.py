import json
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

try:
    import kociemba
except Exception:
    kociemba = None

SOLVED = "UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB"


def validate_facelets(facelets: str) -> str | None:
    if not isinstance(facelets, str):
        return "facelets must be a string"
    facelets = facelets.strip().upper()
    if len(facelets) != 54:
        return "facelets must be exactly 54 characters"
    if any(ch not in "URFDLB" for ch in facelets):
        return "facelets must only contain U,R,F,D,L,B"
    for ch in "URFDLB":
        if facelets.count(ch) != 9:
            return f"face {ch} must appear exactly 9 times"
    return None


class Handler(BaseHTTPRequestHandler):
    def _cors(self):
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "POST, GET, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")

    def _json(self, code: int, payload: dict):
        body = json.dumps(payload).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self._cors()
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_OPTIONS(self):
        self.send_response(204)
        self._cors()
        self.end_headers()

    def do_GET(self):
        if self.path == "/health":
            self._json(200, {"status": "ok", "service": "python-two-phase-api"})
            return
        self._json(404, {"error": "Not found"})

    def do_POST(self):
        if self.path != "/solve/two-phase":
            self._json(404, {"error": "Not found"})
            return

        if kociemba is None:
            self._json(500, {"error": "python package 'kociemba' is not installed"})
            return

        try:
            length = int(self.headers.get("Content-Length", "0"))
            raw = self.rfile.read(length).decode("utf-8") if length > 0 else "{}"
            data = json.loads(raw)
            facelets = str(data.get("facelets", "")).strip().upper()
        except Exception as ex:
            self._json(400, {"error": f"invalid JSON: {ex}"})
            return

        validation = validate_facelets(facelets)
        if validation:
            self._json(400, {"error": validation})
            return

        if facelets == SOLVED:
            self._json(200, {
                "algorithm": "two-phase",
                "moves": "",
                "moveCount": 0,
                "elapsedMs": 0,
                "optimal": False
            })
            return

        import time
        start = time.time()
        try:
            moves = kociemba.solve(facelets).strip()
            move_count = len(moves.split()) if moves else 0
            elapsed = int((time.time() - start) * 1000)
            self._json(200, {
                "algorithm": "two-phase",
                "moves": moves,
                "moveCount": move_count,
                "elapsedMs": elapsed,
                "optimal": False
            })
        except Exception as ex:
            self._json(500, {"error": f"two-phase solve failed: {ex}"})


def run(port: int = 5000):
    server = ThreadingHTTPServer(("127.0.0.1", port), Handler)
    print(f"Python Two-Phase API running on http://127.0.0.1:{port}")
    print("Endpoints: GET /health, POST /solve/two-phase")
    server.serve_forever()


if __name__ == "__main__":
    run(5000)
