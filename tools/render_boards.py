"""Render each design-canvas board (.dc.html) to a 390x844 PNG with headless Edge.

Usage:
  python render_boards.py <boards_dir> <runtime_js> <out_dir> [board ...]
                          [--prefix mockup] [--canvas canvas.json] [--names names.json] [--start 1]

Output files follow the naming in docs/mockups/README.md: `NN-<prefix>-<what it shows>.png`, for example
`01-mockup-home-6a-your-day-weather-and-next-up.png`. The description comes from, in order:
  1. `--names`: a JSON object {"Board.dc.html": "home-6A-your-day-weather-and-next-up"} (no number, prefix or .png);
  2. the board's `title` in the canvas index (`canvas.json` in <boards_dir>, or `--canvas`);
  3. the board's file name.
Use `--prefix mockup-dark` / `mockup-light` for the full-app theme folders. Boards are numbered in the
canvas `order` when there is one, else alphabetically, starting at `--start`.

Boards in sub-folders (`colour/Tabs.dc.html`) are supported. They are served from a temporary copy (with the
runtime as support.js in every folder) on localhost. Each render uses its own throwaway Edge profile, and only
the process this script started is ended if it hangs.
"""
import argparse, functools, http.server, json, re, shutil, subprocess, tempfile, threading
from pathlib import Path

EDGE = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
PORT = 8766


def slug(text, lower=True):
    """'Home · 6A: your day (weather)' -> 'home-6a-your-day-weather' (or 'Home-6A-…' with lower=False)."""
    text = text.replace("&", " and ")
    if lower:
        text = text.lower()
    return re.sub(r"[^A-Za-z0-9]+", "-", text).strip("-")


def board_names(boards_dir):
    return sorted(p.relative_to(boards_dir).as_posix() for p in boards_dir.rglob("*.dc.html"))


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("boards_dir", type=Path)
    ap.add_argument("runtime", type=Path)
    ap.add_argument("out_dir", type=Path)
    ap.add_argument("boards", nargs="*", help="board paths relative to boards_dir (default: all)")
    ap.add_argument("--prefix", default="mockup", help="mockup, mockup-dark or mockup-light")
    ap.add_argument("--canvas", type=Path, help="canvas.json (default: <boards_dir>/canvas.json if it exists)")
    ap.add_argument("--names", type=Path, help="JSON file mapping board path to a description")
    ap.add_argument("--start", type=int, default=1, help="number of the first image")
    ap.add_argument("--width", type=int, default=390)
    ap.add_argument("--height", type=int, default=844)
    args = ap.parse_args()

    canvas_file = args.canvas or args.boards_dir / "canvas.json"
    canvas = json.loads(canvas_file.read_text(encoding="utf-8")) if canvas_file.exists() else {}
    titles = {k: v.get("title", "") for k, v in canvas.get("boards", {}).items()}
    overrides = json.loads(args.names.read_text(encoding="utf-8")) if args.names else {}

    available = board_names(args.boards_dir)
    if args.boards:
        names = args.boards
    else:
        order = [b for b in canvas.get("order", []) if b in available]
        names = order + [b for b in available if b not in order]

    site = Path(tempfile.mkdtemp(prefix="boards_"))
    for rel in available:
        dest = site / rel
        dest.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy(args.boards_dir / rel, dest)
        if not (dest.parent / "support.js").exists():
            shutil.copy(args.runtime, dest.parent / "support.js")

    class Quiet(http.server.SimpleHTTPRequestHandler):
        def log_message(self, *a):
            pass

    server = http.server.ThreadingHTTPServer(("127.0.0.1", PORT), functools.partial(Quiet, directory=str(site)))
    threading.Thread(target=server.serve_forever, daemon=True).start()

    args.out_dir.mkdir(parents=True, exist_ok=True)
    used = set()
    for i, name in enumerate(names, start=args.start):
        if name in overrides:  # keep the case given, e.g. "home-6A-…"
            what = slug(overrides[name], lower=False)
        else:
            what = slug(titles.get(name) or Path(name).name.replace(".dc.html", ""))
        stem = f"{i:02d}-{args.prefix}-{what}"
        while stem in used:  # two boards with the same title
            stem += "-2"
        used.add(stem)
        target = args.out_dir / f"{stem}.png"
        profile = tempfile.mkdtemp(prefix="edge_")
        proc = subprocess.Popen([
            EDGE, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=2",
            "--no-first-run", "--no-default-browser-check", f"--user-data-dir={profile}",
            f"--window-size={args.width},{args.height}", "--virtual-time-budget=8000",
            f"--screenshot={target}", f"http://127.0.0.1:{PORT}/{name}",
        ], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        try:
            proc.wait(timeout=60)
        except subprocess.TimeoutExpired:
            # End only this render's own process tree, never other Edge windows.
            subprocess.run(["taskkill", "/PID", str(proc.pid), "/T", "/F"], capture_output=True)
        print(name, "->", target.name, "ok" if target.exists() else "MISSING", flush=True)
    server.shutdown()


if __name__ == "__main__":
    main()
