package com.android.xpot

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.firestore.FirebaseFirestore

class ParkingSlotsActivity : AppCompatActivity() {
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: SlotAdapter
    private val occupiedSlots = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_parking_slots)

        db = FirebaseFirestore.getInstance()

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        val parkingId = intent.getStringExtra("parkingId") ?: ""
        val parkingName = intent.getStringExtra("parkingName") ?: "Parking Area"
        val totalSlots = intent.getIntExtra("totalSlots", 20)
        val availableSlots = intent.getIntExtra("availableSlots", 0)

        findViewById<TextView>(R.id.tv_parking_name).text = parkingName
        findViewById<TextView>(R.id.tv_slots_count).text = "$availableSlots Slots Available"

        val rvSlots = findViewById<RecyclerView>(R.id.rv_slots)
        rvSlots.layoutManager = GridLayoutManager(this, 4)
        
        adapter = SlotAdapter((1..totalSlots).toList(), occupiedSlots)
        rvSlots.adapter = adapter

        if (parkingId.isNotEmpty()) {
            fetchOccupiedSlots(parkingId)
        }
    }

    private fun fetchOccupiedSlots(parkingId: String) {
        db.collection("bookings")
            .whereEqualTo("parkingId", parkingId)
            .whereEqualTo("status", "Active")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.e("ParkingSlots", "Listen failed.", e)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    occupiedSlots.clear()
                    for (doc in snapshot.documents) {
                        val spot = doc.getString("spotNumber")
                        if (spot != null) {
                            occupiedSlots.add(spot)
                        }
                    }
                    adapter.notifyDataSetChanged()
                    
                    // Update header count if needed (though dashboard handles it, real-time is better)
                    val avail = (adapter.itemCount - occupiedSlots.size).coerceAtLeast(0)
                    findViewById<TextView>(R.id.tv_slots_count).text = "$avail Slots Available"
                }
            }
    }
}

class SlotAdapter(
    private val slots: List<Int>,
    private val occupiedSlots: Set<String>
) : RecyclerView.Adapter<SlotAdapter.SlotViewHolder>() {

    class SlotViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tv_slot_name)
        val ivStatus: ImageView = view.findViewById(R.id.iv_slot_status)
        val container: View = view.findViewById(R.id.ll_slot_container)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SlotViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_slot_box, parent, false)
        return SlotViewHolder(view)
    }

    override fun onBindViewHolder(holder: SlotViewHolder, position: Int) {
        val slotName = "A-${String.format("%02d", slots[position])}"
        holder.tvName.text = slotName
        
        val context = holder.itemView.context
        if (occupiedSlots.contains(slotName)) {
            // Occupied styling
            holder.ivStatus.setImageResource(R.drawable.ic_person) // or keep ic_slots
            holder.ivStatus.setColorFilter(ContextCompat.getColor(context, R.color.md_theme_primary))
            holder.container.setBackgroundColor(ContextCompat.getColor(context, R.color.md_theme_primaryContainer))
            holder.tvName.setTextColor(ContextCompat.getColor(context, R.color.md_theme_onPrimaryContainer))
        } else {
            // Empty styling
            holder.ivStatus.setImageResource(R.drawable.ic_slots)
            holder.ivStatus.setColorFilter(ContextCompat.getColor(context, R.color.md_theme_outline))
            holder.container.setBackgroundColor(ContextCompat.getColor(context, android.R.color.transparent))
            holder.tvName.setTextColor(ContextCompat.getColor(context, R.color.md_theme_onSurface))
        }

        holder.itemView.setOnClickListener {
            if (occupiedSlots.contains(slotName)) {
                Toast.makeText(context, "$slotName is Occupied", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "$slotName is Available", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun getItemCount(): Int = slots.size
}