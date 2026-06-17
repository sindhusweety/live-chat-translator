# Chrome Extension -- planned

Planned approach: Manifest V3 content script that reads the DOM of
web-based chat clients (e.g. WhatsApp Web) on pages the user has
granted the extension access to, and overlays/replaces text with a
translation. Calls out to a local instance of `core/translator_core`
(via the optional FastAPI server) or a WASM-compiled translation model
for fully offline operation in-browser.

Not yet implemented.
