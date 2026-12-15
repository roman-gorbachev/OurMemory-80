package com.gorman.ourmemoryapp

import android.app.Application
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.gorman.ourmemoryapp.appcheck.AppCheckProviders
import com.gorman.ourmemoryapp.domain.repository.SettingsRepository
import com.gorman.ourmemoryapp.reminders.FavoriteAnniversaryScheduler
import com.gorman.ourmemoryapp.reminders.VictoryDayReminderScheduler
import com.yandex.mapkit.MapKitFactory
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

@HiltAndroidApp
class MyApp : Application() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.USE_FIREBASE_EMULATORS) {
            check(com.google.firebase.FirebaseApp.getInstance().options.projectId == "demo-ourmemory")
        } else {
            Firebase.appCheck.installAppCheckProviderFactory(AppCheckProviders.factory())
        }
        if (BuildConfig.MAPKIT_API_KEY.isNotBlank()) {
            MapKitFactory.setApiKey(BuildConfig.MAPKIT_API_KEY)
            MapKitFactory.initialize(this)
        }
        if (BuildConfig.USE_FIREBASE_EMULATORS) return
        FavoriteAnniversaryScheduler.schedule(this, Clock.systemDefaultZone())
        appScope.launch {
            if (settingsRepository.observeSettings().first().victoryDayReminder) {
                VictoryDayReminderScheduler.schedule(this@MyApp, Clock.systemDefaultZone())
            }
        }
    }
}
