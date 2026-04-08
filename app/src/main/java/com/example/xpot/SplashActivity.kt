package com.example.xpot

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AnimationUtils
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.android.xpot.R

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val fadeInAnimation = AnimationUtils.loadAnimation(this, R.anim.fade_in)
        val logo = findViewById<ImageView>(R.id.iv_logo)
        val appTitle = findViewById<TextView>(R.id.tv_app_title)

        logo.startAnimation(fadeInAnimation)
        appTitle.startAnimation(fadeInAnimation)

        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, RegisterActivity::class.java))
            finish()
        }, 2000)
    }
}