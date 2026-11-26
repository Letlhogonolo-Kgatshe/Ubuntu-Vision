"""Render each design-canvas board (.dc.html) to a 390x844 PNG with headless Edge.

Usage: python render_boards.py <boards_dir> <runtime_js> <out_dir> [board ...]
Boards are served from a temporary copy (with the runtime as support.js) on localhost. Each render uses its
own throwaway Edge profile, and only the process this script started is ended if it hangs.
"""
import functools, http.server, shutil, subprocess, sys, tempfile, threading
from pathlib import Path

EDGE = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
PORT = 8766

boards_dir, runtime, out_dir = Path(sys.argv[1]), Path(sys.argv[2]), Path(sys.argv[3])
names = sys.argv[4:] or sorted(p.name for p in boards_dir.glob("*.dc.html"))

site = Path(tempfile.mkdtemp(prefix="boards_"))
for p in boards_dir.glob("*.dc.html"):
    shutil.copy(p, site / p.name)
shutil.copy(runtime, site / "support.js")


class Quiet(http.server.SimpleHTTPRequestHandler):
    def log_message(self, *args):
        pass


server = http.server.ThreadingHTTPServer(("127.0.0.1", PORT), functools.partial(Quiet, directory=str(site)))
threading.Thread(target=server.serve_forever, daemon=True).start()

out_dir.mkdir(parents=True, exist_ok=True)
for name in names:
    target = out_dir / (name.replace(".dc.html", "") + ".png")
    profile = tempfile.mkdtemp(prefix="edge_")
    proc = subprocess.Popen([
        EDGE, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=2",
        "--no-first-run", "--no-default-browser-check", f"--user-data-dir={profile}",
        "--window-size=390,844", "--virtual-time-budget=8000",
        f"--screenshot={target}", f"http://127.0.0.1:{PORT}/{name}",
    ], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    try:
        proc.wait(timeout=60)
    except subprocess.TimeoutExpired:
        # End only this render's own process tree, never other Edge windows.
        subprocess.run(["taskkill", "/PID", str(proc.pid), "/T", "/F"], capture_output=True)
    print(name, "->", target.name, "ok" if target.exists() else "MISSING", flush=True)
server.shutdown()
