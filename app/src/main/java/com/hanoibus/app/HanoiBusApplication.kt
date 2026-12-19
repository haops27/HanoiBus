package com.hanoibus.app

import android.app.Application
import com.hanoibus.app.data.local.DatabaseSeeder
import com.hanoibus.app.data.local.HanoiBusDatabase
import com.hanoibus.app.data.local.SessionManager
import com.hanoibus.app.data.repository.AuthRepository
import com.hanoibus.app.data.repository.CardRepository
import com.hanoibus.app.data.repository.NotificationRepository
import com.hanoibus.app.data.repository.RouteRepository
import com.hanoibus.app.data.repository.TripRepository
import com.hanoibus.app.domain.RouteFinder
import com.hanoibus.app.ui.navigation.JourneySelectionHolder
import com.hanoibus.app.util.LocalNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration

class HanoiBusApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: HanoiBusDatabase
        private set
    lateinit var seeder: DatabaseSeeder
        private set
    lateinit var authRepository: AuthRepository
        private set
    lateinit var routeRepository: RouteRepository
        private set
    lateinit var cardRepository: CardRepository
        private set
    lateinit var tripRepository: TripRepository
        private set
    lateinit var notificationRepository: NotificationRepository
        private set
    lateinit var routeFinder: RouteFinder
        private set
    lateinit var sessionManager: SessionManager
        private set
    lateinit var journeySelectionHolder: JourneySelectionHolder
        private set

    private val _isDatabaseReady = MutableStateFlow(false)
    val isDatabaseReady: StateFlow<Boolean> = _isDatabaseReady.asStateFlow()

    override fun onCreate() {
        super.onCreate()

        // Configure osmdroid user-agent early to avoid blank tiles.
        Configuration.getInstance().userAgentValue = packageName
        LocalNotificationHelper.createNotificationChannel(this)

        database = HanoiBusDatabase.getInstance(this)
        seeder = DatabaseSeeder(this, database)

        authRepository = AuthRepository(
            database = database,
            userDao = database.userDao(),
            transitCardDao = database.transitCardDao(),
            transactionDao = database.transactionDao()
        )
        routeRepository = RouteRepository(
            routeDao = database.routeDao(),
            stopDao = database.stopDao(),
            routeStopDao = database.routeStopDao(),
            routePolylineDao = database.routePolylineDao()
        )
        cardRepository = CardRepository(
            transitCardDao = database.transitCardDao(),
            transactionDao = database.transactionDao()
        )
        tripRepository = TripRepository(database.tripHistoryDao())
        notificationRepository = NotificationRepository(database.notificationDao())
        routeFinder = RouteFinder(routeRepository)
        sessionManager = SessionManager(this)
        journeySelectionHolder = JourneySelectionHolder()

        appScope.launch {
            runCatching { seeder.seedIfNeeded() }
            _isDatabaseReady.value = true
        }
    }
}
