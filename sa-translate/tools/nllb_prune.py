"""Shrink the NLLB-200 ONNX pack by dropping vocabulary rows the app can't use.

  python prune.py latin  out/latin            # Option 1: keep every Latin-script piece
  python prune.py corpus out/corpus           # Option 2: keep pieces seen in SA-language text (+ merge parents)

Reads orig_encoder_model_quantized.onnx / orig_decoder_model_quantized.onnx / orig_tokenizer.json (the files
the app ships today). The embedding is uint8 with one per-tensor scale, so slicing rows leaves every kept
row bit-identical: for kept tokens, logits are exactly the original ones.
"""
import json, sys, unicodedata, glob
from pathlib import Path
import numpy as np
import onnx
from onnx import numpy_helper

HERE = Path(__file__).parent
OUR_LANGS = ["eng_Latn", "afr_Latn", "zul_Latn", "xho_Latn", "nso_Latn", "sot_Latn", "tsn_Latn", "ssw_Latn", "tso_Latn"]


def load_tok():
    return json.load(open(HERE / "orig_tokenizer.json", encoding="utf-8"))


def latin_ok(tok: str) -> bool:
    for ch in tok:
        o = ord(ch)
        # Latin, Latin Extended A/B, IPA + spacing modifier letters (ʹ ʼ ˈ … used as quotes/apostrophes),
        # combining diacritics, Latin Extended Additional, general punctuation, super/subscripts, currency.
        if ch == "▁" or ch.isdigit() or o < 0x370 or 0x1E00 <= o <= 0x1EFF or 0x2000 <= o <= 0x20CF:
            continue
        if unicodedata.category(ch)[0] in "PSZ" and o < 0x3000:
            continue
        return False
    return True


def merges_of(t):
    out = []
    for m in t["model"]["merges"]:
        a, b = (m.split(" ", 1) if isinstance(m, str) else m)
        out.append((a, b))
    return out


def corpus_tokens(t, vocab):
    """Pieces the tokenizer produces on SA-language text (Wikipedia + FLORES dev), closed under merge parents."""
    from tokenizers import Tokenizer
    import pyarrow.parquet as pq
    tk = Tokenizer.from_str(json.dumps(t))
    seen = set()
    texts = []
    for p in sorted(glob.glob(str(HERE / "data/wiki/*.parquet"))):
        col = pq.read_table(p, columns=["text"]).column("text").to_pylist()
        budget, used = 40_000_000, 0  # cap very large wikis (af, simple English) to keep this quick
        for s in col:
            texts.append(s); used += len(s)
            if used > budget: break
    for p in glob.glob(str(HERE / "data/flores200_dataset/dev/*.dev")):
        texts += open(p, encoding="utf-8").read().splitlines()
    for i in range(0, len(texts), 2000):
        for enc in tk.encode_batch(texts[i:i + 2000], add_special_tokens=False):
            seen.update(enc.tokens)
    # every single Latin character, so any Latin word can still be spelled out, plus every
    # punctuation/modifier/symbol-only piece (quotes, apostrophe variants, dashes, currency)
    seen.update(k for k in vocab if len(k.replace("▁", "")) <= 1 and latin_ok(k))
    seen.update(k for k in vocab if latin_ok(k) and not any(c.isalpha() and ord(c) < 0x2B0 for c in k.replace("▁", "")))
    # close under BPE merges: a kept piece needs the pieces it's merged from
    parents = {a + b: (a, b) for a, b in merges_of(t)}
    stack = list(seen)
    while stack:
        p = parents.get(stack.pop())
        if p:
            for x in p:
                if x not in seen:
                    seen.add(x); stack.append(x)
    return seen


def main(mode, out):
    out = Path(out); out.mkdir(parents=True, exist_ok=True)
    t = load_tok()
    vocab = t["model"]["vocab"]  # dict piece -> id
    added = {a["content"]: a["id"] for a in t["added_tokens"]}
    keep_ids = set(range(4))  # <s> <pad> </s> <unk> keep ids 0..3
    if mode == "latin":
        keep_ids |= {i for k, i in vocab.items() if latin_ok(k)}
        keep_ids |= set(added.values())  # all language codes + <mask>
    else:
        seen = corpus_tokens(t, vocab)
        keep_ids |= {vocab[k] for k in seen if k in vocab}
        keep_ids |= {added[c] for c in OUR_LANGS}
    keep = sorted(keep_ids)
    remap = {old: new for new, old in enumerate(keep)}
    print(f"{mode}: keeping {len(keep)} of {len(vocab) + len([a for a in added.values() if a >= len(vocab)])} pieces")

    # ---- ONNX: slice the embedding rows ----
    for name, init_name in [("encoder_model_quantized.onnx", "embed_tokens.weight_quantized"),
                            ("decoder_model_quantized.onnx", "model.shared.weight_quantized")]:
        m = onnx.load(str(HERE / f"orig_{name}"))
        for i, init in enumerate(m.graph.initializer):
            if init.name == init_name:
                w = numpy_helper.to_array(init)
                m.graph.initializer[i].CopyFrom(numpy_helper.from_array(w[keep], init.name))
        onnx.save(m, str(out / name))
        print(" ", name, round((out / name).stat().st_size / 1e6), "MB")

    # ---- tokenizer.json: renumber ----
    kept_pieces = {k for k, i in vocab.items() if i in remap}
    t["model"]["vocab"] = {k: remap[i] for k, i in vocab.items() if i in remap}
    t["model"]["merges"] = [f"{a} {b}" for a, b in merges_of(t)
                            if a in kept_pieces and b in kept_pieces and (a + b) in kept_pieces]
    t["added_tokens"] = [dict(a, id=remap[a["id"]]) for a in t["added_tokens"] if a["id"] in remap]
    pp = t.get("post_processor") or {}
    for sp in (pp.get("special_tokens") or {}).values():
        sp["ids"] = [remap[x] for x in sp["ids"] if x in remap]
    json.dump(t, open(out / "tokenizer.json", "w", encoding="utf-8"), ensure_ascii=False)
    json.dump({"kept": len(keep), "lang_ids": {c: remap[added[c]] for c in OUR_LANGS}},
              open(out / "prune_info.json", "w"))
    print("  tokenizer.json", round((out / "tokenizer.json").stat().st_size / 1e6, 1), "MB")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
