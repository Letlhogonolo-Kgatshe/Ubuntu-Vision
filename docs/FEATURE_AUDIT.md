# Feature audit (28 Nov 2026)

Every feature in OpenVision, ranked by how much it matters to the app, with what to keep, combine, shorten or remove.
Option A (full colour, four tabs) is the design direction on hold; this audit is independent of the look.

## How this was judged

- **The code**: 31 voice tools (`NativeTool`s), every screen in `ui/`, every Settings entry (43 search entries), and
  lines of code per area as a rough cost to keep each part working.
- **Real use on the S21**: the "What OpenVision did" log (8 actions, today only) and the topics of 141 questions in
  14 conversations (26–28 Nov). Mostly testing, so a weak signal; it agrees with the research below.
- **Research on blind and low-vision (BLV) users**: an [AFB 2025 survey of AI assistive tech users](https://afb.org/aw/fall2024/ai-usage-research)
  found reading text is the top use (93%), then describing photos (78%), describing scenes (78%) and object details
  such as what's in a can (76%). [The AFB Meta glasses review](https://afb.org/aw/fall2025/meta-glasses-review) and
  [ADA Southeast](https://adasoutheast.org/meta-ray-bans-blind-users-experience-with-smart-glasses/) report hands-free
  use and reading as the wins, and accuracy ("summarising instead of reading fully") as the main complaint.
  [A diary study of AI visual interpretation apps](https://arxiv.org/html/2503.05899v1) found users least satisfied
  with scene understanding and colour.

Scores: **Importance** (how central to a BLV user's day, 1–5) and **Contribution** (what it adds that nothing else
in the app does, 1–5). Cost is code size and upkeep.

## Tier 1: the core (keep, polish first)

| Feature | What it is | Imp. | Contr. | Cost | Verdict |
|---|---|---|---|---|---|
| Ask with the camera / glasses (Gemini Live, Claude, OpenAI) | Talk and see in real time | 5 | 5 | High (gemini 1,158 + chat 1,299 + stream 687) | **Keep.** The app's reason to exist |
| Read text: `read_page`, `explain_document` | Read a page word for word; explain a letter or bill | 5 | 5 | Medium | **Keep, combine** into one "Read" tool with "word for word" and "explain" modes. Research: #1 use, and users complain when AI summarises instead of reading |
| Voice: wake word, phone voice, natural voices, Your instructions | How it hears and speaks | 5 | 5 | Medium (voice 851) | **Keep** |
| Timers and reminders: `set_timer`, `create_reminder`, `start_pomodoro`, `location_reminder` | Time-based help | 5 | 4 | Medium | **Keep, combine** four tools into one "Timer or reminder" tool (kind: timer, at a time, at a place, focus blocks) |
| Calendar (`calendar`) and Plan tab | Your day | 4 | 4 | Medium (Plan 476) | **Keep** |
| SOS and Share my trip | Safety | 5 | 5 | Medium | **Keep** (safety-critical; rarely used but must work) |
| Count money (`count_money`) | Rand notes and coins | 4 | 5 | Low | **Keep** (SA-specific, nothing else does it) |
| Glasses streaming, audio routing, reconnect | Hands-free | 5 | 5 | Medium | **Keep** (untested on real glasses yet) |

## Tier 2: high value (keep, make leaner)

| Feature | Imp. | Contr. | Verdict |
|---|---|---|---|
| Daily summary (`daily_briefing`) with real figures, weather warnings | 4 | 4 | **Keep.** Most used in the log (3 of 8). Make "Today's summary" a Home card (Option A) so it isn't voice-only |
| Notes (`note`) and Memory (`memory`) | 4 | 3 | **Combine** into one "Remember" tool and one screen ("Notes and memories"). Today two tools and two stores do nearly the same job |
| Translate (`translate`) and Live interpreter (`start_interpreter`) | 4 | 5 | **Keep**, one tool with "once" and "live" modes. Offline NLLB pack is a strong SA differentiator |
| Scam check (`scam_check`) and Fact check (`fact_check`) | 3 | 4 | **Combine** into one "Check this" tool (is it a scam / is it true), both use web search |
| Web search (Google in Gemini, DuckDuckGo/Tavily fallback, `web_search`) | 4 | 3 | **Keep** (just built). Watch the Gemini free-tier limit |
| Find my things (`find_object`) | 3 | 4 | **Keep** (opt-in). Unique; needs a real-world test |
| Your documents (`search_documents`) | 3 | 3 | **Keep**; fold into "Read" later (read what I imported) |
| Offline brain (Gemma) | 3 | 4 | **Keep as fallback only**: 2.6 GB, slow; useful in load-shedding. Don't grow it until the phone tools work offline |
| Accessibility page, assistive mode, large text | 5 | 3 | **Keep**; this is where Option B's "big and bold" theme would live |
| App lock, backup / restore, delete my data, What OpenVision did | 4 | 3 | **Keep** (POPIA, trust). Security code is large (1,459) but justified |

## Tier 3: useful but niche (keep small, or hide until asked)

| Feature | Imp. | Contr. | Verdict |
|---|---|---|---|
| Grocery trolley (`grocery_total` + screen) | 3 | 3 | **Keep** (just built); one tool already |
| Meals, barcode, week chart (`log_meal`) | 2 | 3 | **Shorten**: calorie counting is a niche for most BLV users. Keep scan and the week chart; drop the macros detail from the main screen |
| Look and do (`look_and_do`) | 3 | 4 | **Keep**: card → contact, poster → event is genuinely useful |
| Calls by voice (`call_control`) | 3 | 3 | **Keep**: needs Notification access; test on the S21 |
| Location reminders | 2 | 3 | **Merge** into the one reminder tool |
| Faces (`faces`) | 2 | 3 | **Keep, opt-in only** (POPIA biometric data). MediaPipe for faces adds ~18 MB; replace with a small ONNX model (TODO §6) |
| Meetings (`meetings`, `start_meeting_notes`) | 2 | 3 | **Combine** the two tools into one; keep the screen |
| Hearing boost (`hearing_boost`) | 2 | 3 | **Keep, hidden** in Accessibility; mostly for glasses |
| Device health tile, Heat guard | 2 | 2 | **Keep** (just built, small); HeatGuard protects the phone during long camera use |
| Data saver | 3 | 3 | **Keep** (SA data costs) |
| Photos gallery | 1 | 1 | **Shorten**: blind users rarely browse photos. Keep the Photo button and a simple list in You → Saved, no grid |

## Tier 4: remove, hide or replace

| Feature | Why | Verdict |
|---|---|---|
| Old one-screen Welcome (`HomeScreen.kt`, 185 lines) | The welcome tour replaced it; now only reachable in an edge case | **Remove** |
| Mock glasses kit (`mockdevicekit` 198 + `MockDeviceKitScreen` 277 lines, `mwdat-mockdevice` library) | Developer testing only | **Move to debug builds** (already TODO §6) |
| OpenClaw backend (`openclaw`, 622 lines) | Needs a home server; you don't run one; Gemini now has web search | **Hide** under Settings → Advanced, or **remove** if unused by July |
| `copy_to_clipboard` | Rarely useful by voice | **Keep as a tool, no UI** (cheap) |
| `camera_privacy`, `stop_speaking` | Plumbing for "stop looking" and "stop talking" | **Keep as tools, not listed as features** |
| Five AI backends | Gemini Live, OpenClaw, OpenAI, Claude, offline | **Keep Gemini (default), Claude, offline;** keep OpenAI only for "any OpenAI-compatible server"; OpenClaw as above |

## Make efficient / shorten / compress

1. **Send fewer tool descriptions.** 31 tools go with every message. Combining as above gives about **20**:
   timers+reminders (4→1), notes+memory (2→1), scam+fact check (2→1), read+explain (2→1), translate+interpreter (2→1),
   meetings (2→1). Fewer tokens per question, faster first answer, fewer wrong tool choices.
2. **Split `SettingsScreen.kt` (1,948 lines)** into one file per page (AI & voice, Accessibility, Phone & alerts,
   Privacy). Same screens, easier to change safely; matches Option A's four Settings groups.
3. **One "saved things" store** for notes, memories and documents search (today: three).
4. **One log**: "What OpenVision did" and Conversation history are both histories. Keep both data sets, but show
   them as two tabs of one "History" screen.
5. **Home**: the summary card replaces the "Pick up where you left off" answer preview when there's a summary today;
   one less big card on a small phone.
6. **Already on the list** (TODO §6): baseline profile, debug-only mock kit, one ONNX runtime, one heavy model at a
   time, smaller photos for simple questions.

## Accurate assessment

- **Strengths**: the core (see, read, speak, time, safety) is complete and South Africa-specific in ways the big apps
  aren't: rand, SA languages offline, load-shedding fallbacks, SARS/bank scam checks, POPIA care. Safety guards (spoken
  yes, repeat guard, untrusted web text) are better than most hobby apps.
- **Main risk: breadth over depth.** 31 tools and ~10,000 lines of UI for a one-person project means many features are
  built but **not tested in real use** (TODO §2 has 15 phone checks open, including glasses, calls, offline brain,
  find my things). Research says BLV users judge these apps on **accuracy of reading and description** first; that's
  where testing time should go.
- **Second risk: cost and limits.** Gemini free-tier limits (search grounding may be refused), a 2.6 GB offline model
  and five backends all add upkeep.
- **Recommendation**: freeze new features after Option A; do the six combinations above (31 → ~20 tools); remove or hide
  Tier 4; spend the next block on the Tier 1 phone checks and reading accuracy ("read word for word" by default).

## Suggested order

1. ~~Remove the old Welcome; move the mock kit to debug builds~~ (done 28 Nov).
2. ~~Combine tools: scam and fact check; read and explain; translate and interpreter; meetings; timers and
   reminders; notes and memory~~ (done 28 Nov: 31 → 23 tools).
3. Split `SettingsScreen.kt` by page (prepares Option A's grouped Settings).
4. Tier 1 phone checks with real use: reading letters and labels, money, timers, SOS countdown (without sending),
   glasses when they arrive.
5. Then build Option A's structure.
