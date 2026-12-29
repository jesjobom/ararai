## 1. Implementation
- [x] Observe the Android default network and filter Chat and Voice Chat tools at turn start.
- [x] Cover local tool preservation and online tool restoration in automated eligibility tests.
- [x] Verify Chat offline and after reconnecting to validated Wi-Fi in airplane mode on a physical device.
- [ ] Repeat the network transition in Voice Chat.

Device evidence (2026-12-29): SM-S901E, ArarAI Teste version code 29975704, Gemma 4 E2B.
The offline Wikipedia turn completed without attached sources. After Wi-Fi was
re-enabled while airplane mode stayed on, the same request recorded three
Wikipedia sources. The connected retry used a 4,096-token context override;
earlier connected attempts at 2,048 tokens exhausted the runtime context.
This verifies tool recovery, not the factual accuracy of the model summary.
