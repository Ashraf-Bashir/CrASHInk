# crASHink 2.1.0

## 2026-12-25

### Fixed

- X4 Pro now waits for a stable power-button release before arming wake and holds touchscreen reset low when cutting touch power.

### Changed

- Battery Logging turns on once for diagnostics. You can turn it off in settings. The wake column of /battery_log.csv includes the reset and hardware wake causes.

### Library

- Open Library in newest-first order. A book found on a later scan comes ahead of older arrivals even when a transfer preserved the original file date.
- Reconcile card changes automatically on Library entry. Refresh walks the card and rebuilds the visible list. Opening an EPUB from Browse also flags the catalogue for reconciliation.
- Include zero-progress books in Recently Opened. Recheck reading status for Finished and Unfinished, and hide missing or finished entries in Priority.
- Use matching filenames when generating and displaying EPUB thumbnails. Retry older missing-cover markers.
