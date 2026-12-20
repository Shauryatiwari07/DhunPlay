package com.dhunplay.app.providers

import com.dhunplay.app.domain.model.ProviderType
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProviderRegistry @Inject constructor(
    providers: Set<@JvmSuppressWildcards MediaProvider>
) {
    private val providerMap: Map<ProviderType, MediaProvider> =
        providers.associateBy { it.type }

    fun getProvider(type: ProviderType): MediaProvider? = providerMap[type]

    fun findProviderForUrl(url: String): MediaProvider? {
        return providerMap.values.firstOrNull { it.canHandle(url) }
    }

    fun registeredProviders(): List<ProviderType> =
        providerMap.keys.sortedBy { it.ordinal }
}
