# Contributing to DhunPlay

Thank you for contributing to DhunPlay!

## Guidelines

1. **Honest integrations only**: Never add ad-blocking, DRM/subscription bypasses, unauthorized stream extraction, or fake/placeholder trending data.
2. **Keep resolver pure Kotlin**: `UrlValidator`, `MediaTypeDetector`, and `PlaybackQueue` should avoid Android framework dependencies so JVM unit tests remain fast.
3. **Protect secrets**: Never commit API keys, OAuth client secrets, keystores, or `local.properties`.
4. **Add tests**: Every new provider adapter, URL pattern, or queue behavior must include JUnit tests.
5. **Handle all states**: UI screens must handle loading, empty, success, and actionable error states.

## Adding a New Media Provider

1. Add an entry to `ProviderType` in `domain/model/MediaModels.kt`.
2. Add allowlisted hostnames to `UrlValidator.kt` and ID/type parsing to `MediaTypeDetector.kt`.
3. Implement `MediaProvider` under `providers/<name>/<Name>Provider.kt`.
4. Bind it with `@Binds @IntoSet` inside `ProviderBindingModule` in `di/AppModules.kt`.
5. Add unit tests for URL validation, detection, and resolution.
