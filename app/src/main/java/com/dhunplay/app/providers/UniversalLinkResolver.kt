package com.dhunplay.app.providers

import com.dhunplay.app.domain.model.MediaResult
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.ResolutionError
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UniversalLinkResolver @Inject constructor(
    private val providerRegistry: ProviderRegistry
) {
    suspend fun resolve(rawInput: String): MediaResult {
        val validation = UrlValidator.validate(rawInput)
        val validated = when (validation) {
            is UrlValidationResult.InvalidFormat -> {
                return MediaResult.Unsupported(
                    url = rawInput.trim(),
                    provider = ProviderType.UNKNOWN,
                    error = ResolutionError.InvalidUrl
                )
            }
            is UrlValidationResult.UnknownProvider -> {
                return MediaResult.Unsupported(
                    url = rawInput.trim(),
                    provider = ProviderType.UNKNOWN,
                    error = ResolutionError.UnknownProvider
                )
            }
            is UrlValidationResult.Valid -> validation.url
        }

        val provider = providerRegistry.getProvider(validated.provider)
            ?: providerRegistry.findProviderForUrl(validated.normalized)
            ?: return MediaResult.Unsupported(
                url = validated.normalized,
                provider = validated.provider,
                error = ResolutionError.UnknownProvider
            )

        return try {
            withTimeout(RESOLUTION_TIMEOUT_MS) {
                provider.resolve(validated.normalized)
            }
        } catch (_: TimeoutCancellationException) {
            MediaResult.Failed(
                url = validated.normalized,
                provider = validated.provider,
                error = ResolutionError.NetworkError("Request timed out. Check your connection and try again."),
                retryable = true
            )
        } catch (ex: IOException) {
            MediaResult.Failed(
                url = validated.normalized,
                provider = validated.provider,
                error = ResolutionError.NetworkError(ex.message),
                retryable = true
            )
        } catch (ex: Exception) {
            MediaResult.Failed(
                url = validated.normalized,
                provider = validated.provider,
                error = ResolutionError.Unknown(ex.message ?: "Unexpected error while resolving link."),
                retryable = true
            )
        }
    }

    companion object {
        const val RESOLUTION_TIMEOUT_MS = 12_000L
    }
}
