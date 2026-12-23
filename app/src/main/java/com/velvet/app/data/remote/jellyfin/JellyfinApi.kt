package com.velvet.app.data.remote.jellyfin

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface JellyfinApi {

    @GET("System/Info/Public")
    suspend fun getPublicSystemInfo(): PublicSystemInfo

    @POST("Users/AuthenticateByName")
    suspend fun authenticateByName(
        @Body request: AuthenticateByNameRequest,
    ): AuthResponse

    @POST("Sessions/Logout")
    suspend fun logoutSession()

    @GET("QuickConnect/Enabled")
    suspend fun isQuickConnectEnabled(): Boolean

    @POST("QuickConnect/Initiate")
    suspend fun initiateQuickConnect(): QuickConnectResult

    @GET("QuickConnect/Connect")
    suspend fun pollQuickConnect(
        @Query("secret") secret: String,
    ): QuickConnectResult

    @POST("Users/AuthenticateWithQuickConnect")
    suspend fun authenticateWithQuickConnect(
        @Body request: QuickConnectAuthRequest,
    ): AuthResponse

    @POST("QuickConnect/Authorize")
    suspend fun authorizeQuickConnect(
        @Query("code") code: String,
    ): Boolean

    @GET("Users/{userId}/Views")
    suspend fun getUserViews(
        @Path("userId") userId: String,
    ): ItemsResponse

    @GET("Users/{userId}/Items/Resume")
    suspend fun getResumeItems(
        @Path("userId") userId: String,
        @Query("Limit") limit: Int = 16,
        @Query("Recursive") recursive: Boolean = true,
        @Query("Fields") fields: String = DEFAULT_FIELDS,
        @Query("MediaTypes") mediaTypes: String = "Video",
    ): ItemsResponse

    @GET("Shows/NextUp")
    suspend fun getNextUp(
        @Query("UserId") userId: String,
        @Query("Limit") limit: Int = 16,
        @Query("Fields") fields: String = DEFAULT_FIELDS,
    ): ItemsResponse

    @GET("Users/{userId}/Items/Latest")
    suspend fun getLatestItems(
        @Path("userId") userId: String,
        @Query("ParentId") parentId: String? = null,
        @Query("Limit") limit: Int = 18,
        @Query("Fields") fields: String = DEFAULT_FIELDS,
        @Query("EnableImages") enableImages: Boolean = true,
    ): List<BaseItemDto>

    @GET("Users/{userId}/Items")
    suspend fun getItems(
        @Path("userId") userId: String,
        @Query("ParentId") parentId: String? = null,
        @Query("IncludeItemTypes") includeItemTypes: String? = null,
        @Query("SearchTerm") searchTerm: String? = null,
        @Query("Genres") genres: String? = null,
        @Query("SortBy") sortBy: String = "DateCreated,SortName",
        @Query("SortOrder") sortOrder: String = "Descending",
        @Query("Recursive") recursive: Boolean = true,
        @Query("StartIndex") startIndex: Int = 0,
        @Query("Limit") limit: Int = 40,
        @Query("Fields") fields: String = DEFAULT_FIELDS,
    ): ItemsResponse

    @GET("Users/{userId}/Items/{itemId}")
    suspend fun getItemDetail(
        @Path("userId") userId: String,
        @Path("itemId") itemId: String,
    ): BaseItemDto

    @GET("Shows/{seriesId}/Seasons")
    suspend fun getSeasons(
        @Path("seriesId") seriesId: String,
        @Query("UserId") userId: String,
        @Query("Fields") fields: String = DEFAULT_FIELDS,
    ): ItemsResponse

    @GET("Shows/{seriesId}/Episodes")
    suspend fun getEpisodes(
        @Path("seriesId") seriesId: String,
        @Query("UserId") userId: String,
        @Query("SeasonId") seasonId: String? = null,
        @Query("Fields") fields: String = DEFAULT_FIELDS,
    ): ItemsResponse

    @POST("Items/{itemId}/PlaybackInfo")
    suspend fun getPlaybackInfo(
        @Path("itemId") itemId: String,
        @Query("UserId") userId: String,
        @Body request: PlaybackInfoRequest,
    ): PlaybackInfoResponse

    @POST("Sessions/Playing")
    suspend fun reportPlaybackStart(@Body body: PlaybackStartInfo)

    @POST("Sessions/Playing/Progress")
    suspend fun reportPlaybackProgress(@Body body: PlaybackStartInfo)

    @POST("Sessions/Playing/Stopped")
    suspend fun reportPlaybackStopped(@Body body: PlaybackStopInfo)

    @DELETE("Videos/ActiveEncodings")
    suspend fun stopActiveEncodings(
        @Query("deviceId") deviceId: String,
        @Query("playSessionId") playSessionId: String,
    )

    @POST("Users/{userId}/PlayedItems/{itemId}")
    suspend fun markPlayed(
        @Path("userId") userId: String,
        @Path("itemId") itemId: String,
    ): UserItemDataDto

    @DELETE("Users/{userId}/PlayedItems/{itemId}")
    suspend fun markUnplayed(
        @Path("userId") userId: String,
        @Path("itemId") itemId: String,
    ): UserItemDataDto

    @POST("Users/{userId}/FavoriteItems/{itemId}")
    suspend fun markFavorite(
        @Path("userId") userId: String,
        @Path("itemId") itemId: String,
    ): UserItemDataDto

    @DELETE("Users/{userId}/FavoriteItems/{itemId}")
    suspend fun unmarkFavorite(
        @Path("userId") userId: String,
        @Path("itemId") itemId: String,
    ): UserItemDataDto

    companion object {
        const val DEFAULT_FIELDS = "Overview,Genres,PrimaryImageAspectRatio,DateCreated,MediaSources,MediaStreams,People,Studios,Taglines,ChildCount"
    }
}
