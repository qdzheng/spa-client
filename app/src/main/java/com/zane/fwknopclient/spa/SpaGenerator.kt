package com.zane.fwknopclient.spa

import android.util.Log
import com.zane.fwknopclient.model.SpaProfile

object SpaGenerator {
    init {
        System.loadLibrary("fwknop")
    }

    private external fun generateSpaPacketNative(
        allowIp: String,
        access: String,
        passwd: String,
        isPasswdB64: Boolean,
        hmac: String,
        isHmacB64: Boolean,
        digestType: String,
        hmacType: String,
        fwTimeout: Int,
        natAccess: String,
        isNatLocal: Boolean,
        serverCmd: String,
        isLegacy: Boolean
    ): String

    fun generatePacket(profile: SpaProfile, resolvedSourceIp: String): String {
        val serverCmdWithIp = if (profile.serverCmd.isNotBlank()) {
            "$resolvedSourceIp,${profile.serverCmd}"
        } else {
            ""
        }
        
        // Strip IP prefix from access request if it was typed or imported (e.g. "0.0.0.0,tcp/22" -> "tcp/22")
        var accessClean = profile.accessRequest.trim().lowercase()
        val ipPattern = "^[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3},".toRegex()
        if (ipPattern.containsMatchIn(accessClean)) {
            accessClean = accessClean.replaceFirst(ipPattern, "")
        }

        Log.d("SpaGenerator", "generatePacket: profile.name='${profile.name}', serverCmd='${profile.serverCmd}', accessRequest='${profile.accessRequest}', accessClean='$accessClean', serverCmdWithIp='$serverCmdWithIp'")
        val result = generateSpaPacketNative(
            allowIp = resolvedSourceIp,
            access = accessClean,
            passwd = profile.encryptionKey,
            isPasswdB64 = profile.isKeyBase64,
            hmac = profile.hmacKey,
            isHmacB64 = profile.isHmacBase64,
            digestType = profile.digestType,
            hmacType = profile.hmacType,
            fwTimeout = profile.timeout,
            natAccess = profile.natAccess,
            isNatLocal = profile.isNatLocal,
            serverCmd = serverCmdWithIp,
            isLegacy = profile.isLegacy
        )
        return result
    }
}
