package dev.aprax.tokenharbor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val BASE_URL = "http://127.0.0.1:18765"

 data class ServerStatus(
    val running: Boolean,
    val pid: Int?,
    val uptimeSeconds: Long,
    val keysLoaded: Int?,
    val lastError: String?,
    val managerStartedAt: String?,
    val startedAt: String?
)

data class HarborLog(
    val id: Long,
    val time: String,
    val level: String,
    val message: String
)

class HarborApi {
    suspend fun status(): ServerStatus? = withContext(Dispatchers.IO) {
        runCatching {
            val json = request("/api/status") ?: return@runCatching null
            ServerStatus(
                running = json.optBoolean("running", false),
                pid = if (json.isNull("pid")) null else json.optInt("pid"),
                uptimeSeconds = json.optLong("uptimeSeconds", 0L),
                keysLoaded = if (json.isNull("keysLoaded")) null else json.optInt("keysLoaded"),
                lastError = json.optString("lastError").takeUnless { it.isBlank() || it == "null" },
                managerStartedAt = json.optString("managerStartedAt").takeUnless { it == "null" },
                startedAt = json.optString("startedAt").takeUnless { it == "null" }
            )
        }.getOrNull()
    }

    suspend fun logs(after: Long): List<HarborLog> = withContext(Dispatchers.IO) {
        runCatching {
            val json = request("/api/logs?after=$after&limit=160") ?: return@runCatching emptyList()
            val array = json.optJSONArray("logs") ?: return@runCatching emptyList()
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(
                        HarborLog(
                            id = item.optLong("id"),
                            time = item.optString("time"),
                            level = item.optString("level", "INFO"),
                            message = item.optString("message")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun command(action: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { request("/api/$action", method = "POST") != null }.getOrDefault(false)
    }

    private fun request(path: String, method: String = "GET"): JSONObject? {
        val connection = (URL(BASE_URL + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 1_200
            readTimeout = 1_800
            setRequestProperty("Accept", "application/json")
            if (method == "POST") {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                outputStream.use { it.write("{}".toByteArray()) }
            }
        }
        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: return null
            if (code !in 200..299) return null
            JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
