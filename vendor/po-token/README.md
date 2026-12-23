# NewPipe po_token implementation (reference)

YouTube refuses stream URLs that carry no playback attestation token (po_token).
These files are NewPipe's implementation, copied from TeamNewPipe/NewPipe (dev, GPLv3)
so the provider can be ported into وتر without the NewPipe app around it.

- `po_token.html` belongs in `app/src/main/assets/`.
- `PoTokenWebView` runs BotGuard inside a hidden WebView and returns the token.
- `PoTokenProviderImpl` implements `org.schabi.newpipe.extractor.services.youtube.PoTokenProvider`.

Port notes: replace `org.schabi.newpipe.App` with the app context, `DeviceUtils` with a
WebView availability check, `DownloaderImpl` with `Net.client`, and drop anything that
depends on the NewPipe app module.

## What the pinned extractor does and does not do

Checked on 2026-12-23 against `v0.27.2` and `dev`:

- `PoTokenProvider` / `PoTokenResult` exist in the extractor API, but
  `YoutubeParsingHelper` and `YoutubeStreamExtractor` contain no `po_token` handling,
  so a provider handed to the extractor is not consumed when a stream is requested.

That leaves one route that does not depend on extractor support: obtain the token
ourselves with `PoTokenWebView`, then append it to the audio URL before playback
(`&pot=<token>`), keeping the visitor data the token was minted for. Verify with a real
track that the URL then returns 200 with audio bytes instead of 403.
