"""Owner's own messages across every session of the project, oldest first, de-duplicated."""
import glob, json, os, re
D = r"C:\Users\tlhog\.claude\projects\C--Users-tlhog-AppData-Local-Claude-Data-claude-pzs8sxrjxfjjc-scratch-workspaces-9fe8c854-05fe-4030-a523-d1ffb484f925-fc17127c-d3ec-41a5-a1b2-a60526c1795c-scratch-2026-11-25-ebf98a"
seen, rows = set(), []
for f in glob.glob(os.path.join(D, "*.jsonl")):
    with open(f, encoding="utf-8", errors="ignore") as fh:
        for line in fh:
            if '"type":"user"' not in line[:200] and '"type": "user"' not in line[:200]:
                continue
            try: o = json.loads(line)
            except Exception: continue
            if o.get("type") != "user" or o.get("isMeta") or o.get("isCompactSummary"): continue
            c = o.get("message", {}).get("content")
            if isinstance(c, list):
                c = " ".join(p.get("text", "") for p in c if isinstance(p, dict) and p.get("type") == "text")
            if not isinstance(c, str): continue
            t = c.strip()
            if not t or t.startswith("<") or "tool_use_id" in t or t.startswith("This session is being continued") or t.startswith("[Request interrupted"):
                # keep the text that follows a command block, e.g. /loop args
                m = re.search(r"<command-args>(.*?)</command-args>", t, re.S)
                if not m: continue
                t = m.group(1).strip()
                if not t or "check periodically" in t: continue
            t = re.sub(r"<system-reminder>.*?</system-reminder>", "", t, flags=re.S).strip()
            t = re.sub(r"\s+", " ", t)
            key = t[:120].lower()
            if key in seen or len(t) < 6: continue
            seen.add(key); rows.append((o.get("timestamp", ""), t))
rows.sort()
out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "owner_messages.txt")
with open(out, "w", encoding="utf-8") as fh:
    for ts, t in rows: fh.write(f"{ts[:16]} | {t[:400]}\n")
print(len(rows), "messages ->", out)
