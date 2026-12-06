package com.nspay.reader

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper

class SplashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.activity_splash)
            Handler(Looper.getMainLooper()).postDelayed({
                if (!isFinishing) {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
            }, 350)
        } catch (error: Exception) {
            android.util.Log.e("NSPAY_SPLASH", "Splash failed", error)
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }
}
