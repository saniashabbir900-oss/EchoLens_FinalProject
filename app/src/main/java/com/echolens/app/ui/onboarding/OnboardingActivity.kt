package com.echolens.app.ui.onboarding

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.echolens.app.R
import com.echolens.app.data.preferences.AppPreferences
import com.echolens.app.databinding.ActivityOnboardingBinding
import com.echolens.app.service.audio.AudioCaptureService
import com.echolens.app.service.capture.FloatingBubbleService
import com.echolens.app.ui.base.BaseActivity
import com.echolens.app.ui.main.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class OnboardingActivity : BaseActivity<ActivityOnboardingBinding>() {

    @Inject lateinit var appPreferences: AppPreferences

    private val requiredPermissions = buildList {
        add(Manifest.permission.RECORD_AUDIO)
        add(Manifest.permission.CAMERA)
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.READ_CONTACTS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.all { it }) {
            requestOverlayPermissionIfNeeded()
        }
    }

    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        onAllPermissionsGranted()
    }

    override fun inflateBinding(inflater: LayoutInflater) =
        ActivityOnboardingBinding.inflate(inflater)

    override fun onViewReady(savedInstanceState: Bundle?) {
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(top = bars.top, bottom = bars.bottom)
            insets
        }

        lifecycleScope.launch {
            if (appPreferences.hasCompletedOnboarding.first()) {
                launchMain()
                return@launch
            }
            setupViewPager()
        }
    }

    private fun setupViewPager() {
        val adapter = OnboardingAdapter(this)
        binding.viewPager.adapter = adapter
        binding.viewPager.isUserInputEnabled = true

        setupDots(OnboardingAdapter.PAGE_COUNT)

        binding.viewPager.registerOnPageChangeCallback(object : androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateDots(position)
                binding.btnGetStarted.isVisible = position == OnboardingAdapter.PAGE_COUNT - 1
            }
        })

        binding.btnGetStarted.setOnClickListener {
            permissionLauncher.launch(requiredPermissions)
        }
    }

    private fun setupDots(count: Int) {
        val dotSize = (8 * resources.displayMetrics.density).toInt()
        val dotMargin = (4 * resources.displayMetrics.density).toInt()
        binding.tabDots.removeAllViews()
        repeat(count) { index ->
            val dot = View(this).apply {
                background = ContextCompat.getDrawable(this@OnboardingActivity, R.drawable.bg_tab_indicator)
                isSelected = index == 0
            }
            binding.tabDots.addView(dot, LinearLayout.LayoutParams(dotSize, dotSize).apply {
                setMargins(dotMargin, 0, dotMargin, 0)
            })
        }
    }

    private fun updateDots(selectedIndex: Int) {
        repeat(binding.tabDots.childCount) { i ->
            binding.tabDots.getChildAt(i).isSelected = i == selectedIndex
        }
    }

    private fun requestOverlayPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            overlayPermissionLauncher.launch(intent)
        } else {
            onAllPermissionsGranted()
        }
    }

    private fun onAllPermissionsGranted() {
        lifecycleScope.launch {
            appPreferences.setOnboardingDoneSync(true)
            startForegroundService(Intent(this@OnboardingActivity, AudioCaptureService::class.java))
            startForegroundService(Intent(this@OnboardingActivity, FloatingBubbleService::class.java))
            launchMain()
        }
    }

    private fun launchMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
