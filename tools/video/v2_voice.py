"""Reads v2_narration.json aloud with Microsoft's neural voice (edge-tts), one WAV per line (48 kHz mono), and their lengths.
usage: v2_voice.py [voice] [rate] [out folder]   defaults: en-ZA-LeahNeural, +25%, v2_voice
(the owner asked for a faster voice, 29 Nov: +25% is the main cut, +50% the one to compare)"""
import asyncio, json, os, subprocess, sys
import edge_tts
V = os.path.dirname(os.path.abspath(__file__))
FF = r"C:\Users\tlhog\AppData\Local\Microsoft\WinGet\Packages\Gyan.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe\ffmpeg-9.1-full_build\bin\ffmpeg.exe"
VOICE = sys.argv[1] if len(sys.argv) > 1 else "en-ZA-LeahNeural"
RATE = sys.argv[2] if len(sys.argv) > 2 else "+25%"
OUT = os.path.join(V, sys.argv[3] if len(sys.argv) > 3 else "v2_voice"); os.makedirs(OUT, exist_ok=True)
lines = json.load(open(os.path.join(V, "v2_narration.json"), encoding="utf-8"))
durs = {}
async def main():
    for l in lines:
        mp3 = os.path.join(OUT, f"{l['id']}.mp3"); wav = os.path.join(OUT, f"{l['id']}.wav")
        await edge_tts.Communicate(l["text"], VOICE, rate=RATE).save(mp3)
        # 48 kHz mono, with the leading/trailing silence trimmed so timing is exact
        subprocess.run([FF, "-v", "error", "-y", "-i", mp3, "-af",
                        "silenceremove=start_periods=1:start_threshold=-50dB,areverse,silenceremove=start_periods=1:start_threshold=-50dB,areverse",
                        "-ac", "1", "-ar", "48000", wav], check=True)
        import wave
        w = wave.open(wav); durs[str(l["id"])] = w.getnframes() / 48000; w.close()
        print(l["id"], f"{durs[str(l['id'])]:.1f}s")
asyncio.run(main())
json.dump(durs, open(os.path.join(OUT, "durations.json"), "w"), indent=1)
print(f"total speech {sum(durs.values()):.0f}s")
