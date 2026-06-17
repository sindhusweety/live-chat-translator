# Desktop (Windows / Ubuntu) -- planned

Planned stack:
- `mss` for screen-region capture (cross-platform, open-source)
- `pytesseract` (Tesseract OCR) for extracting text from the captured region
- `PyQt6` for the overlay window and tray app
- Calls the shared `core/translator_core` engine directly (in-process,
  same package used by the Android app via Chaquopy)

Not yet implemented.
