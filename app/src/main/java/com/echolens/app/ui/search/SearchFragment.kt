package com.echolens.app.ui.search

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.FragmentNavigatorExtras
import androidx.navigation.fragment.findNavController
import com.echolens.app.R
import com.echolens.app.databinding.FragmentSearchBinding
import com.echolens.app.ui.base.BaseFragment
import com.echolens.app.ui.home.adapter.EchoCardAdapter
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SearchFragment : BaseFragment<FragmentSearchBinding>() {

    private val viewModel: SearchViewModel by viewModels()
    private lateinit var adapter: EchoCardAdapter

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentSearchBinding.inflate(inflater, container, false)

    override fun bindViews() {
        adapter = EchoCardAdapter { echo, sharedView ->
            val extras = FragmentNavigatorExtras(sharedView to "echo_photo_${echo.id}")
            val args = androidx.core.os.bundleOf("echoId" to echo.id)
            findNavController().navigate(R.id.action_search_to_detail, args, null, extras)
        }
        binding.rvResults.adapter = adapter
        binding.rvResults.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
    }

    override fun bindListeners() {
        binding.etSearch.addTextChangedListener { editable ->
            viewModel.onQueryChanged(editable?.toString() ?: "")
        }
    }

    override fun bindObservers() {
        viewModel.state.collectLatestInFragment { state ->
            binding.progressBar.isVisible = state is SearchState.Loading
            binding.rvResults.isVisible = state is SearchState.Results
            binding.emptyState.root.isVisible = state is SearchState.Empty || state is SearchState.Idle

            when (state) {
                is SearchState.Results -> adapter.submitList(state.echoes)
                is SearchState.Idle -> {
                    binding.emptyState.tvEmptyTitle.text = getString(R.string.search_hint_title)
                    binding.emptyState.tvEmptySubtitle.text = getString(R.string.search_hint_subtitle)
                }
                is SearchState.Empty -> {
                    binding.emptyState.tvEmptyTitle.text = getString(R.string.no_results_title)
                    binding.emptyState.tvEmptySubtitle.text = getString(R.string.no_results_subtitle, state.query)
                    adapter.submitList(emptyList())
                }
                else -> {}
            }
        }
    }
}
