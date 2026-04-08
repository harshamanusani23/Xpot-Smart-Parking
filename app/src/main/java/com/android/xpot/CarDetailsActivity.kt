package com.android.xpot

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class CarDetailsActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    
    private lateinit var etCarNumber: TextInputEditText
    private lateinit var etCarType: TextInputEditText
    private lateinit var etCarModel: TextInputEditText
    private lateinit var ivCarGraphic: ImageView
    private lateinit var llColorPalette: LinearLayout
    private lateinit var btnSave: MaterialButton

    private var selectedColor: String = "#000000"

    private val carColors = listOf(
        "#000000", // Black
        "#FFFFFF", // White
        "#E2E8F0", // Silver
        "#EF4444", // Red
        "#3B82F6", // Blue
        "#10B981", // Green
        "#F59E0B", // Orange
        "#6366F1"  // Indigo
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_car_details)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        findViewById<View>(R.id.toolbar).setOnClickListener { finish() }

        etCarNumber = findViewById(R.id.et_car_number)
        etCarType = findViewById(R.id.et_car_type)
        etCarModel = findViewById(R.id.et_car_model)
        ivCarGraphic = findViewById(R.id.iv_car_graphic)
        llColorPalette = findViewById(R.id.ll_color_palette)
        btnSave = findViewById(R.id.btn_save_vehicle)

        setupColorPalette()
        loadCarDetails()

        btnSave.setOnClickListener {
            saveCarDetails()
        }
        
        findViewById<View>(R.id.fab_change_color).setOnClickListener {
            Toast.makeText(this, "Select a color from the palette below", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupColorPalette() {
        llColorPalette.removeAllViews()
        for (colorStr in carColors) {
            val colorView = layoutInflater.inflate(R.layout.item_color_circle, llColorPalette, false)
            val cardView = colorView.findViewById<MaterialCardView>(R.id.cv_color_inner)
            
            cardView.setCardBackgroundColor(Color.parseColor(colorStr))
            
            colorView.setOnClickListener {
                updateCarColor(colorStr)
            }
            
            llColorPalette.addView(colorView)
        }
    }

    private fun updateCarColor(colorStr: String) {
        selectedColor = colorStr
        ivCarGraphic.imageTintList = ColorStateList.valueOf(Color.parseColor(colorStr))
        
        // Visual feedback for selection
        for (i in 0 until llColorPalette.childCount) {
            val child = llColorPalette.getChildAt(i) as MaterialCardView
            val innerColor = carColors[i]
            if (innerColor == colorStr) {
                child.strokeWidth = 6
                child.strokeColor = ContextCompat.getColor(this, R.color.md_theme_primary)
            } else {
                child.strokeWidth = 0
            }
        }
    }

    private fun loadCarDetails() {
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    etCarNumber.setText(document.getString("carNumber") ?: "")
                    etCarType.setText(document.getString("carType") ?: "")
                    etCarModel.setText(document.getString("carModel") ?: "")
                    val color = document.getString("carColor") ?: "#000000"
                    updateCarColor(color)
                }
            }
    }

    private fun saveCarDetails() {
        val uid = auth.currentUser?.uid ?: return
        val carNumber = etCarNumber.text.toString().trim()
        val carType = etCarType.text.toString().trim()
        val carModel = etCarModel.text.toString().trim()

        if (carNumber.isEmpty()) {
            etCarNumber.error = "Plate number is required"
            return
        }

        val updates = hashMapOf<String, Any>(
            "carNumber" to carNumber,
            "carType" to carType,
            "carModel" to carModel,
            "carColor" to selectedColor
        )

        btnSave.isEnabled = false
        btnSave.text = "Saving..."

        db.collection("users").document(uid).update(updates)
            .addOnSuccessListener {
                btnSave.isEnabled = true
                btnSave.text = "Save Changes"
                Toast.makeText(this, "Vehicle updated!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                btnSave.isEnabled = true
                btnSave.text = "Save Changes"
                Toast.makeText(this, "Update failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}