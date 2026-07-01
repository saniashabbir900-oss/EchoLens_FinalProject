package com.echolens.app.ui.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import com.echolens.app.databinding.FragmentOnboardingPageBinding
import com.echolens.app.ui.base.BaseFragment

class OnboardingPageFragment : BaseFragment<FragmentOnboardingPageBinding>() {

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentOnboardingPageBinding.inflate(inflater, container, false)

    override fun bindViews() {
        val title = arguments?.getString(ARG_TITLE) ?: ""
        val description = arguments?.getString(ARG_DESCRIPTION) ?: ""
        val illustration = arguments?.getInt(ARG_ILLUSTRATION) ?: 0

        binding.tvTitle.text = title
        binding.tvDescription.text = description
        if (illustration != 0) binding.ivIllustration.setImageResource(illustration)
    }

    companion object {
        private const val ARG_TITLE = "title"
        private const val ARG_DESCRIPTION = "description"
        private const val ARG_ILLUSTRATION = "illustration"

        fun newInstance(title: String, description: String, illustrationRes: Int) =
            OnboardingPageFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_TITLE, title)
                    putString(ARG_DESCRIPTION, description)
                    putInt(ARG_ILLUSTRATION, illustrationRes)
                }
            }
    }
}
