package com.echolens.app.ui.home.adapter

import androidx.recyclerview.widget.DiffUtil
import com.echolens.app.domain.model.Echo

class EchoDiffCallback : DiffUtil.ItemCallback<Echo>() {
    override fun areItemsTheSame(oldItem: Echo, newItem: Echo) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: Echo, newItem: Echo) = oldItem == newItem
}
