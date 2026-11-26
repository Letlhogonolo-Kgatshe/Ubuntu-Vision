"""Export a Helsinki-NLP OPUS-MT model to the layout OpenVision expects:
onnx/encoder_model_quantized.onnx, onnx/decoder_model_quantized.onnx, tokenizer.json (Unigram)."""
import json, sys, shutil
from pathlib import Path
from optimum.onnxruntime import ORTModelForSeq2SeqLM, ORTQuantizer
from optimum.onnxruntime.configuration import AutoQuantizationConfig
from transformers import MarianTokenizer
import sentencepiece as spm

src, out = sys.argv[1], Path(sys.argv[2])
raw = out / "_fp32"
model = ORTModelForSeq2SeqLM.from_pretrained(src, export=True, use_cache=False)
model.save_pretrained(raw)
tok = MarianTokenizer.from_pretrained(src)
tok.save_pretrained(raw)

(out / "onnx").mkdir(parents=True, exist_ok=True)
qconf = AutoQuantizationConfig.avx2(is_static=False, per_channel=False)
for name in ["encoder_model", "decoder_model"]:
    q = ORTQuantizer.from_pretrained(raw, file_name=f"{name}.onnx")
    q.quantize(save_dir=out / "_q", quantization_config=qconf)
    shutil.move(str(out / "_q" / f"{name}_quantized.onnx"), out / "onnx" / f"{name}_quantized.onnx")

# Unigram tokenizer.json: pieces ordered by Marian's vocab ids, scores from source.spm.
vocab = json.load(open(raw / "vocab.json", encoding="utf-8"))
sp = spm.SentencePieceProcessor(model_file=str(raw / "source.spm"))
scores = {sp.id_to_piece(i): sp.get_score(i) for i in range(sp.get_piece_size())}
low = min(scores.values()) - 10
pieces = [None] * (max(vocab.values()) + 1)
for piece, i in vocab.items():
    pieces[i] = [piece, scores.get(piece, low)]
pieces = [p if p else ["<unused>", low] for p in pieces]
specials = [tok.eos_token, tok.unk_token, tok.pad_token]
added = [{"id": vocab[t], "content": t, "single_word": False, "lstrip": False, "rstrip": False,
          "normalized": False, "special": True} for t in specials if t in vocab]
tj = {"version": "1.0", "added_tokens": added,
      "normalizer": {"type": "Precompiled"},
      "pre_tokenizer": {"type": "Metaspace", "replacement": "▁", "add_prefix_space": True},
      "model": {"type": "Unigram", "unk_id": vocab[tok.unk_token], "vocab": pieces}}
json.dump(tj, open(out / "tokenizer.json", "w", encoding="utf-8"), ensure_ascii=False)
for f in ["config.json", "generation_config.json"]:
    if (raw / f).exists(): shutil.copy(raw / f, out / f)
print("pad", tok.pad_token_id, "eos", tok.eos_token_id, "decoder_start", model.config.decoder_start_token_id)
