# Ubuntu Vision, video 4: behind the scenes, the full story (the script)

For people who want to know how the app was made: the iterations, the decisions and why. About 8½ minutes at 1.25
times normal speed, read by Leah (`en-ZA-LeahNeural`) over *Gentle Story* and *Wide Horizon* (huashu-motion's free
library). It replaces video 1 (*behind the scenes*, 8 minutes, 29 Nov) with plain words, the story since then, and
the reasons behind each turn. Words on screen are in brackets. Chapters start with a dip to black.

Look: the same palette and Ubuntu Vision eye as video 3. A timeline along the bottom of each chapter card fills in
day by day (25 to 30 November). Before-and-after pictures from `docs/mockups/` slide across on the word "now".
Quotes of the owner's own requests appear on screen in their words, like notes on a desk.

## Opening

1. *(Ubuntu Vision · the story behind it)* This is the story of how Ubuntu Vision was made. Six days, from a single error message to an app that sees, reads and speaks, in South African languages.
2. *(Six days · one person · one AI)* One person designed and tested it. An AI wrote the code, Claude Code, working through the requests one at a time. This is what was asked, what was tried, and why things changed.

## 1. The first night (25 to 26 November)

3. *(25 November, evening: an error message)* It began on the evening of the twenty fifth of November, with an error message. A Mac path in a Windows project. One quick fix, and the first build ran.
4. *(People added clever extras to their Meta glasses. Where did they come from?)* The question behind it was simple. People were adding clever extras to their Meta smart glasses. Where did they come from, and what was worth having?
5. *(OpenVision on the iPhone → rebuilt for Android)* The answer became the plan. Take OpenVision, an assistant for the glasses on the iPhone, and rebuild it for Android.
6. *(Meta's camera sample · OpenVision's features · built for South Africa)* Three things met here. Meta's camera sample for Android, OpenVision's list of features, and a new app made for South Africa.
7. *(Four phases: choose an AI · phone tools · memory · translation and safety)* The first night was built in four phases. Choosing an AI, phone tools, a long term memory, then translation and safety. Each phase was tried on a real phone before the next.
8. *("Can I add Claude?")* Early on came a question. Can I add Claude? So Claude joined Gemini and OpenAI. Today there are five choices, including one that runs on the phone with no internet.
8b. *(No glasses yet: a pretend pair for testing)* The Meta glasses hadn't arrived. So everything was built on the phone camera first, with a pretend pair of glasses for testing, and the real ones slot in later.

## 2. Thinking South African

9. *(Rand first · patchy signal · safety on the road · paperwork in plain words)* The brief was to think from a South African point of view. Rand first, patchy signal, safety on the road, and paperwork explained in plain words.
10. *("Add up my trolley as I shop")* One request came straight from the shop floor. Add up my trolley as I shop. It was a voice command that night, and its own screen two days later.
11. *(Eleven official languages)* Language mattered from the start. The aim was all eleven official languages, not just English.
12. *(Back steps back · light, dark or follow the phone)* Then the small things. A swipe from the edge should go back one screen, not close the app. Light, dark, or follow the phone.
12b. *("Why does the camera look so poor?")* Why does the camera look so poor? Pictures were being shrunk to save data. Now the quality follows your connection, and you choose.

## 3. Draw it first

13. *(Develop → master: one release at a time)* Work moved to a develop branch, so not every change became a release. Every change was built and tested, and releases went out one version at a time.
14. *(A rule: draw it, approve it, build it, check it on the phone)* Then came a rule that shaped everything after it. Every new screen is drawn first, approved, built, and then checked on the phone.
15. *(Five home screens drawn, two combined)* Five directions for the home screen were drawn. Two were chosen and combined. Calm, camera first, with a glanceable dashboard.
16. *(Every screen, dark and light)* Then every screen was designed before it was built. In dark, and in light.
17. *(Ninety pictures: the design history lives with the code)* Each round was saved as pictures, so the design history lives with the code. Ninety of them so far.
17b. *(Option A: drawn, then set aside)* Not every drawing became the app. A whole new layout, option A, was drawn in full, then set aside. Keep the original tabs, just make them clean and polished.
17c. *(31 voice commands → 23)* Under the hood, thirty one voice commands became twenty three, so the AI picks the right one more often.

## 4. Voices and a brain on the phone

