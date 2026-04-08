package com.android.xpot

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SuperAdminDashboardActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: AdminAccountAdapter
    private val adminList = mutableListOf<User>()
    private var showingAllAdmins = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_super_admin_dashboard)

        db = FirebaseFirestore.getInstance()

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        val rvAdmins = findViewById<RecyclerView>(R.id.rv_pending_requests)
        rvAdmins.layoutManager = LinearLayoutManager(this)
        adapter = AdminAccountAdapter(adminList, ::approveAdmin, ::rejectAdmin, ::editAdmin)
        rvAdmins.adapter = adapter

        setupActionButtons()
        fetchStats()
        fetchPendingAdmins()
    }

    private fun setupActionButtons() {
        findViewById<View>(R.id.action_manage_admins).setOnClickListener {
            toggleAdminView()
        }

        findViewById<View>(R.id.action_global_locations).setOnClickListener {
            // Reusing Analytics to show all locations performance
            val intent = Intent(this, AnalyticsActivity::class.java)
            startActivity(intent)
        }

        findViewById<View>(R.id.action_system_analytics).setOnClickListener {
            startActivity(Intent(this, AnalyticsActivity::class.java))
        }

        findViewById<View>(R.id.action_settings).setOnClickListener {
            // Opening profile/settings page (CarDetails is used as a stand-in for profile)
            startActivity(Intent(this, CarDetailsActivity::class.java))
        }
        
        findViewById<TextView>(R.id.tv_view_all_requests).setOnClickListener {
            toggleAdminView()
        }
    }

    private fun toggleAdminView() {
        showingAllAdmins = !showingAllAdmins
        val title = findViewById<TextView>(R.id.tv_pending_title)
        val filterText = findViewById<TextView>(R.id.tv_view_all_requests)
        
        if (showingAllAdmins) {
            title.text = "System Administrators"
            filterText.text = "Filter: All"
            fetchAllAdmins()
        } else {
            title.text = "Pending Approvals"
            filterText.text = "Filter: Pending"
            fetchPendingAdmins()
        }
    }

    private fun fetchStats() {
        val tvTotalRevenue = findViewById<TextView>(R.id.tv_total_revenue_global)
        val tvActiveUsers = findViewById<TextView>(R.id.tv_active_users_global)

        // Real global revenue calculation
        db.collection("bookings").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val total = snapshot.toObjects(Booking::class.java).sumOf { it.totalPaid }
                tvTotalRevenue.text = "₹$total"
            }
        }

        // Real active nodes (users) count
        db.collection("users").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                tvActiveUsers.text = snapshot.size().toString()
            }
        }
    }

    private fun fetchPendingAdmins() {
        db.collection("users")
            .whereEqualTo("role", "Admin")
            .whereEqualTo("isApproved", false)
            .addSnapshotListener { snapshot, e ->
                handleAdminSnapshot(snapshot, e)
            }
    }

    private fun fetchAllAdmins() {
        db.collection("users")
            .whereEqualTo("role", "Admin")
            .addSnapshotListener { snapshot, e ->
                handleAdminSnapshot(snapshot, e)
            }
    }

    private fun handleAdminSnapshot(snapshot: com.google.firebase.firestore.QuerySnapshot?, e: Exception?) {
        if (e != null) {
            Log.e("SuperAdmin", "Fetch failed", e)
            return
        }
        if (snapshot != null) {
            val list = snapshot.toObjects(User::class.java)
            for (i in list.indices) {
                list[i].uid = snapshot.documents[i].id
            }
            adminList.clear()
            adminList.addAll(list)
            adapter.updateList(adminList)
        }
    }

    private fun editAdmin(user: User) {
        Toast.makeText(this, "Editing profile for ${user.fullName}", Toast.LENGTH_SHORT).show()
        // Here you would typically open an EditAdminActivity or a BottomSheet
    }

    private fun approveAdmin(user: User) {
        db.collection("users").document(user.uid).update("isApproved", true)
            .addOnSuccessListener { 
                Toast.makeText(this, "Admin node approved", Toast.LENGTH_SHORT).show() 
            }
    }

    private fun rejectAdmin(user: User) {
        db.collection("users").document(user.uid).delete()
            .addOnSuccessListener { 
                Toast.makeText(this, "Admin record removed", Toast.LENGTH_SHORT).show() 
            }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.dashboard_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_logout) {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}