package com.zane.fwknopclient.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class SpaProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val serverIp: String = "",
    val serverPort: Int = 62201,
    val protocol: String = "UDP", // "UDP", "TCP", "HTTP"
    val accessRequest: String = "tcp/22",
    val encryptionKey: String = "",
    val isKeyBase64: Boolean = false,
    val hmacKey: String = "",
    val isHmacBase64: Boolean = false,
    val timeout: Int = 30,
    val digestType: String = "SHA256", // "SHA256", "SHA384", "SHA512", "MD5", "SHA1"
    val hmacType: String = "SHA256",   // "SHA256", "SHA384", "SHA512", "MD5", "SHA1"
    val sourceIpMode: String = "Resolve IP", // "Resolve IP", "0.0.0.0", "Custom", "Prompt"
    val customSourceIp: String = "",
    val natAccess: String = "",
    val isNatLocal: Boolean = false,
    val serverCmd: String = "",
    val isLegacy: Boolean = false
) {
    fun isValid(): String? {
        if (name.isBlank()) return "Profile name cannot be blank"
        if (serverIp.isBlank()) return "Server IP/Host cannot be blank"
        if (serverPort !in 1..65535) return "Server port must be between 1 and 65535"
        if (accessRequest.isBlank() && serverCmd.isBlank()) return "Must specify either Access Request or Server Command"
        if (encryptionKey.isBlank()) return "Encryption key cannot be blank"
        if (timeout < 0) return "Timeout must be non-negative"
        return null
    }
}
