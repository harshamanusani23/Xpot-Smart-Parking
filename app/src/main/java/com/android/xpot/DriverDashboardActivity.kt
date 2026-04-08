package com.android.xpot

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.slider.Slider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class DriverDashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: ParkingAdapter
    private val allParkingList = mutableListOf<Parking>()
    private val displayList = mutableListOf<Parking>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_driver_dashboard)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val rvAvailableParking = findViewById<RecyclerView>(R.id.rv_available_parking)
        rvAvailableParking.layoutManager = LinearLayoutManager(this)
        adapter = ParkingAdapter(displayList, onSelect = ::showBookingConfirmation)
        rvAvailableParking.adapter = adapter

        setupNavigation()
        setupSearch()
        fetchAvailableParking()
        updateBalance()
    }

    private fun setupNavigation() {
        findViewById<BottomNavigationView>(R.id.bottom_navigation).setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_car -> {
                    startActivity(Intent(this, CarDetailsActivity::class.java))
                    true
                }
                R.id.nav_bookings -> {
                    startActivity(Intent(this, UserBookingsActivity::class.java))
                    true
                }
                R.id.nav_profile -> {
                    auth.signOut()
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupSearch() {
        val etSearch = findViewById<EditText>(R.id.et_search_parking)
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterParking(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        findViewById<View>(R.id.btn_filter_action).setOnClickListener {
            // Interactive visual response for location action
            Toast.makeText(this, "Finding nearest spots...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun filterParking(query: String) {
        displayList.clear()
        if (query.isEmpty()) {
            displayList.addAll(allParkingList)
        } else {
            val lowerQuery = query.lowercase(Locale.getDefault())
            displayList.addAll(allParkingList.filter { 
                it.locationName.lowercase(Locale.getDefault()).contains(lowerQuery) 
            })
        }
        adapter.updateList(displayList)
    }

    private fun updateBalance() {
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid).addSnapshotListener { snapshot, _ ->
            if (snapshot != null && snapshot.exists()) {
                val balance = snapshot.getLong("walletBalance") ?: 0
                findViewById<TextView>(R.id.tv_wallet_balance)?.text = "₹$balance.00"
            }
        }
    }

    private fun fetchAvailableParking() {
        db.collection("parking").addSnapshotListener { snapshot, e ->
            if (e != null) return@addSnapshotListener
            if (snapshot != null) {
                allParkingList.clear()
                allParkingList.addAll(snapshot.toObjects(Parking::class.java))
                filterParking(findViewById<EditText>(R.id.et_search_parking).text.toString())
            }
        }
    }

    private fun showBookingConfirmation(parking: Parking) {
        val dialog = BottomSheetDialog(this, R.style.BottomSheetDialogTheme)
        val view = layoutInflater.inflate(R.layout.dialog_confirm_booking, null)
        dialog.setContentView(view)

        val slider = view.findViewById<Slider>(R.id.slider_duration)
        val tvDuration = view.findViewById<TextView>(R.id.tv_selected_duration)
        val tvTotal = view.findViewById<TextView>(R.id.tv_total_price)
        val btnPay = view.findViewById<MaterialButton>(R.id.btn_pay_book)

        view.findViewById<TextView>(R.id.tv_confirm_parking_name).text = parking.locationName

        slider.addOnChangeListener { _, value, _ ->
            val hours = value.toInt()
            val total = (hours * parking.pricePerHour) + 19
            tvDuration.text = "$hours Hours"
            tvTotal.text = "₹$total.00"
            btnPay.text = "Pay ₹$total & Book"
        }

        btnPay.setOnClickListener {
            btnPay.isEnabled = false
            processBooking(parking, slider.value.toInt(), dialog)
        }
        dialog.show()
    }

    private fun processBooking(parking: Parking, hours: Int, confirmDialog: BottomSheetDialog) {
        val userId = auth.currentUser?.uid ?: return
        val total = (hours * parking.pricePerHour) + 19

        db.runTransaction { transaction ->
            val userRef = db.collection("users").document(userId)
            val parkingRef = db.collection("parking").document(parking.id)
            
            val userSnap = transaction.get(userRef)
            val balance = userSnap.getLong("walletBalance") ?: 0
            if (balance < total) throw Exception("Insufficient Balance")

            val parkingSnap = transaction.get(parkingRef)
            val slots = parkingSnap.getLong("availableSlots") ?: 0
            if (slots <= 0) throw Exception("No slots available")

            val bookingId = db.collection("bookings").document().id
            val booking = Booking(
                id = bookingId,
                userUid = userId,
                parkingId = parking.id,
                locationName = parking.locationName,
                spotNumber = "P-${(10..99).random()}",
                startTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                endTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(System.currentTimeMillis() + hours * 3600000)),
                duration = hours,
                totalPaid = total
            )

            transaction.update(userRef, "walletBalance", balance - total)
            transaction.update(parkingRef, "availableSlots", slots - 1)
            transaction.set(db.collection("bookings").document(bookingId), booking)
            booking
        }.addOnSuccessListener { booking ->
            confirmDialog.dismiss()
            showSuccessDialog(booking as Booking)
        }.addOnFailureListener { e ->
            confirmDialog.dismiss()
            Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun showSuccessDialog(booking: Booking) {
        val dialog = BottomSheetDialog(this, R.style.BottomSheetDialogTheme)
        val view = layoutInflater.inflate(R.layout.dialog_booking_success, null)
        dialog.setContentView(view)

        view.findViewById<TextView>(R.id.tv_success_spot).text = booking.spotNumber
        view.findViewById<TextView>(R.id.tv_success_valid_until).text = booking.endTime
        
        view.findViewById<MaterialButton>(R.id.btn_view_bookings).setOnClickListener {
            dialog.dismiss()
            startActivity(Intent(this, UserBookingsActivity::class.java))
        }

        view.findViewById<View>(R.id.btn_success_close)?.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
}