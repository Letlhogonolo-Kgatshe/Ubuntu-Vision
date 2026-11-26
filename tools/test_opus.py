import sys, numpy as np, onnxruntime as ort
from transformers import MarianTokenizer
d = sys.argv[1]
tok = MarianTokenizer.from_pretrained(d + "/_fp32")
enc = ort.InferenceSession(d + "/onnx/encoder_model_quantized.onnx")
dec = ort.InferenceSession(d + "/onnx/decoder_model_quantized.onnx")
print([i.name for i in dec.get_inputs()])
for s in sys.argv[2:]:
    ids = np.array([tok(s).input_ids], dtype=np.int64); m = np.ones_like(ids)
    h = enc.run(None, {"input_ids": ids, "attention_mask": m})[0]
    out = [tok.pad_token_id]
    for _ in range(60):
        logits = dec.run(None, {"input_ids": np.array([out], dtype=np.int64), "encoder_hidden_states": h, "encoder_attention_mask": m})[0]
        l = logits[0, -1]; l[tok.pad_token_id] = -1e9; n = int(l.argmax()); out.append(n)
        if n == tok.eos_token_id: break
    print(s, "->", tok.decode(out, skip_special_tokens=True))
