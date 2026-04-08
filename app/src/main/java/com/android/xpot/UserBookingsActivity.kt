package com.android.xpot

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.tabs.TabLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class UserBookingsActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var adapter: BookingAdapter
    private val allBookings = mutableListOf<Booking>()
    private val filteredList = mutableListOf<Booking>()
    private var isAdminMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_bookings)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        isAdminMode = intent.getBooleanExtra("isAdmin", false)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.title = if (isAdminMode) "Manage Bookings" else "My Bookings"
        toolbar.setNavigationOnClickListener { finish() }

        val rvBookings = findViewById<RecyclerView>(R.id.rv_bookings)
        rvBookings.layoutManager = LinearLayoutManager(this)
        adapter = BookingAdapter(filteredList)
        rvBookings.adapter = adapter

        val tabLayout = findViewById<TabLayout>(R.id.tab_layout)
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                filterBookings(tab?.text.toString())
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        if (isAdminMode) {
            fetchAdminBookings()
        } else {
            fetchUserBookings()
        }
    }

    private fun fetchUserBookings() {
        val userId = auth.currentUser?.uid ?: return
        db.collection("bookings")
            .whereEqualTo("userUid", userId)
            .addSnapshotListener { snapshot, e ->
                handleSnapshot(snapshot, e)
            }
    }

    private fun fetchAdminBookings() {
        val adminId = auth.currentUser?.uid ?: return
        // First get admin's parking locations
        db.collection("parking")
            .whereEqualTo("adminUid", adminId)
            .get()
            .addOnSuccessListener { parkingSnapshot ->
                val parkingIds = parkingSnapshot.documents.map { it.id }
                if (parkingIds.isNotEmpty()) {
                    db.collection("bookings")
                        .whereIn("parkingId", parkingIds)
                        .addSnapshotListener { snapshot, e ->
                            handleSnapshot(snapshot, e)
                        }
                } else {
                    findViewById<LinearLayout>(R.id.ll_empty_state).visibility = View.VISIBLE
                }
            }
    }

    private fun handleSnapshot(snapshot: com.google.firebase.firestore.QuerySnapshot?, e: com.google.firebase.firestore.FirebaseFirestoreException?) {
        val llEmpty = findViewById<LinearLayout>(R.id.ll_empty_state)
        if (e != null) {
            Log.e("UserBookings", "Error fetching bookings", e)
            return
        }

        if (snapshot != null) {
            allBookings.clear()
            allBookings.addAll(snapshot.toObjects(Booking::class.java))
            
            if (allBookings.isEmpty()) {
                llEmpty.visibility = View.VISIBLE
            } else {
                llEmpty.visibility = View.GONE
            }
            
            val selectedTab = findViewById<TabLayout>(R.id.tab_layout).selectedTabPosition
            val status = when(selectedTab) {
                0 -> "Active"
                1 -> "Completed"
                else -> "Cancelled"
            }
            filterBookings(status)
        }
    }

    private fun filterBookings(status: String) {
        filteredList.clear()
        filteredList.addAll(allBookings.filter { it.status.equals(status, ignoreCase = true) })
        adapter.notifyDataSetChanged()
        
        val llEmpty = findViewById<LinearLayout>(R.id.ll_empty_state)
        if (filteredList.isEmpty()) {
            llEmpty.visibility = View.VISIBLE
        } else {
            llEmpty.visibility = View.GONE
        }
    }
}