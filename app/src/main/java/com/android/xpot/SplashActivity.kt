package com.android.xpot

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AnimationUtils
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source

class SplashActivity : AppCompatActivity() {
    
    private var hasNavigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val logo = findViewById<ImageView>(R.id.iv_logo)
        val appTitle = findViewById<TextView>(R.id.tv_app_title)
        val tagline = findViewById<TextView>(R.id.tv_tagline)

        val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in)
        logo.startAnimation(fadeIn)
        appTitle.startAnimation(fadeIn)
        tagline.startAnimation(fadeIn)

        // SAFETY TIMEOUT: If Firestore is slow or offline, move to Login after 5 seconds no matter what
        Handler(Looper.getMainLooper()).postDelayed({
            if (!hasNavigated) {
                navigateToLogin()
            }
        }, 5000)

        // Normal check
        Handler(Looper.getMainLooper()).postDelayed({
            checkUserStatus()
        }, 2000)
    }

    private fun checkUserStatus() {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            navigateToLogin()
            return
        }

        // Try to get role from Cache first for speed, then Server
        FirebaseFirestore.getInstance().collection("users").document(user.uid)
            .get(Source.DEFAULT)
            .addOnSuccessListener { doc ->
                if (hasNavigated) return@addOnSuccessListener
                
                val role = doc.getString("role") ?: "Driver"
                val intent = when(role) {
                    "Admin" -> Intent(this, AdminDashboardActivity::class.java)
                    "SuperAdmin" -> Intent(this, SuperAdminDashboardActivity::class.java)
                    else -> Intent(this, DriverDashboardActivity::class.java)
                }
                startActivity(intent)
                finish()
                hasNavigated = true
            }
            .addOnFailureListener {
                if (!hasNavigated) navigateToLogin()
            }
    }

    private fun navigateToLogin() {
        if (hasNavigated) return
        hasNavigated = true
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}