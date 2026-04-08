package com.android.xpot

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

class AdminAccountAdapter(
    private var adminList: List<User>,
    private val onApprove: (User) -> Unit,
    private val onReject: (User) -> Unit,
    private val onEdit: ((User) -> Unit)? = null
) : RecyclerView.Adapter<AdminAccountAdapter.AdminViewHolder>() {

    class AdminViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val name: TextView = itemView.findViewById(R.id.tv_admin_name)
        val email: TextView = itemView.findViewById(R.id.tv_admin_email)
        val statusBadge: TextView = itemView.findViewById(R.id.tv_status_badge)
        val btnApprove: MaterialButton = itemView.findViewById(R.id.btn_approve)
        val btnReject: MaterialButton = itemView.findViewById(R.id.btn_reject)
        val btnEdit: MaterialButton = itemView.findViewById(R.id.btn_edit_admin)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AdminViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_account, parent, false)
        return AdminViewHolder(view)
    }

    override fun onBindViewHolder(holder: AdminViewHolder, position: Int) {
        val admin = adminList[position]
        holder.name.text = admin.fullName
        holder.email.text = admin.email

        if (admin.isApproved) {
            holder.statusBadge.text = "APPROVED"
            holder.statusBadge.setBackgroundResource(android.R.color.holo_green_dark)
            holder.btnApprove.visibility = View.GONE
            holder.btnReject.visibility = View.VISIBLE
            holder.btnEdit.visibility = View.VISIBLE
        } else {
            holder.statusBadge.text = "PENDING"
            holder.statusBadge.setBackgroundResource(android.R.color.holo_orange_dark)
            holder.btnApprove.visibility = View.VISIBLE
            holder.btnReject.visibility = View.VISIBLE
            holder.btnEdit.visibility = View.GONE
        }

        holder.btnApprove.setOnClickListener { onApprove(admin) }
        holder.btnReject.setOnClickListener { onReject(admin) }
        holder.btnEdit.setOnClickListener { onEdit?.invoke(admin) }
    }

    override fun getItemCount(): Int = adminList.size

    fun updateList(newList: List<User>) {
        adminList = newList
        notifyDataSetChanged()
    }
}