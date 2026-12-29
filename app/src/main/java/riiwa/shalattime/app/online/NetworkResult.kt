package riiwa.shalattime.app.online

import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Result of a network call (0.0.5). Before 0.0.5 every client
 * swallowed failures to `null` and every caller fell back silently —
 * stale data with no way to tell the user anything was wrong. Now the
 * reason travels with the result so the UI can show an error state
 * with retry instead of showing stale data or nothing.
 *
 * Reason codes (stable, user-facing text lives in strings.xml):
 * "no_network" (DNS / unreachable host), "timeout", "http_<code>"
 * (e.g. http_406 — Overpass blocks this VM's egress IP), "parse_error",
 * "empty" (200 but no usable payload).
 */
sealed class NetworkResult<out T> {
    data class Success<T>(val value: T) : NetworkResult<T>()
    data class Failure(val reason: String) : NetworkResult<Nothing>()
}

/** Map a thrown exception / HTTP status to a stable reason code. */
fun networkReason(e: Exception?, httpCode: Int = 0): String = when {
    httpCode != 0 -> "http_$httpCode"
    e is UnknownHostException -> "no_network"
    e is SocketTimeoutException -> "timeout"
    e is java.io.IOException -> "no_network"
    else -> "network_error"
}

/** Human-readable form of a reason code, for error messages. */
fun reasonLabel(reason: String): String = when {
    reason == "no_network" -> "no network"
    reason == "timeout" -> "timed out"
    reason == "parse_error" -> "bad response"
    reason == "empty" -> "empty response"
    reason == "network_error" -> "network error"
    reason.startsWith("http_") -> "server error (${reason.removePrefix("http_")})"
    else -> reason
}
