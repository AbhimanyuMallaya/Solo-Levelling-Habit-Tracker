package com.stark.habitsystem

import android.app.Application
import com.stark.habitsystem.work.Reminders

class HabitSystemApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Reminders.createChannel(this)
    }
}
