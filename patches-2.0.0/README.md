# CrossInk v2.0.0 feature patches

Pinned upstream: `2cdd6117568c8877c3180d5fac8d5b20e55d1ac7` (`v2.0.0`).
Pinned SDK: `f7fa9b6871192ea27d8aa37a03beaa749462c3ab`.

Apply all 27 firmware patches in filename order, then the three patches inside
the FreeInk SDK checkout. Never mix these with `patches-1.6.1`. See the
[domain map](../docs/development/crashink-patch-domains.md).

Fonts and EPUB layout share `0004-reader-typography-and-epub-styling.patch`.

The one-pass firmware and SDK patches each group the one-pass text refresh and
its drawing optimization. They remain separate because the build applies them
to different checkouts.

The X4 Pro firmware build and selected native regression checks have been
validated. On-device rendering, touch, Wi-Fi, and sleep still require a device
check after installation.

The reading-tool rollout adds three ordered patch groups: highlight Undo and
Browse Ahead; Book Map and footnote overlays; reading presets and Wikipedia.
All three groups ship in the same X4 Pro firmware image.

## Using the new reading tools

These controls are available while reading an EPUB.

- **Undo highlight:** Tap a highlight and use **Undo** in its tooltip. If a
  deletion leaves nothing to tap, use the temporary **Undo** button on the
  page. Undo restores the latest eligible change, including the original
  highlights after a merge. It does not recall Workflowy exports.
- **Book Index:** Tap **⋯ > Book Index**. Expand a real subchapter with
  its parent’s chevron, or tap a title to preview it. Repeated flat chapter
  number/title pairs share one row that opens the actual chapter, and long
  titles wrap. Turn pages
  normally while previewing. Use the floating **Back to reading spot** or
  **Resume here** controls to choose where to continue. The Index’s back arrow
  returns to the preview without saving a new position.
- **Footnotes:** Tap a footnote marker to read supported text notes in a popup.
  Tap outside or press Back to close it. Untagged publisher notes are supported
  when the note’s numbered link points back to the exact superscript marker.
  Notes the reader cannot verify still use existing link navigation.
- **Profiles:** Tap **Aa > Profiles**. **Save as profile** names the current
  typography, spacing, margins, and frontlight. Tap a saved profile to apply
  it. Choose the built-in **Global defaults** entry to clear this book's font
  and layout overrides without changing its reading position or device light.
- **Wikipedia:** Open **⋯ > Wikipedia**, tap a word, and choose **Look Up**.
  You can edit the term before sending it. The device requests a short text
  extract only after you confirm. Recently cached results work offline; a new
  lookup needs Wi-Fi. Each extract includes its source and attribution.

## Substantive v2 adaptations

- When Publisher Formatting is off, marked block quotes keep a compact inset
  on both sides. Nested quote wrappers do not stack the inset, and publisher
  layout remains unchanged when enabled.

- Preserve native language-pack and plugin identities, chapter-cache sharding,
  publisher typography, text darkness, ruled lines, word/character spacing,
  SDK display capabilities, and TLS hostname validation.
- Adopt persistent source-position anchors and stock-compatible v7 clipping cores.
  Colors and notes use SHA256-checked companion metadata under the consolidated
  `/.crashink/.clippings` folder. Legacy custom v1–v6/v8 files migrate with an
  exact `.pre-native.bak`; older `.pre-v8.bak` copies remain untouched. Stock v7
  files import on book open when no local history exists, without moving the
  stock source. crASHink keeps its 65,535-quote / 60-KiB limits; stock firmware
  still applies its own 256-quote / 4-KiB guards. See
  [storage and recovery details](../docs/crashink-clipping-storage.md).
  Source anchors are captured for new selections; old passages migrate only
  after their positions are verified. Ambiguous repeated text remains on the
  fallback matcher. Verified edits keep their source anchors, and partial
  UTF-8 selections retain their byte boundaries.
- X4 Pro prepares highlight saves and recolors in the background. A fresh
  highlight can open its toolbar before the write commits; failed writes keep
  the previous saved data. Readest uses its dedicated sync screen; reading
  resumes after sync.
- Highlight dragging follows word/line gaps and tolerates a missing contact frame
  for 50 ms before committing. Reader idle scans/prewarming pause during touch.
