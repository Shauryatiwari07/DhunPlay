package com.dhunplay.app.providers.youtube

import com.dhunplay.app.data.remote.OEmbedApiService
import com.dhunplay.app.data.remote.YouTubeApiService
import com.dhunplay.app.domain.model.MediaResult
import com.dhunplay.app.providers.ProviderCredentials
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class YouTubeProviderTest {

    private lateinit var server: MockWebServer
    private lateinit var ytApi: YouTubeApiService
    private lateinit var oEmbedApi: OEmbedApiService
    private lateinit var credentials: ProviderCredentials
    private lateinit var provider: YouTubeProvider

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        ytApi = retrofit.create(YouTubeApiService::class.java)
        oEmbedApi = retrofit.create(OEmbedApiService::class.java)
        credentials = mockk {
            every { getYouTubeApiKey() } returns "TEST_KEY"
        }
        provider = YouTubeProvider(oEmbedApi, ytApi, credentials)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `parses ISO-8601 durations accurately`() {
        assertEquals(0L, provider.parseIsoDurationMs(null))
        assertEquals(45_000L, provider.parseIsoDurationMs("PT45S"))
        assertEquals(215_000L, provider.parseIsoDurationMs("PT3M35S"))
        assertEquals(3_723_000L, provider.parseIsoDurationMs("PT1H2M3S"))
    }

    @Test
    fun `caches popular chart responses and exposes nextPageToken`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "nextPageToken": "PAGE_2",
                  "items": [
                    {
                      "id": "dQw4w9WgXcQ",
                      "snippet": {
                        "title": "Sample Music Video",
                        "channelTitle": "Sample Artist",
                        "thumbnails": { "high": { "url": "https://img.example/hq.jpg" } }
                      },
                      "contentDetails": { "duration": "PT3M33S" },
                      "status": { "embeddable": true }
                    }
                  ]
                }
                """.trimIndent()
            )
        )

        val first = provider.fetchPopularVideos(regionCode = "IN")
        assertTrue(first.isSuccess)
        assertEquals("PAGE_2", first.getOrNull()?.nextPageToken)
        assertFalse(first.getOrNull()!!.fromCache)
        assertEquals(1, server.requestCount)

        val second = provider.fetchPopularVideos(regionCode = "IN")
        assertTrue(second.isSuccess)
        assertTrue(second.getOrNull()!!.fromCache)
        assertEquals(1, server.requestCount) // Served from TTL cache
    }

    @Test
    fun `marks non-embeddable video as ExternalOnly when Data API reports embeddable false`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "items": [
                    {
                      "id": "dQw4w9WgXcQ",
                      "snippet": {
                        "title": "Blocked Embed Video",
                        "channelTitle": "Label"
                      },
                      "contentDetails": { "duration": "PT4M00S" },
                      "status": { "embeddable": false }
                    }
                  ]
                }
                """.trimIndent()
            )
        )

        val res = provider.resolve("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertTrue(res is MediaResult.ExternalOnly)
    }

    @Test
    fun `returns meaningful error on HTTP 403 quota exceeded`() = runTest {
        server.enqueue(MockResponse().setResponseCode(403))
        val res = provider.fetchMusicVideos(regionCode = "US")
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull()?.message?.contains("quota", ignoreCase = true) == true)
    }
}
