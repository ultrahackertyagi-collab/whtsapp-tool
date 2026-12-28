package com.kptyagi.bulkwhatsapp.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.kptyagi.bulkwhatsapp.R
import com.kptyagi.bulkwhatsapp.model.ContactItem
import com.kptyagi.bulkwhatsapp.model.MessageStatus

class ContactAdapter(
    private val items: MutableList<ContactItem>,
    private val onRemove: (Int) -> Unit
) : RecyclerView.Adapter<ContactAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvContactName)
        val tvPhone: TextView = view.findViewById(R.id.tvContactPhone)
        val tvStatus: TextView = view.findViewById(R.id.tvContactStatus)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDeleteContact)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contact, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val ctx = holder.itemView.context

        holder.tvName.text = if (item.name.isNotBlank()) item.name else "No Name"
        holder.tvPhone.text = "+${item.phone}"

        when (item.status) {
            MessageStatus.PENDING -> {
                holder.tvStatus.text = "PENDING"
                holder.tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.status_pending))
            }
            MessageStatus.SENDING -> {
                holder.tvStatus.text = "SENDING..."
                holder.tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.status_sending))
            }
            MessageStatus.SENT -> {
                holder.tvStatus.text = "SENT"
                holder.tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.status_sent))
            }
            MessageStatus.FAILED -> {
                holder.tvStatus.text = "FAILED"
                holder.tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.status_failed))
            }
        }

        holder.btnDelete.setOnClickListener {
            val adapterPos = holder.bindingAdapterPosition
            if (adapterPos != RecyclerView.NO_POSITION) {
                onRemove(adapterPos)
            }
        }
    }
}
