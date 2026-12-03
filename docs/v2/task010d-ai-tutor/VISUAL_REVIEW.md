# TASK-010D — Native Tutor visual review

2026-12-03. **VISUAL SELF-REVIEW: 90/100**, using the [shared rubric and review limits](../task010c-learning-documents/VISUAL_REVIEW.md). **OWNER VISUAL APPROVAL: PENDING.** The final independent agent verdict was unavailable after its usage limit; corrected images were checked directly in the final self-review.

## Composition and observed behavior

BEFORE was a sparse PDF selector/history list with messages appended as ordinary page cards. AFTER gives source/history its own panel, separates USER/ASSISTANT bubbles, fixes the chat header and composer, and scrolls long messages independently. Role, actual timestamp and copy action remain textual; color is not the only distinction. Code/bullets/paragraphs are preserved as native literal content, without pretending to render Markdown or execute links.

The source panel is 280px on wide workspaces; at 1024 Stage it collapses behind “Nguồn và hội thoại”, leaving the composer full width. Selection closes the narrow chooser. Practice conversations expose their explicit question context above the composer. Empty/no-PDF states guide source selection/import; errors expose recovery. At 1920 a broad reading field is intentional; bubbles follow content rather than stretching short messages across the window.

## Image index

3 BEFORE / 27 AFTER PNGs. These are native Scene captures with shell/sidebar, labelled as HTTP fixture evidence here and by the fixture identity/content. Stage sizes were asserted. Final Scene sizes are 1008×681,1264×761,1904×1041; workspace sizes are 770×601,1026×681,1666×961. Scene snapshots exclude OS decorations. Production window resizing was not disabled; fixed capture constraints are test-only.

| State |1024×720 Stage|1280×800 Stage|1920×1080 Stage|
|---|---|---|---|
| BEFORE |[image](before/tutor-empty-1024x720.png)|[image](before/tutor-empty-1280x800.png)|[image](before/tutor-empty-1920x1080.png)|
| Empty conversation |[image](after/tutor-empty-1024x720.png)|[image](after/tutor-empty-1280x800.png)|[image](after/tutor-empty-1920x1080.png)|
| Chat top / USER + ASSISTANT |[image](after/tutor-conversation-top-1024x720.png)|[image](after/tutor-conversation-top-1280x800.png)|[image](after/tutor-conversation-top-1920x1080.png)|
| Long chat, scrolled |[image](after/tutor-conversation-1024x720.png)|[image](after/tutor-conversation-1280x800.png)|[image](after/tutor-conversation-1920x1080.png)|
| Pending |[image](after/tutor-pending-1024x720.png)|[image](after/tutor-pending-1280x800.png)|[image](after/tutor-pending-1920x1080.png)|
| Unknown send |[image](after/tutor-unknown-1024x720.png)|[image](after/tutor-unknown-1280x800.png)|[image](after/tutor-unknown-1920x1080.png)|
| Completed practice context |[image](after/tutor-practice-1024x720.png)|[image](after/tutor-practice-1280x800.png)|[image](after/tutor-practice-1920x1080.png)|
|409 policy/context rejection |[image](after/tutor-exam-rejection-1024x720.png)|[image](after/tutor-exam-rejection-1280x800.png)|[image](after/tutor-exam-rejection-1920x1080.png)|
| No PDF |[image](after/tutor-no-pdf-1024x720.png)|[image](after/tutor-no-pdf-1280x800.png)|[image](after/tutor-no-pdf-1920x1080.png)|
| Read error |[image](after/tutor-error-1024x720.png)|[image](after/tutor-error-1280x800.png)|[image](after/tutor-error-1920x1080.png)|

The 409 fixture is named for the tested exam-policy refusal, but the displayed UI deliberately does not diagnose every 409 as an active exam. It keeps the draft and gives a context/state explanation. This is not evidence of real backend policy/provider acceptance.

## Final checks and limits

Opened images confirm distinct bubble alignment, legible Vietnamese text, stable header/composer, selected history, long-content scrolling and reachable recovery/send controls at all three sizes. The scoped CSS preserves V1 surfaces and removes default gray gradients from the redesigned controls. No important control is covered by the composer. Native test exercises Enter send; physical input automation and screen-reader operation remain unverified.

Material fixes from the prior review were checked after correction; no additional redesign was made during resume. Simple native illustration, literal code presentation and the open wide-screen chat field remain aesthetic/feature limits. This is an owner-review handoff, not a claim that every accessibility configuration or live runtime has been accepted.

[Functional results](IMPLEMENTATION_RESULTS.md) · [REST mapping](REST_MAPPING_AND_PLAN.md). REAL DEV GUI/REAL TEST DB not verified; GEMINI REAL RUNTIME not run.
