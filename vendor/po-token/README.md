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
