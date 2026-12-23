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

## Correction: the extractor does support a provider

`YoutubeStreamExtractor.setPoTokenProvider(PoTokenProvider)` exists in v0.27.2
(`services/youtube/extractors/YoutubeStreamExtractor.java`, line ~1597). With a provider set,
the extractor appends `&pot=<token>` to the stream URL itself. So the route is:

1. Port these files into `com.anir.watar.player.potoken`, keeping the package names of the
   extractor classes they import.
2. Replace `org.schabi.newpipe.App` with a small holder for the application context,
   `DeviceUtils.supportsWebView()` with `WebViewFeature.isFeatureSupported(...)`,
   and `DownloaderImpl` with `Net.client`.
3. Put `po_token.html` in `app/src/main/assets/`.
4. Call `YoutubeStreamExtractor.setPoTokenProvider(PoTokenProviderImpl)` once, at startup
   (for example in `Net.init()`), before any stream is resolved.
5. Deps needed by the port: `androidx.webkit`, `io.reactivex.rxjava3:rxjava3-android`,
   `com.squareup.okio:okio`, `com.grack:nanojson`.

## Build note

`NewPipeExtractor v0.27.2` is compiled with Kotlin 2.5.0 metadata, and this project builds with
Kotlin 2.2.21, so the build fails with "Module was compiled with an incompatible version of
Kotlin" until the project's Kotlin (and therefore the Compose compiler plugin) is moved to
2.5.0. The dependency is back on v0.27.1, which compiles, and `setPoTokenProvider` exists there
as well. Try the upgrade in its own commit so a failure cannot block a release.
