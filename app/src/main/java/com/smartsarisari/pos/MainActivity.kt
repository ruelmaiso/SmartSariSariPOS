package com.smartsarisari.pos

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.smartsarisari.pos.databinding.ActivityMainBinding
import com.smartsarisari.pos.ui.dashboard.DashboardActivity

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val handler = Handler(Looper.getMainLooper())
    private val launchDashboard = Runnable {
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        handler.postDelayed(launchDashboard, 900L)
    }

    override fun onDestroy() {
        handler.removeCallbacks(launchDashboard)
        super.onDestroy()
    }
}
