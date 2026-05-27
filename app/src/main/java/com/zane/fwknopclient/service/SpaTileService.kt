package com.zane.fwknopclient.service

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.zane.fwknopclient.MainActivity
import com.zane.fwknopclient.data.ProfileRepository
import com.zane.fwknopclient.model.SpaProfile
import com.zane.fwknopclient.spa.SpaSender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SpaTileService : TileService() {

    private val serviceScope = CoroutineScope(Dispatchers.Main)
    private val repository by lazy { ProfileRepository(applicationContext) }

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        val defaultId = repository.getDefaultProfileId()
        val profiles = repository.getProfiles()
        val defaultProfile = profiles.firstOrNull { it.id == defaultId }

        if (defaultProfile == null) {
            showToast("No default SPA profile selected. Open app to set one.")
            openApp()
            return
        }

        serviceScope.launch {
            try {
                // If the profile requires Prompt IP, fallback to 0.0.0.0 for Quick Settings execution
                val ipMode = if (defaultProfile.sourceIpMode == "Prompt") "0.0.0.0" else defaultProfile.sourceIpMode
                val resolvedIp = SpaSender.resolveSourceIp(ipMode, defaultProfile.customSourceIp)

                showToast("Knocking ${defaultProfile.name}...")
                
                val result = SpaSender.sendKnock(defaultProfile, resolvedIp)
                
                result.fold(
                    onSuccess = { msg ->
                        showToast("Knock success: ${defaultProfile.name}")
                    },
                    onFailure = { err ->
                        showToast("Knock failed: ${err.message}")
                    }
                )
            } catch (e: Exception) {
                showToast("Error: ${e.message}")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val defaultId = repository.getDefaultProfileId()
        val profiles = repository.getProfiles()
        val defaultProfile = profiles.firstOrNull { it.id == defaultId }

        if (defaultProfile != null) {
            tile.label = "Knock: ${defaultProfile.name}"
            tile.state = Tile.STATE_ACTIVE
        } else {
            tile.label = "No Default Profile"
            tile.state = Tile.STATE_INACTIVE
        }
        tile.updateTile()
    }

    private fun showToast(message: String) {
        Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Modern Android requires PendingIntent for starting activity from tile
            // But standard startActivityAndCollapse works on target SDK 34
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