- Chapter headings and navigation labels stay bold; full/partial chapter layouts
  rebuild once under cache version 119 / `0xE8` to apply the new glyph widths.
- Highlight colors are Yellow, Green, Red, and Blue, with 25%, 50%, 75%, and
  100% black swatches. Yellow retains its exact pattern; Red uses contrasting
  text. Filters use names and Readest sync maps the four colors both ways.
  Stored IDs 0/1/2 remain Yellow/Red/Blue and Green=3. Retired Orange ID 4 loads
  as Yellow, old Orange defaults fall back to Yellow, and Readest Orange notes
  map to Yellow. One checked page snapshot is shared by Red/Blue ribbons so
  overlapping pieces cannot invert glyphs twice.
- Red/Blue highlight pages keep text anti-aliasing outside the exact ribbon
  contours. A checked, render-lifetime PSRAM mask protects finished reversed
  glyphs in overlay/absolute gray planes, including tiled and fallback passes.
  A failed optional mask allocation retains the previous readable BW fallback.
- Library refresh keeps the current index, filters, and cached covers when
  file metadata is unchanged. Actual changes reconcile added, removed, and
  replaced books, reusing unchanged metadata. Visible new covers take priority.
- EPUBs without a declared cover can use a large standalone image from the
  first few spine items. In Library, long-press a book and choose **Choose
  cover** to preview and select an embedded image or restore the automatic
  cover. The override is stored per book without modifying the EPUB.
- Library Sync Book uses the shared sync flow and restores the chosen sort,
  search and viewport, waiting for incremental filtering to reach that page.
- Multiword touch selections save on release without a Lookup/Clip prompt.
  Single-word holds retain lookup; saved quote controls use non-flashing refreshes.
- Clipping rewrites use checked scratch allocation and publish the matching
  companion before the atomic core commit. Notes/colors do not add per-page SD
  scans. Native sync IDs and scoped deletions survive rewrites; custom sync
  bindings migrate into prepared native cores. The prior custom append shortcut
  is replaced by checked native rewrites. The highlight-save patch groups
  writes by sector, calculates quote identities during copying, reserves the
  insertion slot in the worker snapshot, and limits merge lookups to
  plausible overlaps. Color-only edits keep the native core unchanged.
  X4 Pro simulator touch flows were exercised with 351 and 1,001 clippings.
- Keep v2 alternating CRC/sequence progress records and add reading timestamps.
  Read old crASHink timestamp records without discarding position freshness.
- Use `reader_settings.v2.bin` for the new per-book settings schema. Old v1
  per-book settings files remain intact for rollback; per-book preferences may
  need reapplying in v2. Global preferences remain in their existing store.
- Library filtering uses read-only completion peeks and bounded batches of up
  to 16 records, checking a six-millisecond budget between records. Visible covers still load,
  while off-screen prefetch waits until filtering finishes. Background refresh
  reuses folder checkpoints and repaints progress only when the phase or percent
  changes. Saved view caches remain reusable on later opens.
- Library and EPUB generation share versioned thumbnail filenames; valid cached
  covers recover from transient paint failures without another conversion.
- The normal sleep path reaches hardware deep sleep after shutting down storage,
  display, and frontlight; a storage failure restores input instead. Regression
  tests execute the real sleep-entry function and check this sequence.
- A short Power press wakes X4 Pro even when released during initialization,
  independently of the awake short-press shortcut setting. Wake-release guards
  still prevent the same gesture from immediately putting it back to sleep.
- Add a native Plugins entry to the launcher. Seven apps can be held and dragged
  across nine slots, swapping occupied slots or using empty ones. Save the small
  arrangement file under `/.crashink/.launcher.bin` with checksum and backup
  recovery. Physical selection follows the saved visual order. The bottom
  ribbon remains unchanged; disabled plugins ask for confirmation on first use.
- Receive-updates progress uses non-flashing refreshes, including during installation.
- Retain image-only regional grayscale, the custom launcher/Library, frontlight
  borders, Workflowy, and power policy. No other board build environments are
  exposed.
- Each Workflowy quote includes its full `📖 Book — Author — Chapter` source,
  even underneath a `📘 Book — Author` grouping node.

Build/sign through **Build crASHink X4 Pro → baseline 2.0.0**. Select **1.6.1**
to rebuild the untouched archived firmware instead. Both use standard free
GitHub runner choices and retained PlatformIO/dependency/compiler caches.
