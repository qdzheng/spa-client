package com.zane.fwknopclient.spa

import android.util.Patterns
import com.zane.fwknopclient.model.SpaProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.URL

object SpaSender {

    suspend fun resolveSourceIp(mode: String, customIp: String): String = withContext(Dispatchers.IO) {
        when (mode) {
            "0.0.0.0" -> "0.0.0.0"
            "Custom" -> if (isValidIp(customIp)) customIp else "0.0.0.0"
            "Resolve IP" -> fetchExternalIp()
            else -> "0.0.0.0"
        }
    }

    suspend fun sendKnock(profile: SpaProfile, resolvedIp: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val packet = SpaGenerator.generatePacket(profile, resolvedIp)
            if (packet.startsWith("Error:")) {
                return@withContext Result.failure(Exception(packet))
            }

            val resolvedServerAddress = InetAddress.getByName(profile.serverIp)

            when (profile.protocol.uppercase()) {
                "UDP" -> {
                    val socket = DatagramSocket()
                    val bytes = packet.toByteArray(Charsets.US_ASCII)
                    val datagram = DatagramPacket(bytes, bytes.size, resolvedServerAddress, profile.serverPort)
                    socket.send(datagram)
                    socket.close()
                }
                "TCP" -> {
                    val socket = Socket(resolvedServerAddress, profile.serverPort)
                    socket.soTimeout = 5000
                    val outputStream = socket.getOutputStream()
                    outputStream.write(packet.toByteArray(Charsets.US_ASCII))
                    outputStream.flush()
                    outputStream.close()
                    socket.close()
                }
                "HTTP" -> {
                    // Convert standard Base64 string to URL-safe version as required by fwknop HTTP mode
                    val urlSafePayload = packet
                        .replace("+", "-")
                        .replace("/", "_")
                        .replace("=", "")
                    
                    val url = URL("http://${profile.serverIp}:${profile.serverPort}/$urlSafePayload")
                    val connection = url.openConnection() as HttpURLConnection
                    connection.connectTimeout = 5000
                    connection.readTimeout = 5000
                    connection.requestMethod = "GET"
                    val responseCode = connection.responseCode
                    connection.disconnect()
                    
                    if (responseCode !in 200..299 && responseCode != 404) {
                        // Note: Some fwknop HTTP endpoints might drop/reject requests returning 404 intentionally
                        return@withContext Result.failure(Exception("HTTP request returned code: $responseCode"))
                    }
                }
                else -> {
                    return@withContext Result.failure(Exception("Unsupported protocol: ${profile.protocol}"))
                }
            }
            Result.success("Knock sent successfully!")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun getLocalIpAddress(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            for (networkInterface in interfaces) {
                val addresses = networkInterface.inetAddresses
                for (inetAddress in addresses) {
                    if (!inetAddress.isLoopbackAddress && inetAddress is Inet4Address) {
                        val ip = inetAddress.hostAddress
                        if (!ip.isNullOrBlank()) return ip
                    }
                }
            }
        } catch (ex: Exception) {
            // fallback
        }
        return "0.0.0.0"
    }

    private fun fetchExternalIp(): String {
        return try {
            val url = URL("https://api.ipify.org")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            val text = conn.inputStream.bufferedReader().use { it.readText() }.trim()
            if (isValidIp(text)) text else getLocalIpAddress()
        } catch (e: Exception) {
            getLocalIpAddress()
        }
    }

    private fun isValidIp(ip: String): Boolean {
        return Patterns.IP_ADDRESS.matcher(ip).matches()
    }
}
