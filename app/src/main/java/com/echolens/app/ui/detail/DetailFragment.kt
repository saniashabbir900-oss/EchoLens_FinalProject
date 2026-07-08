package com.echolens.app.ui.detail

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.bumptech.glide.Glide
import com.echolens.app.R
import com.echolens.app.databinding.FragmentDetailBinding
import com.echolens.app.domain.model.Echo
import com.echolens.app.ui.base.BaseFragment
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "DetailFragment"

@AndroidEntryPoint
class DetailFragment : BaseFragment<FragmentDetailBinding>() {

    private val viewModel: DetailViewModel by viewModels()
    private val args: DetailFragmentArgs by navArgs()
    private val dateFormat = SimpleDateFormat("EEEE, MMMM d 'at' h:mm a", Locale.getDefault())

    // Mutable snapshot of the current people list, kept in sync with Flow emissions
    private var currentPeople = mutableListOf<String>()

    private val pickContact = registerForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri == null) return@registerForActivityResult
        val name = resolveContactName(uri) ?: return@registerForActivityResult
        if (!currentPeople.contains(name)) {
            currentPeople.add(name)
            viewModel.updatePeople(args.echoId, currentPeople)
        }
    }

    private fun resolveContactName(uri: Uri): String? {
        return requireContext().contentResolver.query(
            uri,
            arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
            null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentDetailBinding.inflate(inflater, container, false)

    override fun bindViews() {
        binding.ivHeader.transitionName = "echo_photo_${args.echoId}"
        postponeEnterTransition()
        viewModel.loadEcho(args.echoId)
    }

    override fun bindListeners() {
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.btnDelete.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_echo_title)
                .setMessage(R.string.delete_echo_message)
                .setPositiveButton(R.string.delete) { _, _ -> viewModel.deleteEcho(args.echoId) }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        binding.etTranscript.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val text = binding.etTranscript.text?.toString().orEmpty()
                if (text.isNotBlank()) {
                    viewModel.updateTranscription(args.echoId, text)
                }
            }
        }
    }

    override fun bindObservers() {
        viewModel.state.collectLatestInFragment { state ->
            when (state) {
                is DetailState.Loading -> binding.progressBar.isVisible = true
                is DetailState.Success -> renderEcho(state.echo)
                is DetailState.Deleted -> findNavController().navigateUp()
                is DetailState.Error -> findNavController().navigateUp()
            }
        }
    }

    private fun renderEcho(echo: Echo) {
        binding.progressBar.isVisible = false
        binding.contentGroup.isVisible = true

        binding.tvTimestamp.text = dateFormat.format(Date(echo.timestamp))
        binding.tvAddress.text = echo.address

        // Photo header
        val photoFile = echo.photoFilePath?.let { File(it) }
        if (photoFile?.exists() == true) {
            Glide.with(this)
                .load(photoFile)
                .centerCrop()
                .into(binding.ivHeader)
        }
        startPostponedEnterTransition()

        // Waveform + audio
        if (File(echo.audioFilePath).exists()) {
            binding.waveformView.setAudioFile(echo.audioFilePath)
        }
        binding.waveformView.onPlaybackStateChanged = { playing ->
            binding.btnPlayPause.setIconResource(
                if (playing) R.drawable.ic_pause else R.drawable.ic_play
            )
        }
        binding.btnPlayPause.setIconResource(R.drawable.ic_play)
        binding.btnPlayPause.setOnClickListener {
            binding.waveformView.togglePlayback()
        }

        // Transcript — only push DB value when the field isn't focused (user may be typing)
        Log.d(TAG, "renderEcho: isTranscribed=${echo.isTranscribed} transcription='${echo.transcription.take(60)}' hasFocus=${binding.etTranscript.hasFocus()}")
        if (!binding.etTranscript.hasFocus()) {
            when {
                echo.isTranscribed && echo.transcription.isNotBlank() -> {
                    Log.d(TAG, "renderEcho: setting transcript text")
                    binding.etTranscript.setText(echo.transcription)
                    binding.tilTranscript.helperText = null
                    binding.tilTranscript.setHelperTextColor(null)
                }
                echo.isTranscribed && echo.transcription.isBlank() -> {
                    Log.w(TAG, "renderEcho: transcription failed")
                    binding.etTranscript.text = null
                    binding.tilTranscript.helperText = getString(R.string.transcription_failed)
                    binding.tilTranscript.setHelperTextColor(
                        android.content.res.ColorStateList.valueOf(
                            requireContext().getColor(android.R.color.holo_orange_dark)
                        )
                    )
                }
                else -> {
                    Log.d(TAG, "renderEcho: still transcribing")
                    binding.etTranscript.text = null
                    binding.tilTranscript.helperText = getString(R.string.transcribing)
                    binding.tilTranscript.setHelperTextColor(null)
                }
            }
        } else {
            Log.d(TAG, "renderEcho: etTranscript has focus — skipping DB push")
        }

        // Open in Maps
        binding.btnOpenMaps.setOnClickListener {
            val encoded = URLEncoder.encode(echo.address, "UTF-8")
            val uri = Uri.parse("geo:${echo.latitude},${echo.longitude}?q=$encoded")
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        }

        // People chips
        buildPeopleChips(echo)

        // Share
        binding.btnShare.setOnClickListener {
            shareEcho(echo)
        }
    }

    private fun buildPeopleChips(echo: Echo) {
        currentPeople = echo.taggedPeople.toMutableList()
        binding.chipGroupPeople.removeAllViews()

        currentPeople.forEach { name ->
            val chip = Chip(requireContext()).apply {
                text = name
                isCloseIconVisible = true
                setOnCloseIconClickListener {
                    currentPeople.remove(name)
                    viewModel.updatePeople(echo.id, currentPeople)
                }
            }
            binding.chipGroupPeople.addView(chip)
        }

        val addChip = Chip(requireContext()).apply {
            text = getString(R.string.add_person)
            chipIcon = requireContext().getDrawable(R.drawable.ic_add)
            isChipIconVisible = true
            setOnClickListener { pickContact.launch(null) }
        }
        binding.chipGroupPeople.addView(addChip)
    }

    private fun shareEcho(echo: Echo) {
        val shareText = buildString {
            append("📍 ${echo.address}\n")
            append("🕐 ${dateFormat.format(Date(echo.timestamp))}\n")
            if (echo.transcription.isNotBlank()) {
                append("\n${echo.transcription}")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.share_echo)))
    }
}
