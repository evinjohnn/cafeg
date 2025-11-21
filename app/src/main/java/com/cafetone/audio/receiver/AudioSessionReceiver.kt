package com.cafetone.audio.receiver



import android.content.BroadcastReceiver

import android.content.Context

import android.content.Intent

import android.media.audiofx.AudioEffect

import android.util.Log

import com.cafetone.audio.service.CafeModeService



class AudioSessionReceiver : BroadcastReceiver() {



    override fun onReceive(context: Context, intent: Intent) {

        val action = intent.action
        
        // Extract the Audio Session ID from the broadcast

        val sessionId = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, AudioEffect.ERROR)

        val pkgName = intent.getStringExtra(AudioEffect.EXTRA_PACKAGE_NAME) ?: "Unknown"



        Log.d("CafeTone", "Intercepted Session: $sessionId from $pkgName, Action: $action")



        if (sessionId != AudioEffect.ERROR && sessionId != 0) {

            // Forward this session ID to our Service to attach effects

            val serviceIntent = Intent(context, CafeModeService::class.java).apply {

                this.action = CafeModeService.ACTION_ATTACH_SESSION

                putExtra(CafeModeService.EXTRA_SESSION_ID, sessionId)

                putExtra(CafeModeService.EXTRA_PKG_NAME, pkgName)

            }
            
            // Ensure service handles this in background

            context.startForegroundService(serviceIntent)

        }

    }

}


