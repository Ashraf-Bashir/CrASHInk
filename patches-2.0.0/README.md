# CrASHInk patches for CrossInk v2.0.0

This active series is pinned to CrossInk `2cdd6117568c8877c3180d5fac8d5b20e55d1ac7`
and FreeInk SDK `f7fa9b6871192ea27d8aa37a03beaa749462c3ab`.
Apply the 18 firmware patches in filename order, then the three `sdk/` patches
in the SDK checkout. Check `SHA256SUMS` before applying. The archived 1.6.1
series is independent and unchanged.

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
| SDK 0001 | Grayscale display |
| SDK 0002 | Authenticated HTTPS |
| SDK 0003 | Text anti-aliasing and X4 Pro refresh behavior |

Fold fixes, refinements, and tests into their owning patch. Do not retain
intermediate workarounds, rollback patches, or one-off follow-up patches in
the active series. Use the shared integration patch for files that connect
several feature domains. If a truly new domain needs its own patch, document
its ownership and why it cannot join the existing series.

Check that both firmware and SDK patches reapply to their pinned upstreams.
For a consolidation-only change, compare the complete before and after Git
source trees. Update the checksums, then test on the X4 Pro simulator before
building and signing the device firmware.
