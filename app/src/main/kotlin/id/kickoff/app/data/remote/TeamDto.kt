package id.kickoff.app.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class TeamDto(
    val name: String,
    val league: String = "",
    val logo: String? = null,
)

@Serializable
data class TeamsResponse(val data: List<TeamDto> = emptyList())
