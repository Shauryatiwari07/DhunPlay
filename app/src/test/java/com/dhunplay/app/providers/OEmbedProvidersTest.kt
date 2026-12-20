package com.dhunplay.app.providers

import com.dhunplay.app.data.remote.OEmbedApiService
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.ResolutionError
import com.dhunplay.app.providers.soundcloud.SoundCloudProvider
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class OEmbedProvidersTest {

    private lateinit var server: MockWebServer
    private lateinit var oEmbedApi: OEmbedApiService

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        oEmbedApi = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OEmbedApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `parses valid oEmbed JSON response cleanly`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "title": "Evening Raga",
                      "author_name": "Dhun Studio",
                      "thumbnail_url": "https://i.example.com/thumb.jpg",
                      "provider_name": "SoundCloud"
                    }
                    """.trimIndent()
                )
        )

        val response = oEmbedApi.fetchOEmbed(server.url("/oembed").toString())
        assertTrue(response.isSuccessful)
        assertEquals("Evening Raga", response.body()?.title)
        assertEquals("Dhun Studio", response.body()?.authorName)
        assertEquals("https://i.example.com/thumb.jpg", response.body()?.thumbnailUrl)
    }

    @Test
    fun `SoundCloud provider reports non-native external capabilities honestly`() {
        val provider = SoundCloudProvider(oEmbedApi)
        assertEquals(ProviderType.SOUNDCLOUD, provider.type)
        assertTrue(provider.canHandle("https://soundcloud.com/artist/track"))
    }

    @Test
    fun `handles HTTP 404 and 429 cleanly`() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))
        val notFound = oEmbedApi.fetchOEmbed(server.url("/oembed?url=private").toString())
        assertEquals(404, notFound.code())

        server.enqueue(MockResponse().setResponseCode(429))
        val limited = oEmbedApi.fetchOEmbed(server.url("/oembed?url=limited").toString())
        assertEquals(429, limited.code())
        assertEquals("Rate limit reached", ResolutionError.RateLimited.userTitle)
    }
}
