package com.echolens.app.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.os.bundleOf
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.FragmentNavigatorExtras
import androidx.navigation.fragment.findNavController
import com.echolens.app.R
import com.echolens.app.databinding.FragmentHomeBinding
import com.echolens.app.ui.base.BaseFragment
import com.echolens.app.ui.home.adapter.EchoCardAdapter
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeFragment : BaseFragment<FragmentHomeBinding>() {

    private val viewModel: HomeViewModel by viewModels()
    private lateinit var adapter: EchoCardAdapter

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentHomeBinding.inflate(inflater, container, false)

    override fun bindViews() {
        adapter = EchoCardAdapter { echo, sharedView ->
            val extras = FragmentNavigatorExtras(sharedView to "echo_photo_${echo.id}")
            val args = androidx.core.os.bundleOf("echoId" to echo.id)
            findNavController().navigate(R.id.action_home_to_detail, args, null, extras)
        }
        binding.rvEchoes.adapter = adapter
        binding.rvEchoes.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
    }

    override fun bindListeners() {
        binding.fabCapture.setOnClickListener {
            viewModel.triggerCapture()
            it.animate().scaleX(1.2f).scaleY(1.2f).setDuration(80).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(80).start()
            }.start()
        }
    }

    override fun bindObservers() {
        viewModel.state.collectLatestInFragment { state ->
            binding.progressBar.isVisible = state is HomeState.Loading
            binding.rvEchoes.isVisible = state is HomeState.Success
            binding.emptyState.root.isVisible = state is HomeState.Empty

            when (state) {
                is HomeState.Success -> adapter.submitList(state.echoes)
                is HomeState.Empty -> {
                    binding.emptyState.tvEmptyTitle.text = getString(R.string.empty_home_title)
                    binding.emptyState.tvEmptySubtitle.text = getString(R.string.empty_home_subtitle)
                    binding.emptyState.ivIllustration.setImageResource(R.drawable.ic_empty_home)
                }
                else -> {}
            }
        }
    }
}
