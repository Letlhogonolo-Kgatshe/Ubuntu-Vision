"""Translate FLORES-200 devtest sentences with an NLLB pack exactly the way the app does
(Translator.runNllb + Seq2SeqModel: sentence split, [src] + ids + </s>, decoder starts </s> [tgt], greedy,
bans <s>/<pad>/<unk>), across all 72 directions between the 9 languages. Writes results/<name>.json.

  python evaluate.py orig .            # the shipped pack (orig_*.onnx)
  python evaluate.py latin out/latin
  python evaluate.py corpus out/corpus
  python evaluate.py compare orig latin corpus
"""
import json, re, sys, time
from pathlib import Path
import numpy as np

HERE = Path(__file__).parent
LANGS = ["eng_Latn", "afr_Latn", "zul_Latn", "xho_Latn", "nso_Latn", "sot_Latn", "tsn_Latn", "ssw_Latn", "tso_Latn"]
PER_DIRECTION = 2
SPLIT = re.compile(r"(?<=[.!?;:])\s+|\n+")


def flores():
    return {l: (HERE / f"data/flores200_dataset/devtest/{l}.devtest").read_text(encoding="utf-8").splitlines() for l in LANGS}


def jobs():
    out, k = [], 0
    for s in LANGS:
        for t in LANGS:
            if s == t: continue
            for j in range(PER_DIRECTION):
                out.append((s, t, (k * 7 + j * 131) % 1012));
            k += 1
    return out


def run(name, d):
    import onnxruntime as ort
    from tokenizers import Tokenizer
    d = Path(d)
    pre = "orig_" if (d / "orig_encoder_model_quantized.onnx").exists() else ""
    opts = ort.SessionOptions(); opts.intra_op_num_threads = 0  # all cores
    enc = ort.InferenceSession(str(d / f"{pre}encoder_model_quantized.onnx"), opts)
    dec = ort.InferenceSession(str(d / f"{pre}decoder_model_quantized.onnx"), opts)
    tk = Tokenizer.from_file(str(d / f"{pre}tokenizer.json"))
    tid = tk.token_to_id
    data = flores()
    res, t0 = [], time.time()
    for n, (s, t, i) in enumerate(jobs()):
        src = data[s][i]
        pieces = []
        for sent in [x.strip() for x in SPLIT.split(src) if x.strip()]:
            ids = tk.encode(sent, add_special_tokens=False).ids
            x = np.array([[tid(s)] + ids + [2]], dtype=np.int64); m = np.ones_like(x)
            h = enc.run(None, {"input_ids": x, "attention_mask": m})[0]
            outp = [2, tid(t)]
            for _ in range(min(len(ids) * 2 + 16, 200)):
                logits = dec.run(["logits"], {"input_ids": np.array([outp], dtype=np.int64),
                                              "encoder_hidden_states": h, "encoder_attention_mask": m})[0][0, -1]
                logits[[0, 1, 3]] = -1e9
                nxt = int(logits.argmax())
                if nxt == 2: break
                outp.append(nxt)
            pieces.append(tk.decode(outp[2:], skip_special_tokens=True))
        res.append({"src_lang": s, "tgt_lang": t, "idx": i, "source": src, "output": " ".join(pieces)})
        if n % 24 == 0:
            print(f"{name}: {n}/{len(jobs())} ({time.time() - t0:.0f}s)", flush=True)
    (HERE / "results").mkdir(exist_ok=True)
    json.dump(res, open(HERE / f"results/{name}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print(f"{name}: done in {time.time() - t0:.0f}s")


def chrf(hyp, ref, n=6, beta=2):
    """chrF (character n-gram F-score, 0-100), the usual MT similarity measure."""
    import collections
    def grams(s, k):
        s = s.replace(" ", "")
        return collections.Counter(s[i:i + k] for i in range(len(s) - k + 1))
    ps, rs = [], []
    for k in range(1, n + 1):
        h, r = grams(hyp, k), grams(ref, k)
        if not h or not r: continue
        ov = sum((h & r).values())
        ps.append(ov / sum(h.values())); rs.append(ov / sum(r.values()))
    if not ps: return 100.0 if hyp == ref else 0.0
    p, r = sum(ps) / len(ps), sum(rs) / len(rs)
    return 0.0 if p + r == 0 else 100 * (1 + beta ** 2) * p * r / (beta ** 2 * p + r)


def compare(base, *others):
    b = json.load(open(HERE / f"results/{base}.json", encoding="utf-8"))
    for o in others:
        r = json.load(open(HERE / f"results/{o}.json", encoding="utf-8"))
        same = sum(x["output"] == y["output"] for x, y in zip(b, r))
        scores = [chrf(y["output"], x["output"]) for x, y in zip(b, r)]
        print(f"{o} vs {base}: identical {same}/{len(b)} ({100 * same / len(b):.1f}%), "
              f"mean chrF similarity {sum(scores) / len(scores):.2f}, min {min(scores):.1f}")
        diffs = [(sc, x, y) for sc, x, y in zip(scores, b, r) if x["output"] != y["output"]]
        json.dump([{"chrF": round(sc, 1), "dir": f'{x["src_lang"]}>{x["tgt_lang"]}', "source": x["source"],
                    base: x["output"], o: y["output"]} for sc, x, y in sorted(diffs, key=lambda z: z[0])],
                  open(HERE / f"results/diff_{o}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)


if __name__ == "__main__":
    if sys.argv[1] == "compare": compare(*sys.argv[2:])
    else: run(sys.argv[1], sys.argv[2])
