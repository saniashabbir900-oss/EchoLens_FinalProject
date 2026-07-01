package com.echolens.app.ui.onboarding

import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.echolens.app.R

class OnboardingAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {

    override fun getItemCount() = PAGE_COUNT

    override fun createFragment(position: Int) = OnboardingPageFragment.newInstance(
        title = PAGES[position].first,
        description = PAGES[position].second,
        illustrationRes = PAGES[position].third
    )

    companion object {
        const val PAGE_COUNT = 3

        private val PAGES = listOf(
            Triple(
                "Never forget what matters",
                "Your brain loses details fast. EchoLens captures the last 30 seconds whenever something important is said.",
                R.drawable.ic_empty_home
            ),
            Triple(
                "Double-tap the bubble",
                "A floating button stays on screen. Double-tap it anytime to save audio, a photo, your location, and who you're with.",
                R.drawable.ic_microphone
            ),
            Triple(
                "Find it instantly later",
                "Search in plain words: \"what did the doctor say?\" or \"restaurant my friend recommended\". EchoLens finds the exact moment.",
                R.drawable.ic_empty_search
            )
        )
    }
}
