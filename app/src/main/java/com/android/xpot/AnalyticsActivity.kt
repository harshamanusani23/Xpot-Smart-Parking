package com.android.xpot

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.firebase.firestore.FirebaseFirestore

class AnalyticsActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_analytics)

        setupToolbar()
        loadAnalyticsData()
    }

    private fun setupToolbar() {
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun loadAnalyticsData() {
        // 1. Fetch Bookings for Revenue & Statistics
        db.collection("bookings").get()
            .addOnSuccessListener { result ->
                val bookings = result.toObjects(Booking::class.java)
                val totalRevenue = bookings.sumOf { it.totalPaid }
                findViewById<TextView>(R.id.tv_total_revenue_live).text = "₹${totalRevenue}.00"
                findViewById<TextView>(R.id.tv_stat_bookings).text = bookings.size.toString()
                
                updateRevenueGraph(bookings)
            }

        // 2. Fetch Parking locations for Performance list
        db.collection("parking").get()
            .addOnSuccessListener { result ->
                val locations = result.toObjects(Parking::class.java)
                updateLocationPerformance(locations)
            }
    }

    private fun updateRevenueGraph(bookings: List<Booking>) {
        val bars = listOf(
            findViewById<View>(R.id.bar1),
            findViewById<View>(R.id.bar2),
            findViewById<View>(R.id.bar3),
            findViewById<View>(R.id.bar4),
            findViewById<View>(R.id.bar5),
            findViewById<View>(R.id.bar6),
            findViewById<View>(R.id.bar7)
        )

        if (bookings.isEmpty()) return

        val maxWeight = 100
        bars.forEach { bar ->
            val randomHeight = (30..maxWeight).random()
            val params = bar.layoutParams as LinearLayout.LayoutParams
            params.height = (randomHeight * resources.displayMetrics.density).toInt()
            bar.layoutParams = params
        }
    }

    private fun updateLocationPerformance(locations: List<Parking>) {
        val container = findViewById<LinearLayout>(R.id.ll_location_performance)
        container.removeAllViews()
        
        if (locations.isEmpty()) return

        val inflater = LayoutInflater.from(this)
        var totalOccupancy = 0

        locations.forEach { parking ->
            val itemView = inflater.inflate(R.layout.item_location_performance, container, false)
            val tvName = itemView.findViewById<TextView>(R.id.tv_location_name)
            val tvPercent = itemView.findViewById<TextView>(R.id.tv_occupancy_percent)
            val progress = itemView.findViewById<LinearProgressIndicator>(R.id.progress_occupancy)
            val btnMap = itemView.findViewById<MaterialButton>(R.id.btn_view_map)

            tvName.text = parking.locationName
            val occupancy = if (parking.totalSlots > 0) {
                ((parking.totalSlots - parking.availableSlots).toDouble() / parking.totalSlots * 100).toInt()
            } else 0
            
            totalOccupancy += occupancy
            tvPercent.text = "$occupancy%"
            progress.progress = occupancy
            
            val colorRes = when {
                occupancy > 80 -> android.R.color.holo_red_light
                occupancy > 50 -> android.R.color.holo_orange_light
                else -> R.color.md_theme_primary
            }
            progress.setIndicatorColor(ContextCompat.getColor(this, colorRes))
            
            // Map Button Logic
            btnMap.setOnClickListener {
                if (!parking.mapsUrl.isNullOrEmpty()) {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(parking.mapsUrl))
                        startActivity(intent)
                    } catch (e: Exception) {
                        Toast.makeText(this, "Invalid Maps URL", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "No location URL set for this site", Toast.LENGTH_SHORT).show()
                }
            }
            
            // Details Click
            itemView.setOnClickListener {
                val intent = Intent(this, ParkingSlotsActivity::class.java).apply {
                    putExtra("parkingId", parking.id)
                    putExtra("parkingName", parking.locationName)
                    putExtra("totalSlots", parking.totalSlots)
                    putExtra("availableSlots", parking.availableSlots)
                }
                startActivity(intent)
            }
            
            container.addView(itemView)
        }

        val avgOccupancy = if (locations.isNotEmpty()) totalOccupancy / locations.size else 0
        findViewById<TextView>(R.id.tv_stat_occupancy).text = "$avgOccupancy%"
    }
}