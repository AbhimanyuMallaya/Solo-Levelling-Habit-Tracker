package com.stark.habitsystem

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stark.habitsystem.ui.App
import com.stark.habitsystem.ui.MainViewModel
import com.stark.habitsystem.ui.theme.HabitSystemTheme
import com.stark.habitsystem.work.Reminders

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HabitSystemTheme {
                val player by vm.player.collectAsStateWithLifecycle()
                // Ask for notification permission once the player has finished onboarding.
                LaunchedEffect(player?.onboarded) {
                    if (player?.onboarded == true) requestNotificationPermission()
                }
                App(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The day may have rolled over while the app was in the background.
        vm.refreshDay()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Reminders.canNotify(this)) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
