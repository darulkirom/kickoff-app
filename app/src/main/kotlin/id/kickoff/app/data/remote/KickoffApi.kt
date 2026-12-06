package id.kickoff.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface KickoffApi {

    @GET("matches")
    suspend fun matches(
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("league") league: String? = null,
        @Query("team") team: String? = null,
        @Query("status") status: String? = null,
        @Query("tz") tz: Int = 0,
        @Query("limit") limit: Int = 1000,
    ): MatchesResponse

    @GET("leagues")
    suspend fun leagues(): LeaguesResponse

    @GET("standings")
    suspend fun standings(@Query("league") league: String): StandingsResponse

    @GET("teams")
    suspend fun teams(@Query("league") league: String? = null): TeamsResponse

    companion object {
        const val BASE_URL = "https://bola.catatan.dpdns.org/"
    }
}
