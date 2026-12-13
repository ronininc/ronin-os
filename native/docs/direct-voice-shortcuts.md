# Direct voice from Ronin OS

Ronin OS is the Android launcher. `Open Kingmaker` keeps the conversation in Ronin and uses the matched, authenticated Studio connection. When voice is enabled and the microphone is already permitted, it reopens the local listener. Kingmaker is the single point of contact; the Studio owns delegation.

`Open Muse` and `Open Grok Bot` release Ronin's speech recognizer and hand off to the installed provider's configured direct voice link. AI backend settings hold the provider app package and call link; no prompt, file, credential, or prior conversation is passed, and there is no text API, browser, or Studio fallback. With no route, Ronin says so rather than opening the app home screen.

Live Pixel acceptance:
1. Sign in to each provider on the Pixel with your existing account.
2. Verify the provider supports a direct Android call entry point, not simply its chat or home activity.
3. Say each open command. Verify the app shows a live call and responds to a fresh spoken turn. Verify each transition only uses the selected app.
4. Return to Ronin, open Kingmaker and verify a fresh Studio response. Verify no Studio transcript reached a cloud runtime.

Official references: [Meta's Muse voice announcement](https://about.fb.com/news/2026/11/introducing-muse-ai-voice-expressive-avatars), [Grok Bot mobile voice instructions](https://docs.grok.com/grok-bot/mobile), [Grok Bot deep links](https://docs.grok.com/grok-bot/deep-links). These confirm voice inside the provider apps but do not identify a public Android voice-start link. Do not reuse a message or plugin link as a call link. No direct call has been verified on the Pixel. Dot remains deferred to an account-authorized CRM route.
