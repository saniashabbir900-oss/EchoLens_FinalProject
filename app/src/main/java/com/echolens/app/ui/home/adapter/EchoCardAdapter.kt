package com.echolens.app.ui.home.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.echolens.app.R
import com.echolens.app.databinding.ItemEchoCardBinding
import com.echolens.app.domain.model.Echo
import com.google.android.material.chip.Chip
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EchoCardAdapter(
    private val onClick: (Echo, View) -> Unit
) : ListAdapter<Echo, EchoCardAdapter.ViewHolder>(EchoDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemEchoCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onClick)
    }

    class ViewHolder(private val binding: ItemEchoCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

        fun bind(echo: Echo, onClick: (Echo, View) -> Unit) {
            binding.tvTimestamp.text = dateFormat.format(Date(echo.timestamp))
            binding.tvAddress.text = echo.address
            binding.tvTitle.text = echo.title

            val snippet = when {
                echo.isTranscribed && echo.transcription.isNotBlank() -> echo.transcription
                echo.isTranscribed && echo.transcription.isBlank() ->
                    binding.root.context.getString(R.string.transcription_failed)
                else -> binding.root.context.getString(R.string.transcribing)
            }
            val failedColor = binding.root.context.getColor(android.R.color.holo_orange_dark)
            val normalColor = binding.root.context.getColor(android.R.color.darker_gray)
            binding.tvTranscriptSnippet.setTextColor(
                if (echo.isTranscribed && echo.transcription.isBlank()) failedColor else normalColor
            )
            binding.tvTranscriptSnippet.text = snippet

            binding.accentBar.setBackgroundColor(
                runCatching { Color.parseColor(echo.category.color) }.getOrDefault(Color.parseColor("#6750A4"))
            )

            val photoFile = echo.photoFilePath?.let { File(it) }
            if (photoFile?.exists() == true) {
                Glide.with(binding.root)
                    .load(photoFile)
                    .centerCrop()
                    .placeholder(R.drawable.ic_microphone)
                    .into(binding.ivThumbnail)
            } else {
                binding.ivThumbnail.setImageResource(R.drawable.ic_microphone)
            }

            binding.ivThumbnail.transitionName = "echo_photo_${echo.id}"

            binding.chipGroupPeople.removeAllViews()
            echo.taggedPeople.forEach { name ->
                val chip = Chip(binding.root.context).apply {
                    text = name
                    isClickable = false
                    textSize = 10f
                }
                binding.chipGroupPeople.addView(chip)
            }
            // Prevent the RecyclerView from stealing horizontal scroll events
            binding.scrollPeople.setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                        v.parent.requestDisallowInterceptTouchEvent(true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        v.parent.requestDisallowInterceptTouchEvent(false)
                }
                false
            }

            binding.root.setOnClickListener { onClick(echo, binding.ivThumbnail) }
        }
    }
}
