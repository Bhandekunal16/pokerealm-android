
package com.example

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.firebase.FirebaseAuthDataSource
import com.example.data.firebase.FirestoreDataSource
import com.example.data.local.PokeRealmDatabase
import com.example.data.prefs.GamePreferencesRepository
import com.example.data.remote.PokemonApiService
import com.example.data.repository.AdventureProgressRepositoryImpl
import com.example.data.repository.AdventureRepositoryImpl
import com.example.data.repository.AuthRepositoryImpl
import com.example.data.repository.GameRepository
import com.example.data.repository.GameSyncRepositoryImpl
import com.example.data.repository.PokemonCatalogRepository
import com.example.domain.repository.AdventureProgressRepository
import com.example.domain.repository.AdventureRepository
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.GameSyncRepository
import com.example.domain.usecase.CollectTreasureUseCase
import com.example.domain.usecase.CompleteAdventureQuestUseCase
import com.example.domain.usecase.DeleteAccountUseCase
import com.example.domain.usecase.DiscoverLocationUseCase
import com.example.domain.usecase.ExploreLocationUseCase
import com.example.domain.usecase.PlayAsGuestUseCase
import com.example.domain.usecase.ResolvePuzzleUseCase
import com.example.domain.usecase.ResolveSyncConflictUseCase
import com.example.domain.usecase.RestoreAuthSessionUseCase
import com.example.domain.usecase.SignInWithGoogleUseCase
import com.example.domain.usecase.SignOutUseCase
import com.example.domain.usecase.SyncGameProgressUseCase
import com.example.domain.usecase.TriggerAdventureEventUseCase
import com.example.domain.world.GameClockManager
import com.example.nativefeatures.AchievementNotifier
import com.example.nativefeatures.ConnectivityMonitor
import com.example.nativefeatures.HapticEngine
import com.example.nativefeatures.SoundEngine
import com.google.firebase.FirebaseApp

private const val TAG = "PokeRealmApp"

class PokeRealmApp : Application(), ImageLoaderFactory {
    lateinit var database: PokeRealmDatabase
        private set

    lateinit var apiService: PokemonApiService
        private set

    lateinit var catalogRepository: PokemonCatalogRepository
        private set

    lateinit var repository: GameRepository
        private set

    lateinit var adventureRepository: AdventureRepository
        private set

    lateinit var adventureProgressRepository: AdventureProgressRepository
        private set

    lateinit var preferences: GamePreferencesRepository
        private set

  

    lateinit var connectivityMonitor: ConnectivityMonitor
        private set

    lateinit var hapticEngine: HapticEngine
        private set

    lateinit var soundEngine: SoundEngine
        private set

    lateinit var achievementNotifier: AchievementNotifier
        private set

    val gameClockManager: GameClockManager by lazy {
        GameClockManager()
    }


    val authDataSource: FirebaseAuthDataSource by lazy {
        FirebaseAuthDataSource(this)
    }

    val firestoreDataSource: FirestoreDataSource by lazy {
        FirestoreDataSource(this)
    }


    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(
            authDataSource,
            firestoreDataSource,
            preferences
        )
    }

    val syncRepository: GameSyncRepository by lazy {
        GameSyncRepositoryImpl(
            remoteDataSource = firestoreDataSource,
            gameRepository = repository,
            preferences = preferences,
            adventureProgressRepository = adventureProgressRepository
        )
    }


    val discoverLocationUseCase: DiscoverLocationUseCase by lazy {
        DiscoverLocationUseCase(
            adventureRepository,
            adventureProgressRepository,
            repository
        )
    }

    val exploreLocationUseCase: ExploreLocationUseCase by lazy {
        ExploreLocationUseCase(
            adventureRepository,
            adventureProgressRepository,
            discoverLocationUseCase
        )
    }

    val collectTreasureUseCase: CollectTreasureUseCase by lazy {
        CollectTreasureUseCase(
            adventureProgressRepository,
            repository
        )
    }

    val resolvePuzzleUseCase: ResolvePuzzleUseCase by lazy {
        ResolvePuzzleUseCase(
            adventureRepository,
            adventureProgressRepository,
            repository
        )
    }

    val completeAdventureQuestUseCase: CompleteAdventureQuestUseCase by lazy {
        CompleteAdventureQuestUseCase(
            adventureRepository,
            adventureProgressRepository,
            repository
        )
    }

    val triggerAdventureEventUseCase: TriggerAdventureEventUseCase by lazy {
        TriggerAdventureEventUseCase(
            adventureRepository,
            adventureProgressRepository,
            repository
        )
    }

    val restoreAuthSessionUseCase: RestoreAuthSessionUseCase by lazy {
        RestoreAuthSessionUseCase(authRepository)
    }

    val signInWithGoogleUseCase: SignInWithGoogleUseCase by lazy {
        SignInWithGoogleUseCase(
            authRepository,
            syncRepository
        )
    }

    val playAsGuestUseCase: PlayAsGuestUseCase by lazy {
        PlayAsGuestUseCase(authRepository)
    }

    val signOutUseCase: SignOutUseCase by lazy {
        SignOutUseCase(
            authRepository,
            syncRepository
        )
    }

    val deleteAccountUseCase: DeleteAccountUseCase by lazy {
        DeleteAccountUseCase(
            authRepository,
            syncRepository
        )
    }


    val syncGameProgressUseCase: SyncGameProgressUseCase by lazy {
        SyncGameProgressUseCase(syncRepository)
    }

    val resolveSyncConflictUseCase: ResolveSyncConflictUseCase by lazy {
        ResolveSyncConflictUseCase(syncRepository)
    }


    override fun onCreate() {
        super.onCreate()

        initializeFirebase()
        initializeCoreDependencies()
        initializeRepositories()
        initializeNativeFeatures()
    }

    private fun initializeFirebase() {
        try {
            val firebaseApp = FirebaseApp.getApps(this)
                .firstOrNull()
                ?: FirebaseApp.initializeApp(this)

            if (firebaseApp == null) {
                Log.e(TAG, "Firebase initialization failed: no default FirebaseApp")
            } else {
                Log.d(TAG, "Firebase initialized successfully")
            }
        } catch (exception: Exception) {
            Log.e(TAG, "Firebase initialization failed", exception)
        }
    }

    private fun initializeCoreDependencies() {
        database = PokeRealmDatabase.getInstance(this)
        apiService = PokemonApiService.create()
        preferences = GamePreferencesRepository(this)
    }

    private fun initializeRepositories() {
        catalogRepository = PokemonCatalogRepository(
            database,
            apiService
        )

        val onLocalChanged: suspend () -> Unit = {
            preferences.recordLocalModification()
        }

        repository = GameRepository(
            database,
            apiService,
            catalogRepository,
            onLocalChanged
        )

        adventureRepository = AdventureRepositoryImpl(
            database,
            catalogRepository
        )

        adventureProgressRepository = AdventureProgressRepositoryImpl(
            database,
            onLocalChanged
        )
    }

    private fun initializeNativeFeatures() {
        connectivityMonitor = ConnectivityMonitor(this)
        hapticEngine = HapticEngine(this)
        soundEngine = SoundEngine()
        achievementNotifier = AchievementNotifier(this)
    }


    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("pokemon_artwork_cache"))
                    .maxSizeBytes(100L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .build()
    }


    override fun onTerminate() {
        super.onTerminate()
    }
}
