package id.kickoff.app.data.repo

import id.kickoff.app.data.remote.KickoffApi
import id.kickoff.app.domain.TeamInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** Daftar semua tim dari API, di-cache di memori untuk pencarian. */
@Singleton
class TeamDirectory @Inject constructor(private val api: KickoffApi) {
    private var cache: List<TeamInfo>? = null
    private val mutex = Mutex()

    private suspend fun all(): List<TeamInfo> = mutex.withLock {
        cache ?: api.teams().data
            .map { TeamInfo(it.name, it.logo, it.league) }
            .also { cache = it }
    }

    suspend fun search(query: String): List<TeamInfo> {
        val q = query.trim()
        if (q.length < 2) return emptyList()
        val list = try {
            all()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
        return list.filter { it.name.contains(q, ignoreCase = true) }
    }

    fun clear() {
        cache = null
    }
}
