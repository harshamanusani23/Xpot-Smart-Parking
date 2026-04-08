package com.android.xpot

import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

@IgnoreExtraProperties
data class User(
    var uid: String = "",
    var fullName: String = "",
    var email: String = "",
    var role: String = "",
    @get:PropertyName("isApproved")
    @set:PropertyName("isApproved")
    var isApproved: Boolean = false,
    var walletBalance: Int = 450,
    var carNumber: String = "",
    var carType: String = "",
    var carModel: String = "",
    var carColor: String = "#000000"
)

@IgnoreExtraProperties
data class Parking(
    var id: String = "",
    var adminUid: String = "",
    var locationName: String = "",
    var totalSlots: Int = 0,
    var availableSlots: Int = 0,
    var pricePerHour: Int = 40,
    var distance: String = "0.3 km",
    var rating: Double = 4.5,
    var mapsUrl: String = ""
)

@IgnoreExtraProperties
data class Booking(
    var id: String = "",
    var userUid: String = "",
    var parkingId: String = "",
    var locationName: String = "",
    var spotNumber: String = "",
    var startTime: String = "",
    var endTime: String = "",
    var duration: Int = 0,
    var totalPaid: Int = 0,
    var status: String = "Active" // Active, Completed
)