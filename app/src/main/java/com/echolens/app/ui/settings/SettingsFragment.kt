package com.echolens.app.ui.settings

import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import com.echolens.app.R
import com.echolens.app.databinding.FragmentSettingsBinding
import com.echolens.app.service.audio.AudioCaptureService
import com.echolens.app.service.capture.FloatingBubbleService
import com.echolens.app.ui.base.BaseFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SettingsFragment : BaseFragment<FragmentSettingsBinding>() {

    private val viewModel: SettingsViewModel by viewModels()

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentSettingsBinding.inflate(inflater, container, false)

    override fun bindListeners() {
        binding.switchAutoTranscribe.setOnCheckedChangeListener { _, checked ->
            viewModel.setAutoTranscribe(checked)
        }

        binding.switchShowBubble.setOnCheckedChangeListener { _, checked ->
            viewModel.setShowBubble(checked)
            val intent = Intent(requireContext(), FloatingBubbleService::class.java)
            if (checked) requireContext().startForegroundService(intent)
            else requireContext().stopService(intent)
        }

        binding.btnClearAll.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.clear_all_title)
                .setMessage(R.string.clear_all_message)
                .setPositiveButton(R.string.clear_all) { _, _ ->
                    viewModel.clearAllData {
                        com.google.android.material.snackbar.Snackbar
                            .make(binding.root, R.string.cleared_success, com.google.android.material.snackbar.Snackbar.LENGTH_SHORT)
                            .show()
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    override fun bindObservers() {
        viewModel.state.collectLatestInFragment { state ->
            binding.switchAutoTranscribe.isChecked = state.autoTranscribe
            binding.switchShowBubble.isChecked = state.showBubble
            binding.progressClearing.isVisible = state.isClearing
        }
    }
}
