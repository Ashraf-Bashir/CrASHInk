# CrASHInk patches for CrossInk v2.1.0

This active series is pinned to CrossInk `1a79aeb7d328e44574613245a56668b8608ec906`
and FreeInk SDK `f588436f25c226d4d9e9de53ab042d1871a885ac`.
Apply the 28 firmware patches in filename order, then the four `sdk/` patches
in the SDK checkout. Check `SHA256SUMS` before applying. The 1.6.1 and 2.0.0
series are independent and unchanged.

| Patch | Ownership |
| --- | --- |
| 0000 | Settings and branding |
| 0001 | SD storage and migration |
| 0002 | Status bar |
| 0003 | Buttons and gestures |
| 0004 | Typography, EPUB layout, and reading profiles |
| 0005 | Clippings, highlight styles, and popup controls |
| 0006 | Readest sync and review |
| 0007 | Chapter index and reader navigation |
| 0008 | Book images |
| 0009 | Frontlight and borders |
| 0010 | Library, covers, filters, and priority reading |
| 0011 | Power and sleep |
| 0012 | SD firmware updates |
| 0013 | Workflowy |
| 0014 | Background work |
| 0015 | Wi-Fi firmware receiver and signing trust |
| 0016 | Text anti-aliasing |
| 0017 | Shared reader and application wiring |
| 0024 | Visual-order clipping ribbons and drag sampling (requires SDK 0004; integrates prior RTL and input patches) |
| 0025 | Mixed-direction MiniBidi bracket and token ordering (new bidi engine domain, after final layout cache patches) |
| 0026 | Complete reading profile persistence and restore across typography, image, and border settings |
| 0027 | Footnote extraction direction, right-aligned RTL popup and stable mixed-language wrapping and directional pager |
| SDK 0001 | Grayscale display |
| SDK 0002 | Authenticated HTTPS |
| SDK 0003 | Text anti-aliasing and X4 Pro refresh behavior |
| SDK 0004 | Single-contact release coordinate |

Fold fixes, refinements, and tests into their owning patch. Do not retain
intermediate workarounds, rollback patches, or one-off follow-up patches in
the active series. Use the shared integration patch for files that connect
several feature domains. If a truly new domain needs its own patch, document
its ownership and why it cannot join the existing series.

Check that both firmware and SDK patches reapply to their pinned upstreams.
For a consolidation-only change, compare the complete before and after Git
source trees. Update the checksums, then test on the X4 Pro simulator before
building and signing the device firmware.

The disposable shelf-v2 snapshot adds a 32-bit page count and a one-byte estimate flag after each remaining time. It replaces the v1 projection on first use without changing reading progress. Missing counts are indexed on the cover worker, visible books first. When the EPUB has no reference pagination, 250 body words count as one estimated page. Pace uses recent reading samples, then lifetime seconds per page, then 200 words per minute until history exists.
