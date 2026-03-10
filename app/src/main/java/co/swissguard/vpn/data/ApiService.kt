package co.swissguard.vpn.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class User(val id: String, val email: String, val name: String? = null)

@Serializable
data class Subscription(val planName: String, val maxDevices: Int, val status: String)

@Serializable
data class LoginResponse(val token: String, val user: User, val subscription: Subscription? = null)

@Serializable
data class VPNServer(
    val id: String,
    val name: String,
    val hostname: String,
    val country: String,
    val city: String,
    val countryCode: String,
    val continent: String,
    val currentLoad: Int,
    val maxCapacity: Int,
    val status: String
) {
    val loadPercentage: Float get() = if (maxCapacity > 0) currentLoad.toFloat() / maxCapacity else 0f

    val flag: String get() {
        val base = 0x1F1E6
        return countryCode.uppercase().map { char ->
            String(Character.toChars(base + char.code - 'A'.code))
        }.joinToString("")
    }
}

@Serializable
data class ConnectResponse(val config: String, val device: DeviceInfo, val server: ServerInfo) {
    @Serializable data class DeviceInfo(val id: String, val name: String)
    @Serializable data class ServerInfo(val id: String)
}

@Serializable
data class ApiError(val error: String)

class ApiService(private val baseUrl: String = "https://status.swissguard.co") {
    private val json = Json { ignoreUnknownKeys = true }
    var token: String? = null

    suspend fun login(email: String, password: String): LoginResponse {
        val body = """{"email":"$email","password":"$password"}"""
        val response = post("/api/auth/login", body, authenticated = false)
        val result = json.decodeFromString<LoginResponse>(response)
        token = result.token
        return result
    }

    suspend fun getServers(): List<VPNServer> {
        val response = get("/api/servers")
        return json.decodeFromString<List<VPNServer>>(response)
    }

    suspend fun connect(serverId: String, deviceName: String): ConnectResponse {
        val body = """{"serverId":"$serverId","deviceName":"$deviceName","platform":"android"}"""
        val response = post("/api/connect", body)
        return json.decodeFromString<ConnectResponse>(response)
    }

    suspend fun disconnect(deviceId: String, serverId: String) {
        val body = """{"deviceId":"$deviceId","serverId":"$serverId"}"""
        post("/api/disconnect", body)
    }

    private fun get(path: String): String {
        val conn = URL("$baseUrl$path").openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("Content-Type", "application/json")
        token?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
        return conn.inputStream.bufferedReader().readText()
    }

    private fun post(path: String, body: String, authenticated: Boolean = true): String {
        val conn = URL("$baseUrl$path").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json")
        if (authenticated) token?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
        conn.outputStream.write(body.toByteArray())

        if (conn.responseCode >= 400) {
            val err = conn.errorStream?.bufferedReader()?.readText() ?: "Request failed"
            val apiErr = try { json.decodeFromString<ApiError>(err) } catch (_: Exception) { null }
            throw Exception(apiErr?.error ?: err)
        }

        return conn.inputStream.bufferedReader().readText()
    }
}
