# tvOS 26 references and Sonora presentation — 2026-12-02

Status: research and design recommendations; no implementation or legal clearance.

Owner asked for a broader presentation review, numeric Sony pairing entry,
official Apple design references and an assessment of asset reuse on Android.
Read primary sources on 2026-12-02. Recommendations below are our interpretation
for Sonora, not Apple requirements for Android. Existing working rules forbid
Apple assets and require platform APIs, API 23 and a LOW rendering answer.
Research performed in the current agent: the exact reviewing subagent model
required by AGENTS.md is unavailable in this environment.

## Official material found

| Reference | What it answers |
|---|---|
| [Designing for tvOS](https://developer.apple.com/design/human-interface-guidelines/designing-for-tvos) | Distant viewing, remote input and a clear focus position. |
| [Materials](https://developer.apple.com/design/human-interface-guidelines/materials) | Separation of controls from content; selective glass rather than glass everywhere. |
| [Typography](https://developer.apple.com/design/human-interface-guidelines/typography) | Semantic type styles, sizes, weights, tracking and leading, including tvOS tables. |
| [Digit entry views](https://developer.apple.com/design/human-interface-guidelines/digit-entry-views) | A dedicated digit keyboard, clear purpose and secure entry for sensitive codes. |
| [Entering data](https://developer.apple.com/design/human-interface-guidelines/entering-data) | Reduce typing, describe the expected value and validate near the field. |
| [Alerts](https://developer.apple.com/design/human-interface-guidelines/alerts) | Concise, actionable interruptions and caution for uncommon irreversible actions. |
| [Meet Liquid Glass, WWDC25](https://developer.apple.com/videos/play/wwdc2025/219/) | The 2025 design introduction associated with the 26 generation. |
| [Get to know the new design system, WWDC25](https://developer.apple.com/videos/play/wwdc2025/356/) | Layout, content/controls and visual continuity across contexts. |
| [Apple Design Resources](https://developer.apple.com/design/resources/) | Downloadable templates and UI kits; these are licensed assets, not a general permission to copy Apple UI. |

The likely “material file” is either the Materials HIG article or an Apple
Design Resources UI kit. The public resource index inspected here labels its
tvOS section **tvOS 18**, with Sketch resources; it does not list a tvOS 26 kit
there. This does not prove no such kit exists elsewhere. HIG pages are living
documents; use the WWDC25 sessions to anchor the 26-generation design, rather
than attributing every current-page detail to the original tvOS 26 release.
No Apple kit, font, icon or artwork was downloaded or added to Sonora.

## Reuse and legal boundaries

| Item | Decision for Sonora on Android | Basis |
|---|---|---|
| Public written design guidance | Study principles; implement our own expression. This is not a licence to reproduce illustrations, code or assets. | [HIG](https://developer.apple.com/design/human-interface-guidelines/designing-for-tvos), [WIPO copyright explanation](https://www.wipo.int/en/web/copyright/protection). |
| SF Pro / San Francisco font downloads | Do not embed in Sonora or use the published font licence for Android mockups. | The published [San Francisco licence](https://developer.apple.com/fonts/) §2A–B restricts mockups to Apple platforms and excludes non-Apple mockups and embedding. |
| Other Apple fonts such as SF Compact, SF Mono and New York | Do not bundle; retain Android platform sans-serif. | Apple's [font-management guidance](https://developer.apple.com/documentation/technologyoverviews/managing-the-fonts-for-your-app) explicitly says not to bundle these fonts. No separate Android grant established. |
| Apple UI kits/templates | Do not import, trace components from the kit, or use the licensed kit to make Android mockups. | [Design Resources licence](https://developer.apple.com/support/downloads/terms/apple-design-resources/Apple-Design-Resources-License-20230621-English.pdf), §§1B, 2A–C: Apple-only mockups, no embedding or repackaging of template content. Fonts have separate terms. |
| SF Symbols, Apple logos, Apple wallpaper/screensaver assets | Do not import. Keep independently drawn Sonora glyphs and separately licensed photos. | [SF Symbols](https://developer.apple.com/sf-symbols/) is an Apple-platform resource; no Android permission established here. [Apple trademark/copyright guidance](https://www.apple.com/legal/intellectual-property/guidelinesfor3rdparties.html) restricts brand assets and false affiliation. Repo rules already prohibit Apple assets. |

Apple's third-party guidelines discuss distinctive packaging, website design,
logos and typefaces, and prohibit implying endorsement. That is Apple's stated
policy, not a court determination of Sonora's interface. General copyright
principles distinguish an idea from its expression; they do not clear particular
screens, overall appearance, trademarks or patents. GUI designs can also raise
design-patent questions: see the [USPTO's 2026 GUI/icon examination guidance](https://www.uspto.gov/sites/default/files/documents/suppguidance-cginterfacesicons-part1-mar2026.pdf).

There is no percentage of visual changes that guarantees freedom from claims.
New colours, hand-drawn icons or a “not affiliated” sentence alone do not clear
a close overall copy. This research establishes asset-licence limits and a
lower-risk design direction, not freedom to operate in every jurisdiction.
An IP lawyer would need to assess the finished design and distribution markets
to give release-specific legal advice. No claim that differentiation prevents
a lawsuit is made here.

## What to apply independently

**Hierarchy before effects.** Apple's Materials guidance assigns glass to
functional navigation/control layers and discourages using it across content.
For Sonora: keep data lists quiet, make focused controls clear, and use existing
baked surfaces sparingly. LOW should use an opaque or simple translucent
surface with reliable ink; no new realtime blur, refraction or elevation at
rest. These performance choices come from Sonora's rules, not Apple's renderer.

**Readable typography, not a font transplant.** The current tvOS table gives
Body 29 pt, Caption 2 23 pt and Title 1 76 pt. They describe Apple coordinates
and fonts, not Android sp. Sonora's `Type` currently uses 38/34/19/17/13/12 sp
and Android sans-serif faces. Compare rendered hierarchy, line length and
viewing-distance readability; do not paste the Apple numbers or SF-specific
tracking table into `Type`. Keep essential prompts/validation at body size,
secondary help quieter, and allow wrapping/font scaling before truncation.
This is a proposed Sonora policy; physical readability remains unverified.

**Task-specific entry.** A Sony pairing PIN needs digits, delete and explicit
Pair/Cancel, with masked digits retained. Sonora currently accepts 4–8 digits;
do not invent a fixed six-digit protocol or submit after four. A TV address
needs digits and three dots and must still pass the existing private IPv4
validator. Apple digit entry is useful as an interaction reference, not a
component to port or a layout to trace. [Digit entry guidance](https://developer.apple.com/design/human-interface-guidelines/digit-entry-views),
[Android EditText input types](https://developer.android.com/reference/android/widget/EditText).

**Consistent action meaning.** A checkmark means a saved selection. Pair,
Connect, Cancel, Enable and Reset are actions. Give danger its own treatment;
do not make Cancel look like a selected preference. Use short titles and the
next action close to the field, with errors that permit correction. Our
specific defects and owners are in the [presentation review](../../.scratch/screen-review-2026-12-01/screen-review.md#presentation-sweep--2026-12-02).

**A distinct Sonora identity.** Proposed direction: platform sans-serif,
independent icon proportions, a restrained Sonora accent, clearly labelled
utility groups and a compact task form for local TV control. Keep Android's
actual capabilities visible. Design a Sonora utility panel around Apps, Files
and TV tasks rather than reproducing Apple's exact Control Center tile map,
glyph silhouettes, motion choreography and branded language together. Public
copy should explain Sonora's benefit; “tvOS-inspired” in About is not a licence
or a defence. This direction is a design proposal, not proof of legal safety.

## Sony source facts and acceptance boundary

`tools/InputsPanel.prompt` already requests `TYPE_CLASS_NUMBER |
TYPE_NUMBER_VARIATION_PASSWORD` for PIN. The address branch requests URI text.
Android documents numberPassword as numeric, masked entry; the installed IME's
actual TV presentation still needs a runtime check. A number input hint is not
a screenshot showing a number-only keyboard. [Android EditText](https://developer.android.com/reference/android/widget/EditText),
[input-method guidance](https://developer.android.com/develop/ui/views/touch-and-input/keyboard-input/style).

Saved images I029/I092 show **TV address**, with no keyboard visible. They
cannot demonstrate PIN layout or keyboard contents. The native capture suite
does not establish pairing-code visual coverage. `enterPin` validates only on
the AlertDialog positive callback, after which the dialog dismisses; invalid
length produces “Pair again to retry”. That is a source-backed correction-flow
problem, not a photographed PIN defect.

Suggested bounded first form change: keep invalid entries open with inline
feedback, cap PIN input at eight digits, preserve leading zeroes as text, use
explicit submission, keep the address validator and reuse existing dialog
ownership/release. Set clear IME action/focus and consistent field/button
spacing. Prefer the native numeric field first; if a tested TV IME still offers
letters, scope an independent numeric pad only then. Do not force the address
into a decimal-number field, since IPv4 is not one decimal number.

On implementation: inspect `InputsPanel`, host stop/leave cleanup and both
entry callers. Check malformed PIN/address correction without a network call,
Back/Cancel, duplicate submission, stale result rejection and released dialogs.
Use synthetic values and a fake pairing boundary for local checks; do not ask
for a live PIN, discover a real TV or replace stored credentials. Native checks
must cover both appearances, 4/8-digit boundaries, a leading zero and the real
IME. Live Sony pairing and physical 1 GB performance remain separate hardware
gaps. Build/JVM success cannot close those gaps.

## Result of this research

Broader presentation work belongs alongside F1–F3, not just a contrast patch.
The review now records Sony form consistency/correction, action/check semantics,
destructive-action affordance, Search footer overlap and icon consistency.
No new UI framework, font dependency or Apple assets are needed. No production
code, tests or TV state changed. Current local links and document whitespace
are the checks for this research-only change.
