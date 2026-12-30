## RTL footnote popup

- Preserve the note’s inherited direction and use a stable base direction when wrapping, measuring and drawing the popup body. Right-align Arabic notes without reversing embedded English or changing LTR notes. Mirror the pager controls for RTL notes: left next, right previous; keep the page counter LTR.

## Mixed-direction bracket mirroring

- Mirror individual brackets using their resolved character levels before visual reordering; fixes nested English parentheticals in Arabic text. Refresh stale layout caches. Keep compact bracketed English technical terms intact on RTL lines when they fit the full available width; preserve normal English hyphenation and unavoidable long-word splitting.

## Battery analysis graph

- Connect recorded battery-level points across hour boundaries and logging gaps, using the observed timestamps and thinner bridges for unmeasured periods. Keep usage estimates unchanged and stop the graph at the last available sample.

## Reading profiles and RTL punctuation

- Persist and restore complete named reading profiles, including alignment, antialiasing and font-specific raster preferences, reading-page borders, image appearance, and layout controls. Older profiles retain their original scope.
- Resolve punctuation on contiguous embedded LTR tokens using the paragraph’s bidi context, without modifying logical text or source clipping coordinates. Rebuild stale cached section layouts.

## Embedded English in RTL paragraphs

- Preserve left-to-right English multiword terms and visible hyphens inside brackets in Arabic text. Respect attached layout tokens, reverse visual adjacency without adding false gaps, and invalidate stale section layouts. Regression tests cover the reported split term and bracketed phrases.

## RTL clipping and touch selection

- Paint highlights in visual word order while retaining logical clipping ordinals; preserve separate quote boundaries and avoid seams between Arabic words, including mixed-direction text.
- Reuse shaped text geometry and row ascenders during selection setup. Sample the live finger during setup, and retain the final single-contact release coordinate after a delayed repaint.
- Add RTL/mixed-row, hidden/generated word, long-row and release-edge regression checks.

# crASHink 2.1.0

## 2026-12-28

### Fixed

- Drag through Arabic lines in reading order. Keep the selection active at the left edge of the first row and preserve the selected words when saving or editing.
- Center the quote text column and leave equal space on both sides of the vertical line. Scale spacing with the available reading width.
- Keep vertical quote rules and italic emphasis with embedded styles off. Draw a single rule on the right for RTL quotations and on the left for LTR quotations.

## 2026-12-27

### Fixed

- Count only actionable Readest matches and reviews under Pending changes. Keep unmatched highlights and failed transfers in History.
- Estimate reading time for off-screen books during idle Library work, including books at 0%. Save estimates and update time sorting as results arrive. Reuse an unchanged book's estimate until the displayed percentage changes.

- Record the open EPUB before sleep teardown. On X4 Pro, sync after saving the page and send eligible reading progress before loading highlights. Readest History shows the percentage confirmed by the server even when notes fail.

- Check Readest sleep sync after saving the current EPUB. Stop searching on an exact file match, retry a visible saved Wi-Fi network once within the existing time limit, and avoid a redundant position request when only progress changes.

- At 0%, show the estimated full reading time from page count and average pace. Mark estimates with `*` in grid and list views. Prioritize visible books and update remaining-time sorting as counts and pace change.

## 2026-12-26

### Maintenance

- Fold 21 follow-up patches into their feature owners. The 18 firmware patches and three SDK patches reproduce the same source files as c3aa817.

### Changed

- Hide Plugins from Home and skip its tile during navigation when plugins are disabled.
- Double-tap the same Library book within 450 ms to open it. Swipes cancel taps. Long presses and action icons keep their shortcuts.
- Show approximate remaining time (previously ~) even at 0%. Background indexing caches EPUB reference pages or estimates pages from chapter text. Saved reader estimates take precedence.

### Fixed

- Reuse the reader render lock when tapping a footnote or chapter link so the popup or destination can appear.
- Keep Library taps cancellable during refreshes and ignore stray taps immediately after a swipe.

