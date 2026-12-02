# v0.0.1 device evidence (user-reported)
2026-12-02: overlays visible on TVING, Wavve, Netflix.
TVING: 803200 samples, 385547 nonzero, peak 28486.
Netflix: same session 2396352 samples, nonzero and peak unchanged; 1593152 added zero samples. Defer Netflix. Not proof of specific policy.
Wavve: new session 575568 samples, 353888 nonzero, peak 10982.
PCM 16 kHz mono. Signal attribution assumes only target app playing.
v0.0.2: experimental, not device verified. Stereo capture with mono fallback, 3:1 box average resampling (not production anti-alias filter), fixed 5-second blocks and energy gate (not VAD), bounded decode queue, capture-relative SRT (not media timeline), no translation engine. Model files downloaded separately, official SHA-256 checked. No raw audio retained.
References: https://github.com/k2-fsa/sherpa-onnx/tree/v1.12.14 ; https://github.com/R-Dilipkumar/LiveSub-Offline-Translator (model selection reference only).