18. *(The app on the S21, in the order it was built)* Here's how it looked on the phone, in the order it was built.
19. *(Natural voices, on the phone)* Then voices. Natural voices that run on the phone, for every AI, with no internet.
20. *("Is Gemma on my device?" Yes.)* Is Gemma on my device? It was tested before anything was built. Google's Gemma ran on the phone's graphics chip, fast enough for short answers with no signal at all.
20b. *(It stays on the small model: the bigger one was 3× slower and wouldn't fit)* It stays on the small model on purpose. The bigger one was three times slower and didn't fit in the phone's memory.
21. *(Optional downloads, each with its size · data saver)* Big downloads became optional, each with its size shown, and a data saver for mobile data. Data is expensive, so nothing large downloads without asking.
22. *("The home tiles add nothing" → pick up where you left off)* The home tiles, it was decided, added nothing. Three new ideas were drawn, and the winner was simple. Pick up where you left off.
23. *(Accessibility on one page: low vision · easy reading · older adults)* Accessibility moved onto one page, with ready profiles for low vision, easy reading and older adults.

## 5. Safety and trust

24. *(It asks first. Only your spoken yes counts.)* An assistant that acts in the world should ask first. Before it texts anyone, it asks, and only your spoken yes counts.
25. *(Scam check · hidden instructions · heat guard)* Then guards you never notice until you need them. A scam check, protection from instructions hidden in web pages, and a heat guard for the phone.
26. *(A log · an encrypted backup · delete it all)* And your data stays yours. A log of everything the assistant did, an encrypted backup, and one tap to delete it all.
26b. *(SOS with a countdown you can cancel · a welcome tour)* An SOS with a countdown you can cancel, and a short welcome tour for new users. Choose your AI, allow what's needed, pick a voice, and try it.
27. *(Ubuntu: I am, because we are)* Then a name and a face. Ubuntu Vision. I am, because we are. An eye that holds a community.

## 6. Listening to feedback

28. *(First video: watched twice · too much jargon · no problem)* The first video about the app was shown to people. Three of them had to watch it twice. It was full of jargon, and it never said what problem it solved.
29. *(Second video: problem first, plain words, the app at work)* So the second video started with the problem, used plain words, and spent its time on the app at work. Then it was sped up, because the voice was too slow.
30. *(Settings: Back went too far)* Testing on the phone found the small things. In settings, Back went too far, and long pages lost their place. Both were fixed the same evening.

## 7. Ready to share (29 November)

31. *(The code goes public)* On the twenty ninth, the code went public, so anyone can see how it works.
32. *(77 security warnings → 0)* GitHub flagged seventy seven security warnings, all in libraries the app borrows. Each was traced, and the count went to zero.
33. *(A private signing key: updates install over the old version)* The app got its own private signing key. Before that, an update meant uninstalling first. Now every update installs straight over the last one, with nothing lost.
34. *(Builds: 4½ minutes → 40 seconds)* Building the app got faster too, from four and a half minutes to forty seconds when little had changed.
34b. *(Considered and rejected: locking the app to the AI companies' certificates)* Some ideas were weighed and turned down. Locking the app to the AI companies' security certificates sounds safer, but when they change them, every user would be cut off. So the app trusts the phone's own list instead, and a test makes sure it stays that way.

## 8. Taking things away (30 November)

35. *(Lighter: 159 MB → 90 MB)* Then a request. Find everywhere the app can be smaller, without losing anything. The download went from a hundred and fifty nine megabytes to ninety.
36. *(Half the code was one library, kept whole · now only what's used)* Over half the app's code was one library kept whole, just in case. It was tested on a computer first, then trimmed to what the app uses.
37. *(Two copies of the same engine → one)* The voices and the translator each carried their own copy of the same engine. Now they share one. The voice was timed on the phone both ways, and the shared one loaded faster.
38. *(Remove face recognition completely)* Then came the bigger question. What does the online AI already do better? Face recognition went first. Remembering faces is sensitive, and the app deleted the ones it had saved.
39. *(Meeting notes · daily summary → the online AI)* Meeting notes went, and so did the daily summary. Ask the online AI to brief you, and it looks things up itself.
40. *(Not every idea made the cut)* Not every idea made the cut. Sending the AI fewer tools sounded faster, but it would have made answers slower and cost more. So it wasn't done, and the reason was written down.
41. *("The interpreter is buggy")* The interpreter is buggy, came the message. The phone's own logs showed why. When listening failed, it restarted every second, beeping each time. Now it waits a little longer each time, and stops after four tries.
42. *(What can I say? Short, because it understands you)* And the list of things to say was cut short. A list matters less when the assistant understands plain words.
42b. *(Still to decide: the offline translator)* One question is still open. The online AI translates well, but the offline translator is the only thing that works with no signal. That decision is still to be made.

## 9. Today

43. *(Six days · 323 changes · 12 releases · over 200 tests)* Six days after that first error, here's where it stands. Three hundred and twenty three changes, twelve releases, and over two hundred automatic tests, all passing.
44. *(Home · Plan · Languages · More · one round button to talk)* Four tabs, one round button to talk, and Back always takes you back.
44b. *(How these videos are made became a tool of its own)* Even these videos are made by code, and the way they're made became a tool of its own, ready for the next project.
45. *(What's next: the glasses · Play Store · one model for every language · real people)* Next, the glasses themselves, the Play Store, and testing it with the people it's made for.
46. *(Credits)* Designed and tested by Letlhogonolo Kgatshe. Built with Claude Code.
47. *(End card: Ubuntu Vision, Say "Ok Vision")* Ubuntu Vision. Just say, OK Vision.
