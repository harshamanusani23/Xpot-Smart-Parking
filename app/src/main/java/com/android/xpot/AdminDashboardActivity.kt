package com.android.xpot

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AdminDashboardActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: ParkingAdapter
    private val parkingList = mutableListOf<Parking>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_dashboard)
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        val tvStatRevenue = findViewById<TextView>(R.id.tv_stat_revenue)
        val tvStatBookings = findViewById<TextView>(R.id.tv_stat_bookings)
        val tvStatSlots = findViewById<TextView>(R.id.tv_stat_slots)
        val tvStatLocations = findViewById<TextView>(R.id.tv_stat_locations)

        val etLocation = findViewById<TextInputEditText>(R.id.et_parking_location)
        val etSlots = findViewById<TextInputEditText>(R.id.et_total_slots)
        val etPrice = findViewById<TextInputEditText>(R.id.et_price_per_hour)
        val btnAdd = findViewById<MaterialButton>(R.id.btn_add_parking)

        findViewById<View>(R.id.action_manage_slots)?.setOnClickListener {
            if (parkingList.isNotEmpty()) {
                openSlotsPage(parkingList[0])
            } else {
                Toast.makeText(this, "Add a location first", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<View>(R.id.action_view_bookings)?.setOnClickListener {
            val intent = Intent(this, UserBookingsActivity::class.java)
            intent.putExtra("isAdmin", true)
            startActivity(intent)
        }

        findViewById<View>(R.id.action_analytics)?.setOnClickListener {
            startActivity(Intent(this, AnalyticsActivity::class.java))
        }

        val rvMyLocations = findViewById<RecyclerView>(R.id.rv_my_locations)
        rvMyLocations.layoutManager = LinearLayoutManager(this)
        adapter = ParkingAdapter(parkingList, onUpdate = ::openSlotsPage)
        rvMyLocations.adapter = adapter

        btnAdd.setOnClickListener {
            val locationName = etLocation.text.toString().trim()
            val totalSlots = etSlots.text.toString().toIntOrNull() ?: 0
            val price = etPrice.text.toString().toIntOrNull() ?: 40

            if (locationName.isNotEmpty() && totalSlots > 0) {
                addNewLocation(locationName, totalSlots, price)
                etLocation.text?.clear()
                etSlots.text?.clear()
                etPrice.text?.clear()
            } else {
                Toast.makeText(this, "Please fill all fields correctly", Toast.LENGTH_SHORT).show()
            }
        }
        
        fetchMyLocations(tvStatSlots, tvStatLocations, tvStatRevenue, tvStatBookings)
    }

    private fun openSlotsPage(parking: Parking) {
        val intent = Intent(this, ParkingSlotsActivity::class.java).apply {
            putExtra("parkingId", parking.id)
            putExtra("parkingName", parking.locationName)
            putExtra("totalSlots", parking.totalSlots)
            putExtra("availableSlots", parking.availableSlots)
        }
        startActivity(intent)
    }

    private fun addNewLocation(name: String, slots: Int, price: Int) {
        val adminUid = auth.currentUser?.uid ?: return
        val docRef = db.collection("parking").document()
        val parking = Parking(
            id = docRef.id,
            adminUid = adminUid,
            locationName = name,
            totalSlots = slots,
            availableSlots = slots,
            pricePerHour = price
        )
        docRef.set(parking).addOnSuccessListener {
            Toast.makeText(this, "Location added successfully", Toast.LENGTH_SHORT).show()
        }
    }

    private fun fetchMyLocations(tvSlots: TextView, tvLocCount: TextView, tvRev: TextView, tvBook: TextView) {
        val adminUid = auth.currentUser?.uid ?: return
        db.collection("parking").whereEqualTo("adminUid", adminUid).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            val locations = snapshot.toObjects(Parking::class.java)
            parkingList.clear()
            parkingList.addAll(locations)
            adapter.updateList(parkingList)
            
            var totalAvailable = 0
            var totalSlots = 0
            val locationIds = locations.map { it.id }
            for (p in locations) {
                totalAvailable += p.availableSlots
                totalSlots += p.totalSlots
            }
            tvSlots.text = "$totalAvailable/$totalSlots"
            tvLocCount.text = locations.size.toString()

            if (locationIds.isNotEmpty()) {
                db.collection("bookings").whereIn("parkingId", locationIds).addSnapshotListener { bSnapshot, _ ->
                    if (bSnapshot != null) {
                        val myBookings = bSnapshot.toObjects(Booking::class.java)
                        val totalRev = myBookings.sumOf { it.totalPaid }
                        tvRev.text = "₹$totalRev"
                        tvBook.text = myBookings.size.toString()
                    }
                }
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.dashboard_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_logout) {
            auth.signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}