- Give Library swipes priority over taps and overlapping button events. Use drawn up and down arrows for the two sort directions.
- Release the Library catalog, sort tables and decoded cover buffer when leaving Library. Resume from SD and retain only a small revision stamp for cache validation.
- Keep committed rows available across Home, Reader and filter changes. Check for actual file changes before automatic scans and swap in replacement rows together.
- Restore Library from a checked SD snapshot. Defer history and per-book badge reads until after first paint, resume interrupted catalog loads, and keep the list visible during Readest updates.
- Reuse the Library check and visible cover pixels across visits. Opening an indexed book for the first time no longer requests a catalog rebuild.
- Keep highlight controls in place while saving, changing color and resizing. Remove the highlight toolbar Undo button.

### Changed

- Sort separately by percentage read or estimated time left. Each sort row has ascending and descending buttons. Unknown estimates stay last.
- Toggle directly between the 3 x 3 grid and List. Saved 2 x 3 layouts open in 3 x 3.

- Start on Priority the first time, then restore the last view, status, page and sort. Finished books can stay in Priority.
- Use one toolbar above larger covers and the existing bottom navigation. Tap a numbered ribbon, then a destination. Hold the star for collections, time filters, duplicates, hidden books, badges and diagnostics.
- Reuse catalog rows and sort indexes across visits. Read changed metadata on refresh and prefetch covers on adjacent pages during idle time.
- Track ten distinct EPUB pages for Reading, with manual status overrides and a local recovery copy. Tap a highlight count for clippings or hold a cover for actions and details.

## 2026-12-25

### Fixed

- Preserve strike spans when a stylesheet is missing, keep the line through nested emphasis, center the stroke in headings and rebuild previously cached pages.

- Show Match or Review on book covers only for explicit Readest decisions. Keep skipped and unavailable changes in history, refresh the Library when results change, and save the outcome after a position preview.

- Tap the top-bar battery icon or percentage to open Battery Analysis. Back returns to the previous screen. Remove the Battery tile and bottom shortcut while preserving existing app positions.

- Keep color taps on the selected highlight during repaint and background saves. A missing word map no longer launches Edit when a save completes.

- Preserve CSS strikethrough with EPUB styling on or off. Rebuild cached pages automatically.

- Respect Sync on open when reopening an EPUB, even after a cancelled first sync or a pending review. Manual sync remains available.
- Add Battery to the shared bottom bar and keep the chart and paging controls above it.

- X4 Pro now waits for a stable power-button release before arming wake and holds touchscreen reset low when cutting touch power.

### Changed

- Battery Logging turns on once for diagnostics. You can turn it off in settings. The wake column of /battery_log.csv includes the reset and hardware wake causes.

### Library

- Open Library in newest-first order. A book found on a later scan comes ahead of older arrivals even when a transfer preserved the original file date.
- Reconcile card changes automatically on Library entry. Refresh walks the card and rebuilds the visible list. Opening an EPUB from Browse also flags the catalogue for reconciliation.
- Include zero-progress books in Recently Opened. Recheck reading status for Finished and Unfinished, and hide missing or finished entries in Priority.
- Use matching filenames when generating and displaying EPUB thumbnails. Retry older missing-cover markers.

### X4 Pro sleep

- Stop borrowed Wi-Fi before flushing storage. Retry a failed card flush three times, including after Readest sleep sync. If the card still cannot save, return to Home with an error and keep the card powered.
- Use light sleep when Power remains pressed. Clear temporary wake sources before arming the power button, restart on wake setup failure and shut down the frontlight on isolated startup screens.

### Home > Power

- Select an hour, a range of hours or an entire local day to see the battery graph and ranked estimates. Use the date arrows to review earlier days.
- Attribute observed battery loss to the foreground activity. Show charging and Wi-Fi time separately. Divide sleep readings across hours by duration without waking the reader, and skip discontinuities such as unexpected resets.
- Battery Logging controls the history. Up to two 32 KiB files are stored locally without book titles. Power occupies an unused slot on existing Home screens.
