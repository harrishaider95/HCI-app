package com.examready.app

import android.app.Application
import com.examready.app.data.local.ExamReadyDatabase
import com.examready.app.data.local.UserPreferencesDataStore
import com.examready.app.data.remote.AiApiClient
import com.examready.app.data.remote.ExamReadyAiApi
import com.examready.app.data.remote.FirestoreRepository
import com.examready.app.util.ConnectivityObserver
import com.examready.app.worker.NotificationChannels
import com.examready.app.worker.ReminderScheduler
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class AppContainer(application: Application) {
    val firebaseApp: FirebaseApp = FirebaseApp.getApps(application).firstOrNull()
        ?: FirebaseApp.initializeApp(
            application,
            FirebaseOptions.Builder()
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setStorageBucket(BuildConfig.FIREBASE_STORAGE_BUCKET)
                .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
                .build()
        )

    init {
        // App Check: proves to Firebase that requests come from the real ExamReady app.
        runCatching {
            FirebaseAppCheck.getInstance(firebaseApp)
                .installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
        }
    }

    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance(firebaseApp) }

    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(firebaseApp, BuildConfig.FIRESTORE_DATABASE_ID).apply {
            firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
        }
    }

    val database: ExamReadyDatabase by lazy { ExamReadyDatabase.getInstance(application) }
    val preferencesStore: UserPreferencesDataStore by lazy { UserPreferencesDataStore(application) }
    val aiApi: ExamReadyAiApi by lazy { com.examready.app.data.remote.FirebaseAiApi(firebaseApp) }
    val firestoreRepo: FirestoreRepository by lazy { FirestoreRepository(auth, firestore) }
    val connectivityObserver: ConnectivityObserver by lazy { ConnectivityObserver(application) }
}

class ExamReadyApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannels.ensureCreated(this)
        ReminderScheduler.scheduleDaily(this)
        ReminderScheduler.scheduleRecall(this)
    }
}
