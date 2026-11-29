"""Beat tracking for a whole song (dynamic programming, after Ellis 2007) plus downbeats and section loudness.
usage: beatmap.py <song> <out.json>"""
import json, subprocess, sys
import numpy as np
FF = r"C:\Users\tlhog\AppData\Local\Microsoft\WinGet\Packages\Gyan.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe\ffmpeg-9.1-full_build\bin\ffmpeg.exe"
song, out = sys.argv[1], sys.argv[2]
sr = 11025
x = np.frombuffer(subprocess.run([FF, "-v", "error", "-i", song, "-ac", "1", "-ar", str(sr), "-f", "s16le", "-"], capture_output=True).stdout, dtype=np.int16).astype(np.float32) / 32768
hop, win = 128, 1024
fps = sr / hop
n = (len(x) - win) // hop
spec = np.empty((n, win // 2 + 1), dtype=np.float32)
han = np.hanning(win).astype(np.float32)
for s in range(0, n, 4096):
    e = min(n, s + 4096)
    idx = np.arange(win)[None, :] + hop * np.arange(s, e)[:, None]
    spec[s:e] = np.abs(np.fft.rfft(x[idx] * han, axis=1))
L = np.log1p(spec * 20)
onset = np.maximum(0, np.diff(L, axis=0)).sum(axis=1)
lowb = int(160 / (sr / win))
kick = np.maximum(0, np.diff(L[:, :lowb], axis=0)).sum(axis=1)
onset = onset - np.convolve(onset, np.ones(int(fps)) / int(fps), "same")   # remove slow trends
onset = np.maximum(onset, 0); onset /= onset.std() + 1e-9

# global tempo near the earlier estimate (60-130 bpm), from the autocorrelation
f = onset - onset.mean(); F = np.fft.rfft(f, 2 * len(f)); ac = np.fft.irfft(F * np.conj(F))[: len(f)]
lags = np.arange(len(ac)); bpm = 60 * fps / np.maximum(lags, 1)
m = (bpm >= 55) & (bpm <= 130)
period = lags[m][np.argmax(ac[m])]

# dynamic programming beat tracker
alpha = 120.0
score = onset.copy(); back = np.full(len(onset), -1)
lo, hi = int(period * 0.6), int(period * 1.6)
offs = np.arange(lo, hi + 1)
pen = -alpha * np.log(offs / period) ** 2
for t in range(hi, len(onset)):
    cand = score[t - offs] + pen
    k = np.argmax(cand); score[t] = onset[t] + cand[k]; back[t] = t - offs[k]
t = int(np.argmax(score[-hi:]) + len(score) - hi)
beats = []
while t >= 0:
    beats.append(t)
    t = back[t]
beats = np.array(beats[::-1]) / fps
# downbeat phase: which of every 4th beat has the strongest kick
bi = (beats * fps).astype(int).clip(0, len(kick) - 1)
phase = int(np.argmax([kick[bi[p::4]].mean() for p in range(4)]))
downbeats = beats[phase::4]
sec = int(len(x) / sr)
rms = np.sqrt((x[: sec * sr].reshape(sec, sr) ** 2).mean(axis=1))
res = {"song": song, "total": len(x) / sr, "bpm": 60 * fps / period, "beats": [round(float(b), 4) for b in beats],
       "downbeats": [round(float(b), 4) for b in downbeats], "rms": [round(float(r), 4) for r in rms]}
json.dump(res, open(out, "w"))
ib = np.diff(beats)
print(f"{len(beats)} beats, {len(downbeats)} bars, bpm {res['bpm']:.1f}, beat gap {ib.mean():.3f}±{ib.std():.3f}s, first downbeat {downbeats[0]:.2f}s, last {downbeats[-1]:.1f}s of {res['total']:.1f}s")
print("loudness per 20 s:", " ".join(f"{rms[i:i+20].mean():.2f}" for i in range(0, sec, 20)))
