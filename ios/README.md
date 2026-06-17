# iOS (planned)

iOS does not allow any app to read another app's screen contents, even
with user permission -- this is enforced by Apple's sandboxing and
applies to every app in the App Store, not just this one. So the
Android "overlay on top of any app" model is not possible here.

The realistic iOS approach, planned next, is two extensions:

1. **Custom Keyboard Extension** -- replaces the system keyboard. When
   the user types in WhatsApp/Snapchat/etc., this keyboard can
   translate what they're typing before sending (outgoing messages).
2. **Share Extension** -- user selects/copies a received message and
   taps Share > Live Chat Translator to get a translation back
   (incoming messages, manually triggered per message).

Both will call into the same translation approach used elsewhere in
this repo, ported to Swift or via a bundled Python runtime, to keep
behavior consistent across platforms.
