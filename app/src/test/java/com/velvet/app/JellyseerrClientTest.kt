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

    @Test
    fun `jellyseerr request queue resolves Na fila, Download em andamento with progress & ETA, and Concluído`() = runTest {
        val server = MockWebServer()
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "results": [
                    {
                      "id": 101,
                      "status": 2,
                      "type": "movie",
                      "is4k": false,
                      "media": {
                        "id": 1,
                        "tmdbId": 550,
                        "status": 3,
                        "mediaType": "movie",
                        "downloadStatus": [
                          {
                            "size": 4000000000,
                            "sizeLeft": 1500000000,
                            "status": "downloading",
                            "timeLeft": "00:14:22",
                            "title": "Fight Club (1999)"
                          }
                        ]
                      }
                    },
                    {
                      "id": 102,
                      "status": 2,
                      "type": "movie",
                      "is4k": false,
                      "media": {
                        "id": 2,
                        "tmdbId": 603,
                        "status": 2,
                        "mediaType": "movie",
                        "downloadStatus": []
                      }
                    },
                    {
                      "id": 103,
                      "status": 2,
                      "type": "movie",
                      "is4k": false,
                      "media": {
                        "id": 3,
                        "tmdbId": 680,
                        "status": 5,
                        "mediaType": "movie",
                        "downloadStatus": []
                      }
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

            val reqs = api.getRequests().results
            assertEquals(3, reqs.size)

            // Downloading
            assertEquals("Download em andamento", reqs[0].resolveQueueState().label)
            assertEquals(0.625f, reqs[0].resolveProgressFraction()!!, 0.001f)
            assertEquals("~14 min restantes", reqs[0].resolveEtaLabel())

            // Queued
            assertEquals("Na fila", reqs[1].resolveQueueState().label)
            assertEquals(0f, reqs[1].resolveProgressFraction()!!, 0.001f)

            // Completed
            assertEquals("Concluído", reqs[2].resolveQueueState().label)
            assertEquals(1f, reqs[2].resolveProgressFraction()!!, 0.001f)

            // ETA formatter edge cases
            assertEquals(
                "~1h 25min restantes",
                com.velvet.app.data.remote.jellyseerr.JellyseerrDownloadFormatter.formatEta("01:25:10", null),
            )
            assertEquals(
                "~1d 2h restantes",
                com.velvet.app.data.remote.jellyseerr.JellyseerrDownloadFormatter.formatEta("1.02:15:00", null),
            )
        } finally {
            server.shutdown()
        }
    }
}
