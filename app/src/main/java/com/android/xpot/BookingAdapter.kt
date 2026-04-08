package com.android.xpot

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.android.xpot.R
import com.google.android.material.chip.Chip

class BookingAdapter(private val bookingList: List<Booking>) :
    RecyclerView.Adapter<BookingAdapter.BookingViewHolder>() {

    class BookingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val locationName: TextView = itemView.findViewById(R.id.tv_booking_location_name)
        val spot: TextView = itemView.findViewById(R.id.tv_spot_label)
        val startTime: TextView = itemView.findViewById(R.id.tv_start_time)
        val endTime: TextView = itemView.findViewById(R.id.tv_end_time)
        val totalPaid: TextView = itemView.findViewById(R.id.tv_total_paid)
        val statusChip: Chip = itemView.findViewById(R.id.chip_status)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookingViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_booking_card, parent, false)
        return BookingViewHolder(view)
    }

    override fun onBindViewHolder(holder: BookingViewHolder, position: Int) {
        val booking = bookingList[position]
        holder.locationName.text = booking.locationName
        holder.spot.text = "Spot: ${booking.spotNumber}"
        holder.startTime.text = booking.startTime
        holder.endTime.text = booking.endTime
        holder.totalPaid.text = "₹${booking.totalPaid}.00"
        holder.statusChip.text = booking.status
        
        // Dynamic styling for status
        if (booking.status == "Active") {
            holder.statusChip.setChipBackgroundColorResource(R.color.success_green)
            holder.statusChip.setTextColor(holder.itemView.context.getColor(R.color.white))
        }
    }

    override fun getItemCount(): Int = bookingList.size
}