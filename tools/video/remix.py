"""Music always audible: a little under Sarah while she speaks, swelling up in every pause. Volume follows her voice track.
usage: remix.py <video in> <video out> [under_db] [gap_db] [voice.wav]   (music level relative to the speech level;
voice.wav defaults to sarah_track.wav, video 2 uses v2_voice_track.wav)"""
import os, subprocess, sys, wave
import numpy as np
V = os.path.dirname(os.path.abspath(__file__))
FF = r"C:\Users\tlhog\AppData\Local\Microsoft\WinGet\Packages\Gyan.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe\ffmpeg-9.1-full_build\bin\ffmpeg.exe"
SONG = r"C:\Users\tlhog\Music\Singles\Behind the Bars (Slow Jam).mp3"
vin, vout = sys.argv[1], sys.argv[2]
UNDER = float(sys.argv[3]) if len(sys.argv) > 3 else -13.0   # music while Sarah speaks, dB below her
GAP = float(sys.argv[4]) if len(sys.argv) > 4 else -5.0      # music in the pauses, dB below her speaking level
sr = 48000
dur = float(subprocess.run([FF.replace("ffmpeg.exe", "ffprobe.exe"), "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", vin], capture_output=True, text=True).stdout)
n = int(dur * sr)
w = wave.open(os.path.join(V, sys.argv[5] if len(sys.argv) > 5 else "sarah_track.wav")); voice = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float32) / 32768
voice = np.pad(voice, (0, max(0, n - len(voice))))[:n] * 1.6
song = np.frombuffer(subprocess.run([FF, "-v", "error", "-i", SONG, "-ac", "2", "-ar", str(sr), "-f", "s16le", "-"], capture_output=True).stdout, dtype=np.int16).astype(np.float32).reshape(-1, 2) / 32768
song = np.pad(song, ((0, max(0, n - len(song))), (0, 0)))[:n]

def rms(x): return float(np.sqrt((x ** 2).mean() + 1e-12))
# where Sarah is speaking: 50 ms blocks, with a short hold so the music doesn't pump between words
blk = sr // 20
env = np.array([np.abs(voice[i:i + blk]).max() for i in range(0, n, blk)])
talk = env > 0.03
hold = 8  # 0.4 s
t2 = talk.copy()
for i in np.where(talk)[0]: t2[i:i + hold] = True; t2[max(0, i - 3):i] = True   # open a little early too
speech_level = rms(voice[np.repeat(talk, blk)[:n]])
song_level = rms(song[song.any(axis=1)])
g_under = speech_level * 10 ** (UNDER / 20) / song_level
g_gap = speech_level * 10 ** (GAP / 20) / song_level
target = np.where(t2, g_under, g_gap).astype(np.float32)
# smooth: about 0.35 s to dip, 0.9 s to swell back
a_down, a_up = 1 - np.exp(-1 / 6), 1 - np.exp(-1 / 9)
g = np.empty_like(target); cur = g_under
for i, tg in enumerate(target):
    cur += (tg - cur) * (a_down if tg < cur else a_up); g[i] = cur
gain = np.interp(np.arange(n), np.arange(len(g)) * blk + blk / 2, g).astype(np.float32)
# fade in 4 s and out 6 s
fade = np.ones(n, dtype=np.float32); fi, fo = 4 * sr, 6 * sr
fade[:fi] = np.linspace(0, 1, fi); fade[-fo:] = np.linspace(1, 0, fo)
music = song * (gain * fade)[:, None]
mix = music + voice[:, None]
peak = np.abs(mix).max()
if peak > 0.97: mix *= 0.97 / peak
pcm = (mix * 32767).astype(np.int16)
tmp = os.path.join(V, "remix.wav")
with wave.open(tmp, "wb") as o:
    o.setnchannels(2); o.setsampwidth(2); o.setframerate(sr); o.writeframes(pcm.tobytes())
# loudness to YouTube's level (-16 LUFS integrated, peaks under -1.5 dB) so the mix plays at a steady, expected volume
r = subprocess.run([FF, "-v", "error", "-y", "-i", vin, "-i", tmp, "-map", "0:v", "-map", "1:a", "-c:v", "copy",
                    "-af", "loudnorm=I=-16:TP=-1.5:LRA=11", "-ar", "48000", "-c:a", "aac", "-aac_coder", "fast", "-b:a", "192k",
                    "-movflags", "+faststart", vout], capture_output=True, text=True)
if r.returncode: raise SystemExit(r.stderr[-1500:])
# report: music level under speech and in the pauses, relative to Sarah
mt = np.repeat(talk, blk)[:n]; mg = np.repeat(~t2, blk)[:n]
db = lambda x: 20 * np.log10(x)
print(f"Sarah speaking {db(speech_level):.1f} dB | music under her {db(rms(music[mt])):.1f} dB ({db(rms(music[mt]) / speech_level):+.1f}) | "
      f"music in pauses {db(rms(music[mg])):.1f} dB ({db(rms(music[mg]) / speech_level):+.1f}) | pauses {100 * mg.mean():.0f}% of the video")
