package id.kickoff.app.util

private const val HOST = "https://bola.catatan.dpdns.org"

fun logoUrl(path: String?): String? = when {
    path.isNullOrBlank() -> null
    path.startsWith("http") -> path
    path.startsWith("/") -> HOST + path
    else -> "$HOST/$path"
}
