"""Tempo, beat grid and (optionally) the strongest section of a song.
usage: beats.py <song.mp3> <start seconds | best> <length seconds> <out.json>"""
import json, os, subprocess, sys
import numpy as np

FF = r"C:\Users\tlhog\AppData\Local\Microsoft\WinGet\Packages\Gyan.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe\ffmpeg-9.1-full_build\bin\ffmpeg.exe"
song, start_arg, length, out = sys.argv[1], sys.argv[2], float(sys.argv[3]), sys.argv[4]
sr = 11025
raw = subprocess.run([FF, "-v", "error", "-i", song, "-ac", "1", "-ar", str(sr), "-f", "s16le", "-"], capture_output=True).stdout
x = np.frombuffer(raw, dtype=np.int16).astype(np.float32) / 32768
total = len(x) / sr

hop, win = 256, 1024
n = (len(x) - win) // hop
idx = np.arange(win)[None, :] + hop * np.arange(n)[:, None]
spec = np.abs(np.fft.rfft(x[idx] * np.hanning(win), axis=1))
flux = np.maximum(0, np.diff(np.log1p(spec * 10), axis=0)).sum(axis=1)
flux = (flux - flux.mean()) / (flux.std() + 1e-9)
fps = sr / hop

# loudness per second
sec = int(total)
rms = np.sqrt((x[: sec * sr].reshape(sec, sr) ** 2).mean(axis=1))
onset_per_sec = np.array([flux[int(i * fps):int((i + 1) * fps)].clip(0).mean() for i in range(sec)])

# tempo: autocorrelation of the onset curve, 60-180 bpm (FFT based, fast)
f = flux - flux.mean()
F = np.fft.rfft(f, 2 * len(f))
ac = np.fft.irfft(F * np.conj(F))[: len(f)]
lags = np.arange(len(ac)); bpm_l = 60 * fps / np.maximum(lags, 1)
mask = (bpm_l >= 60) & (bpm_l <= 180)
period = lags[mask][np.argmax(ac[mask])] / fps

def comb(p, ph, a, b):
    t = np.arange(a + ph, b, p)
    return flux[np.clip((t * fps).astype(int), 0, len(flux) - 1)].mean()

if start_arg == "best":
    # the strongest stretch: highest mix of loudness and beat strength over the video length (or the whole song)
    L = int(min(length, sec))
    score = 0.6 * rms / rms.max() + 0.4 * onset_per_sec / (onset_per_sec.max() + 1e-9)
    win_scores = np.convolve(score, np.ones(L) / L, "valid")
    # prefer windows that start a little before a jump in loudness (a section start)
    start = int(np.argmax(win_scores))
    reason = "highest average loudness and beat strength"
else:
    start = float(start_arg); reason = "chosen by the owner"

a, b = start, min(total, start + length)
bestp, bestph, bests = period, 0.0, -9
for p in np.linspace(period * 0.97, period * 1.03, 121):
    for ph in np.linspace(0, p, 64, endpoint=False):
        s = comb(p, ph, a, b)
        if s > bests: bests, bestp, bestph = s, p, ph
# downbeat: of the 4 beat positions in a bar, the one with the strongest onsets
bar_scores = [comb(bestp * 4, bestph + k * bestp, a, b) for k in range(4)]
down = bestph + int(np.argmax(bar_scores)) * bestp
res = {"song": song, "start": a, "available": b - a, "bpm": 60 / bestp, "beat": bestp, "first_beat": bestph,
       "first_downbeat": down % (4 * bestp), "reason": reason, "total": total,
       "loudness_by_10s": [round(float(rms[i:i + 10].mean()), 3) for i in range(0, sec, 10)]}
json.dump(res, open(out, "w"), indent=1)
print(json.dumps({k: (round(v, 3) if isinstance(v, float) else v) for k, v in res.items() if k != "song"}))
