package com.cafetone.audio



import android.Manifest

import android.content.BroadcastReceiver

import android.content.Context

import android.content.Intent

import android.content.IntentFilter

import android.content.pm.PackageManager

import android.content.res.ColorStateList

import android.media.audiofx.PresetReverb

import android.os.Build

import android.os.Bundle

import android.widget.SeekBar

import android.widget.Toast

import androidx.appcompat.app.AppCompatActivity

import androidx.core.app.ActivityCompat

import androidx.core.content.ContextCompat

import com.cafetone.audio.databinding.ActivityMainBinding

import com.cafetone.audio.service.CafeModeService



class MainActivity : AppCompatActivity() {



    private lateinit var binding: ActivityMainBinding

    private var isPowerOn = false



    // Listen for updates from the Service regarding Session ID capture

    private val statusReceiver = object : BroadcastReceiver() {

        override fun onReceive(context: Context?, intent: Intent?) {

            val active = intent?.getBooleanExtra("active", false) ?: false

            val sessionId = intent?.getIntExtra("sessionId", 0) ?: 0

            updateStatusUI(active, sessionId)

        }

    }



    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)

        setContentView(binding.root)



        checkPermissions()

        setupUI()

    }



    override fun onResume() {

        super.onResume()

        // Register local listener for UI updates

        val filter = IntentFilter(CafeModeService.BROADCAST_STATUS)

        registerReceiver(statusReceiver, filter, Context.RECEIVER_NOT_EXPORTED)

    }



    override fun onPause() {

        super.onPause()

        unregisterReceiver(statusReceiver)

    }



    private fun setupUI() {

        // Toggle Logic

        binding.btnPower.setOnClickListener {

            isPowerOn = !isPowerOn

            toggleEngine(isPowerOn)

        }



        // Virtualizer Slider

        binding.seekVirtualizer.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {

            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {

                if (isPowerOn) sendUpdate(virt = progress)

            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {}

        })



        // Reverb Slider (0-6 mapping to presets)

        binding.seekReverb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {

            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {

                // Map 0-6 to Reverb Presets

                // 0=None, 1=SmallRoom, 2=MedRoom, 3=LargeRoom, 4=MedHall, 5=LargeHall, 6=Plate

                if (isPowerOn) sendUpdate(reverb = progress)

            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {}

        })

    }



    private fun toggleEngine(enable: Boolean) {

        val tintColor = if (enable) ContextCompat.getColor(this, R.color.metallic_gold) 

                        else ContextCompat.getColor(this, R.color.text_secondary)
        
        binding.btnPower.imageTintList = ColorStateList.valueOf(tintColor)



        if (enable) {

            val intent = Intent(this, CafeModeService::class.java)

            startForegroundService(intent)

            Toast.makeText(this, "Engine Started. Open Spotify/YouTube.", Toast.LENGTH_SHORT).show()

        } else {

            val intent = Intent(this, CafeModeService::class.java).apply {

                action = CafeModeService.ACTION_STOP

            }

            startService(intent)

            updateStatusUI(false, 0)

        }

    }



    private fun sendUpdate(virt: Int = -1, reverb: Int = -1) {

        val intent = Intent(this, CafeModeService::class.java).apply {

            action = CafeModeService.ACTION_UPDATE_PARAMS

            if (virt != -1) putExtra(CafeModeService.EXTRA_VIRT_STRENGTH, virt)

            if (reverb != -1) putExtra(CafeModeService.EXTRA_REVERB_PRESET, reverb)

        }

        startService(intent)

    }



    private fun updateStatusUI(active: Boolean, sessionId: Int) {

        if (active) {

            binding.tvStatus.text = getString(R.string.status_active)

            binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.metallic_gold))

            binding.viewIndicator.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.signal_active))

            binding.tvSessionId.text = String.format("Attached to Session: %d", sessionId)
            
            // Pulse Animation

            binding.cardStatus.animate().alpha(1.0f).setDuration(300).start()

        } else {

            binding.tvStatus.text = getString(R.string.status_inactive)

            binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.text_primary))

            binding.viewIndicator.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.deep_charcoal))

            binding.tvSessionId.text = "Waiting for signal..."

        }

    }



    private fun checkPermissions() {

        val perms = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {

            perms.add(Manifest.permission.RECORD_AUDIO)

        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {

                perms.add(Manifest.permission.POST_NOTIFICATIONS)

            }

        }
        
        if (perms.isNotEmpty()) {

            ActivityCompat.requestPermissions(this, perms.toTypedArray(), 101)

        }

    }

}


