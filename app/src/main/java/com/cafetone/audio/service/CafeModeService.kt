package com.cafetone.audio.service



import android.app.Notification

import android.app.NotificationChannel

import android.app.NotificationManager

import android.app.PendingIntent

import android.app.Service

import android.content.Context

import android.content.Intent

import android.media.audiofx.PresetReverb

import android.media.audiofx.Virtualizer

import android.os.Build

import android.os.IBinder

import android.util.Log

import androidx.core.app.NotificationCompat

import com.cafetone.audio.MainActivity

import com.cafetone.audio.R



class CafeModeService : Service() {



    companion object {

        const val CHANNEL_ID = "cafe_engine_channel"

        const val ACTION_ATTACH_SESSION = "com.cafetone.ATTACH_SESSION"

        const val ACTION_UPDATE_PARAMS = "com.cafetone.UPDATE_PARAMS"

        const val ACTION_STOP = "com.cafetone.STOP"
        
        const val EXTRA_SESSION_ID = "session_id"

        const val EXTRA_PKG_NAME = "pkg_name"

        const val EXTRA_VIRT_STRENGTH = "virt_strength"

        const val EXTRA_REVERB_PRESET = "reverb_preset"
        
        // Broadcast for UI updates

        const val BROADCAST_STATUS = "com.cafetone.STATUS_UPDATE"

    }



    private var virtualizer: Virtualizer? = null

    private var reverb: PresetReverb? = null

    private var currentSessionId: Int = 0
    
    // Default DSP Params

    private var targetVirtStrength: Short = 0

    private var targetReverbPreset: Short = PresetReverb.PRESET_NONE



    override fun onCreate() {

        super.onCreate()

        createNotificationChannel()

        startForeground(1, buildNotification("Engine Standby"))

    }



    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        when (intent?.action) {

            ACTION_ATTACH_SESSION -> {

                val sessionId = intent.getIntExtra(EXTRA_SESSION_ID, 0)

                val pkgName = intent.getStringExtra(EXTRA_PKG_NAME) ?: "External Audio"

                if (sessionId != 0) {

                    attachEffects(sessionId, pkgName)

                }

            }

            ACTION_UPDATE_PARAMS -> {

                val virt = intent.getIntExtra(EXTRA_VIRT_STRENGTH, -1)

                val rev = intent.getIntExtra(EXTRA_REVERB_PRESET, -1)
                
                if (virt != -1) targetVirtStrength = virt.toShort()

                if (rev != -1) targetReverbPreset = rev.toShort()
                
                applyCurrentSettings()

            }

            ACTION_STOP -> stopSelf()

        }

        return START_STICKY

    }



    private fun attachEffects(sessionId: Int, pkgName: String) {

        if (currentSessionId == sessionId) return // Already attached



        Log.i("CafeTone", "Attaching DSP to Session: $sessionId")
        
        try {

            // 1. Release old effects

            releaseEffects()



            // 2. Initialize new effects on the specific session

            virtualizer = Virtualizer(0, sessionId).apply {

                enabled = true

                // Force virtualization mode to binaural if supported

                forceVirtualizationMode(Virtualizer.VIRTUALIZATION_MODE_BINAURAL) 

            }



            reverb = PresetReverb(0, sessionId).apply {

                enabled = true

            }



            currentSessionId = sessionId
            
            // 3. Apply stored user settings

            applyCurrentSettings()
            
            // 4. Update Notification and UI

            updateNotification("Enhancing: $pkgName")

            broadcastStatus(true, sessionId)



        } catch (e: Exception) {

            Log.e("CafeTone", "Hardware DSP Error: ${e.message}")

            updateNotification("DSP Error: Hardware not supported")

            broadcastStatus(false, 0)

        }

    }



    private fun applyCurrentSettings() {

        try {

            virtualizer?.let {

                if (it.strength != targetVirtStrength) {

                    it.setStrength(targetVirtStrength)

                }

            }
            
            reverb?.let {

                if (it.preset != targetReverbPreset) {

                    it.preset = targetReverbPreset

                }

            }

        } catch (e: Exception) {

            Log.e("CafeTone", "Failed to apply params: ${e.message}")

        }

    }



    private fun releaseEffects() {

        try {

            virtualizer?.enabled = false

            virtualizer?.release()

            reverb?.enabled = false

            reverb?.release()

        } catch (e: Exception) {

            // Ignore release errors

        }

        virtualizer = null

        reverb = null

    }



    private fun broadcastStatus(active: Boolean, sessionId: Int) {

        val intent = Intent(BROADCAST_STATUS).apply {

            putExtra("active", active)

            putExtra("sessionId", sessionId)

        }

        sendBroadcast(intent)

    }



    // --- Notification Boilerplate ---
    
    private fun buildNotification(text: String): Notification {

        val intent = Intent(this, MainActivity::class.java)

        val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)



        return NotificationCompat.Builder(this, CHANNEL_ID)

            .setContentTitle("CaféTone Active")

            .setContentText(text)

            .setSmallIcon(R.drawable.ic_cafe)

            .setContentIntent(pendingIntent)

            .setOngoing(true)

            .setColor(getColor(R.color.metallic_gold))

            .build()

    }
    
    private fun updateNotification(text: String) {

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        manager.notify(1, buildNotification(text))

    }



    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(

                CHANNEL_ID,

                getString(R.string.notif_channel),

                NotificationManager.IMPORTANCE_LOW // Low importance prevents sound/vibration

            )

            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            manager.createNotificationChannel(channel)

        }

    }



    override fun onDestroy() {

        releaseEffects()

        super.onDestroy()

    }



    override fun onBind(intent: Intent?): IBinder? = null

}


