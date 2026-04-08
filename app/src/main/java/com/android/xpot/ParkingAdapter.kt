package com.android.xpot

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.android.xpot.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip

class ParkingAdapter(
    private var parkingList: List<Parking>,
    private val onUpdate: ((Parking) -> Unit)? = null,
    private val onSelect: ((Parking) -> Unit)? = null
) : RecyclerView.Adapter<ParkingAdapter.ParkingViewHolder>() {

    class ParkingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val locationName: TextView = itemView.findViewById(R.id.tv_parking_location_name)
        val totalSlots: TextView? = itemView.findViewById(R.id.tv_total_slots)
        
        // Handle different IDs for availability across layouts
        val availableSlots: View? = itemView.findViewById(R.id.tv_available_slots) 
            ?: itemView.findViewById(R.id.chip_availability)
            
        val btnUpdate: View? = itemView.findViewById(R.id.btn_update_availability) ?: itemView.findViewById(R.id.btn_edit_slot)
        val btnSelect: View? = itemView.findViewById(R.id.btn_select_parking)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ParkingViewHolder {
        val layout = if (onSelect != null) R.layout.item_available_parking else R.layout.item_parking_details
        val view = LayoutInflater.from(parent.context).inflate(layout, parent, false)
        return ParkingViewHolder(view)
    }

    override fun onBindViewHolder(holder: ParkingViewHolder, position: Int) {
        val parking = parkingList[position]
        holder.locationName.text = parking.locationName
        
        holder.totalSlots?.text = "Capacity: ${parking.totalSlots} slots"
        
        val availText = if (onSelect != null) "${parking.availableSlots} spots left" else "Available: ${parking.availableSlots}"
        
        val view = holder.availableSlots
        if (view is TextView) {
            view.text = availText
        } else if (view is Chip) {
            view.text = availText
        }

        holder.btnUpdate?.setOnClickListener { onUpdate?.invoke(parking) }
        holder.btnSelect?.setOnClickListener { onSelect?.invoke(parking) }
    }

    override fun getItemCount(): Int = parkingList.size

    fun updateList(newList: List<Parking>) {
        parkingList = newList
        notifyDataSetChanged()
    }
}