package com.velvet.app

import com.velvet.app.data.remote.jellyseerr.JellyseerrApi
import com.velvet.app.data.repository.JellyseerrRepository
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class JellyseerrClientTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        explicitNulls = false
    }

    @Test
    fun `extracts connect_sid session cookie cleanly`() {
        val cookie = JellyseerrRepository.extractSessionCookie(
            listOf(
                "connect.sid=s%3Aabc123.xyz; Path=/; HttpOnly; SameSite=Lax",
                "other=val; Path=/",
            ),
        )
        assertEquals("connect.sid=s%3Aabc123.xyz; other=val", cookie)
    }

    @Test
    fun `jellyseerr discover response parses movies and series with status badges`() = runTest {
        val server = MockWebServer()
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "page": 1,
                  "totalPages": 10,
                  "totalResults": 200,
                  "results": [
                    {
                      "id": 693134,
                      "mediaType": "movie",
                      "title": "Duna: Parte Dois",
                      "releaseDate": "2024-02-27",
                      "voteAverage": 8.3,
                      "posterPath": "/dune2.jpg",
                      "mediaInfo": { "status": 5 }
                    },
                    {
                      "id": 1396,
                      "mediaType": "tv",
                      "name": "Breaking Bad",
                      "firstAirDate": "2008-01-20",
                      "voteAverage": 8.9,
                      "mediaInfo": { "status": 3 }
                    }
                  ]
                }
                """.trimIndent(),
            ),
        )
        server.start()
        try {
            val api = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .client(OkHttpClient())
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(JellyseerrApi::class.java)

            val resp = api.getTrending()
            assertEquals(2, resp.results.size)
            assertEquals("Duna: Parte Dois", resp.results[0].displayTitle)
            assertEquals("2024", resp.results[0].year)
            assertEquals("Disponível", resp.results[0].availabilityLabel)
            assertTrue(resp.results[0].posterFullUrl!!.contains("image.tmdb.org"))

            assertEquals("Breaking Bad", resp.results[1].displayTitle)
            assertEquals("tv", resp.results[1].resolvedMediaType)
            assertEquals("Baixando", resp.results[1].availabilityLabel)
        } finally {
            server.shutdown()
        }
    }
}
