package com.velvet.app.data.remote.jellyseerr

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface JellyseerrApi {

    @GET("api/v1/status")
    suspend fun getStatus(): JellyseerrStatusResponse

    @POST("api/v1/auth/jellyfin")
    suspend fun loginWithJellyfin(
        @Body request: JellyseerrJellyfinLoginRequest,
    ): Response<JellyseerrUser>

    @POST("api/v1/auth/local")
    suspend fun loginLocal(
        @Body request: JellyseerrLocalLoginRequest,
    ): Response<JellyseerrUser>

    @GET("api/v1/auth/me")
    suspend fun getMe(): JellyseerrUser

    @GET("api/v1/discover/trending")
    suspend fun getTrending(
        @Query("page") page: Int = 1,
        @Query("language") language: String = "pt-BR",
    ): JellyseerrPagedResponse<JellyseerrMediaItem>

    @GET("api/v1/discover/movies")
    suspend fun getPopularMovies(
        @Query("page") page: Int = 1,
        @Query("language") language: String = "pt-BR",
    ): JellyseerrPagedResponse<JellyseerrMediaItem>

    @GET("api/v1/discover/tv")
    suspend fun getPopularTv(
        @Query("page") page: Int = 1,
        @Query("language") language: String = "pt-BR",
    ): JellyseerrPagedResponse<JellyseerrMediaItem>

    @GET("api/v1/discover/movies/upcoming")
    suspend fun getUpcomingMovies(
        @Query("page") page: Int = 1,
        @Query("language") language: String = "pt-BR",
    ): JellyseerrPagedResponse<JellyseerrMediaItem>

    @GET("api/v1/search")
    suspend fun search(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("language") language: String = "pt-BR",
    ): JellyseerrPagedResponse<JellyseerrMediaItem>

    @GET("api/v1/movie/{movieId}")
    suspend fun getMovieDetail(
        @Path("movieId") movieId: Int,
        @Query("language") language: String = "pt-BR",
    ): JellyseerrMediaDetail

    @GET("api/v1/tv/{tvId}")
    suspend fun getTvDetail(
        @Path("tvId") tvId: Int,
        @Query("language") language: String = "pt-BR",
    ): JellyseerrMediaDetail

    @POST("api/v1/request")
    suspend fun createRequest(
        @Body request: JellyseerrCreateRequest,
    ): JellyseerrRequestRecord

    @GET("api/v1/request")
    suspend fun getRequests(
        @Query("take") take: Int = 30,
        @Query("skip") skip: Int = 0,
        @Query("sort") sort: String = "added",
    ): JellyseerrRequestListResponse
}
