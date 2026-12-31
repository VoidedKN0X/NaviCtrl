package com.vknxworks.navictrl

import com.vknxworks.navictrl.data.api.SignIns
import kotlinx.coroutines.NonCancellable
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import coil3.SingletonImageLoader
import com.vknxworks.navictrl.data.NotErasedException
import com.vknxworks.navictrl.data.api.SubsonicClient
import com.vknxworks.navictrl.data.auth.SessionManager
import com.vknxworks.navictrl.data.crypto.DataKeyStore
import com.vknxworks.navictrl.data.crypto.KeystoreWrapper
import com.vknxworks.navictrl.data.download.DownloadRepository
import com.vknxworks.navictrl.data.lyrics.LyricsRepository
import com.vknxworks.navictrl.data.net.CleartextPolicy
import com.vknxworks.navictrl.data.net.RedirectGuard
import com.vknxworks.navictrl.data.library.StarStore
import com.vknxworks.navictrl.data.lock.LockVault
import com.vknxworks.navictrl.data.lock.SealNow
import com.vknxworks.navictrl.data.settings.SettingsRepository
import com.vknxworks.navictrl.music.MusicController
import com.vknxworks.navictrl.music.MusicService
import com.vknxworks.navictrl.ui.lock.AppLock
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

/** Manual dependency container; one per process. */
class AppContainer(val context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Made first on purpose: it starts reading the settings file on a background thread straight away, so that
     * read runs while the main thread builds the HTTP client below, and [lockAtStart] (which still waits for
     * the stored settings, so nothing sees defaults) usually has nothing left to wait for.
     */
    val settings = SettingsRepository(context, appScope)

    /**
     * The key that encrypts the app's own files at rest (the download list, what's kept for music on this phone,
     * the saved queue and cached lyrics). Making this reads nothing: the Keystore is first asked on a background
     * thread, when one of those files is read or written.
     */
    val dataKeys = DataKeyStore(context.filesDir, KeystoreWrapper("navictrl_data_at_rest"))

    /** "Music on this phone": answers requests for the local library inside the app, before any network. */
    val localServer = com.vknxworks.navictrl.data.local.LocalServer(context, dataKeys, appScope)

    val http: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(localServer)
        .addInterceptor { chain ->
            sessions.goFirst(chain.request().url)
            if (sessions.refused(chain.request().url)) throw java.io.IOException(str(R.string.the_server_refused_the_sign_in))
            chain.proceed(chain.request())
        }
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val req = chain.request()
            // Requests that name NaviCtrl their own way (LRCLIB asks for the project's address) keep it.
            if (req.header("User-Agent") != null) chain.proceed(req)
            else chain.proceed(req.newBuilder().header("User-Agent", "NaviCtrl/${BuildConfig.VERSION_NAME} (Android)").build())
        }
        // Plain HTTP only to the user's own server (after they chose it), and never via a redirect
        // from an HTTPS request.
        .addNetworkInterceptor(CleartextPolicy.interceptor)
        // The Navidrome session header and the sign-in request never follow a redirect to another server.
        .addNetworkInterceptor(RedirectGuard.interceptor)
        .build()

    /**
     * For internet radio: stations are other people's servers, so this client knows nothing of yours (no sign-in,
     * no session header, no cookies). Many stations only broadcast over plain HTTP, which is allowed here: what they
     * send is public, and NaviCtrl sends them nothing.
     */
    val radioHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain -> chain.proceed(chain.request().newBuilder().header("User-Agent", "NaviCtrl/${BuildConfig.VERSION_NAME} (Android)").build()) }
            .build()
    }

    /** The app lock's PIN, fingerprint key and the key that seals the saved passwords while locked. */
    val vault = LockVault(context, "navictrl")

    /**
     * Whether there is still a lock from before the PIN. While the settings can't be read that isn't known, and nothing is
     * shown until it is ([SettingsRepository.stored]). Read once, synchronously, so the app never shows unlocked for a
     * moment at start.
     */
    val lockAtStart: Boolean = vault.enabled || runBlocking { runCatching { settings.current().appLock }.getOrDefault(false) }

    private val refusals by lazy { context.getSharedPreferences(SignIns.PREFS, Context.MODE_PRIVATE) }

    private val sealNow = SealNow { vault.enabled }

    val sessions: SessionManager = SessionManager(
        context, settings, http, vault, { sealNow() }, appScope,
        SignIns(
            load = { refusals.getStringSet(SignIns.KEY, null).orEmpty() },
            save = { refusals.edit().putStringSet(SignIns.KEY, it).apply() },
        ),
    )
    val stars = StarStore(context, sessions, appScope)
    val ratings = com.vknxworks.navictrl.data.library.RatingStore(context, sessions, appScope)
    val downloads = DownloadRepository(context, appScope, sessions, settings, http, dataKeys)
    val lyrics = LyricsRepository(context, http, sessions, settings, dataKeys)

    /**
     * An encrypted file with your own data (the download list, or the favourites and playlists of music on this
     * phone) can't be opened. Nothing is deleted or written over; the app shows what happened, with "Try again"
     * and "Start empty".
     */
    val dataUnreadable: StateFlow<Boolean> =
        combine(downloads.unreadable, localServer.unreadable) { a, b -> a || b }.stateIn(appScope, SharingStarted.Eagerly, false)

    /** "Start empty" may be offered: the key is lost, or the phone still didn't answer after "Try again". */
    val dataMayStartEmpty: StateFlow<Boolean> =
        combine(downloads.mayStartEmpty, localServer.mayStartEmpty) { a, b -> a || b }.stateIn(appScope, SharingStarted.Eagerly, false)

    /** "Try again": asks the Keystore for the data key once more and reads the files again. */
    fun retryUnreadableData() {
        downloads.reload()
        localServer.reloadState()
    }

    /**
     * "Start empty": the files that can't be opened are kept under another name, not deleted, and start empty. A data key
     * that's gone makes way for a new one and is kept too, so what was set aside comes back if it ever opens again.
     */
    suspend fun startEmptyData() {
        downloads.startEmpty()
        localServer.startEmpty()
    }

    val music by lazy { MusicController(context, this) }

    /** NaviCtrl is on screen. Set by the app's lifecycle observer. */
    val foreground = kotlinx.coroutines.flow.MutableStateFlow(false)

    private val _playlistEdits = MutableStateFlow(0)

    /** Goes up after every playlist change made in the app, so playlist lists and pages already open reload. */
    val playlistEdits: StateFlow<Int> = _playlistEdits.asStateFlow()

    fun playlistsChanged() = _playlistEdits.update { it + 1 }

    /**
     * Streamed songs are kept on disk so replays and skips back don't hit the network.
     * Size is read once at startup; null when turned off.
     *
     * Opening it reads its index from disk, so [init] already does that on a background thread right after
     * start. `lazy` is synchronised: whoever asks first while that is still running (the music service, on
     * the main thread) waits for the same instance, and never sees a half-made cache or makes a second one.
     */
    val playbackCache: SimpleCache? by lazy {
        val mb = runBlocking { settings.current().cacheMb }
        if (mb <= 0) null
        else SimpleCache(File(context.cacheDir, "media"), LeastRecentlyUsedCacheEvictor(mb * 1024L * 1024L), StandaloneDatabaseProvider(context))
    }

    /**
     * Signs out of the account [key] and clears what the app kept for it on the phone apart from
     * downloads: its songs in the playback cache, cached artwork and lyrics, and its saved queue.
     */
    suspend fun signOut(key: String) {
        val playing = sessions.active.value?.account?.key == key
        sessions.signOut(key)
        // Only now: when signing out didn't work, the music goes on.
        if (playing) withContext(Dispatchers.Main) { music.reset() }
        withContext(Dispatchers.IO) {
            runCatching {
                playbackCache?.let { cache ->
                    val prefix = cacheTag(key) + ":"
                    // Entries cached before keys carried the account are removed too.
                    cache.keys.filter { it.startsWith(prefix) || !TAGGED_KEY.containsMatchIn(it) }.forEach(cache::removeResource)
                }
            }
            runCatching { MusicController.forgetSavedQueue(context, key, dataKeys) }
            runCatching { lyrics.forgetAccount(key) }
            runCatching {
                SingletonImageLoader.get(context).let { loader ->
                    loader.memoryCache?.clear()
                    loader.diskCache?.clear()
                }
            }
        }
    }

    /** The app lock is on, either with a PIN or still the old one waiting for a PIN. */
    val lockEnabled: Boolean get() = vault.enabled || settings.settings.value.appLock

    /** Turns the app lock on with [pin]: the PIN seals the saved passwords from now on. */
    suspend fun enableLock(pin: String) {
        // Unlocked first, so the lock screen doesn't flash up while the PIN is being saved.
        AppLock.markUnlocked()
        withContext(Dispatchers.Default) { vault.setUp(pin) }
        settings.update { it.copy(appLock = true) }
        // The PIN counts from here on; what fails now is done at the next unlock.
        runCatching { sessions.sealPasswords() }
    }

    /**
     * Turns the app lock off (after the PIN was confirmed): passwords go back to Keystore-only encryption. Throws, with the
     * lock still on, when they can't now.
     */
    suspend fun disableLock() = sealNow.turnOff(vault, {
        // Still on: sealed again at once. What can't be saved now either is sealed at the next unlock.
        withContext(NonCancellable) {
            runCatching { settings.update { it.copy(appLock = true) } }
            runCatching { sessions.sealPasswords() }
        }
    }) {
        sessions.unsealPasswords()
        settings.update { it.copy(appLock = false) }
    }

    /**
     * The key behind the PIN can't be used any more and the fingerprint doesn't open the lock either. Unlike "Forgot
     * PIN?" everything stays but the saved passwords: those were sealed with the lost lock, so NaviCtrl asks you to sign in
     * again ([SessionManager.shut]). The old lock stays until [pin] is saved, so cut off before that, this can be done again.
     */
    suspend fun replaceLostLock(pin: String): Unit = withContext(Dispatchers.Default) { vault.setUp(pin) }

    /**
     * "Forgot PIN?": the sealed passwords can't be read any more, so forget every account, and the downloads, saved queue,
     * lyrics, playback cache and artwork kept for them. Throws, with the lock still on, when something couldn't be deleted:
     * it can be done again, also when the accounts are gone already.
     */
    suspend fun forgetEverything() {
        // First, because this can fail: then nothing is gone.
        sessions.forgetAllAccounts(settings::wipe)
        // Before its queue goes, or it would be saved again.
        withContext(Dispatchers.Main) { if (MusicService.running) runCatching { music.reset() } }
        val gone = listOf<suspend () -> Boolean>(
            { downloads.deleteEverything() },
            { lyrics.forgetEverything() },
            { withContext(Dispatchers.IO) { MusicController.forgetEveryQueue(context) } },
        ).map { delete -> runCatching { delete() }.getOrDefault(false) }.all { it }
        withContext(Dispatchers.IO) {
            // Only caches: NaviCtrl shows nothing of them without the account they belong to, and Android may clear them too.
            runCatching { playbackCache?.let { cache -> cache.keys.toList().forEach(cache::removeResource) } }
            runCatching {
                SingletonImageLoader.get(context).let { loader ->
                    loader.memoryCache?.clear()
                    loader.diskCache?.clear()
                }
            }
        }
        if (!gone) throw NotErasedException()
        vault.disable()
        AppLock.markUnlocked()
    }

    /** Locked: wipe the key from memory and drop the session, unless music or downloads need it. */
    fun onLocked() {
        vault.close()
        sessions.onLocked()
    }

    fun onUnlocked() {
        AppLock.markUnlocked()
        sessions.onUnlocked()
    }

    init {
        AppLock.onLocked = { onLocked() }
        sessions.mediaBusy = { MusicService.running || downloads.busy() }
        // The last download finished while the app is locked: nothing needs the sign-in any more.
        appScope.launch {
            downloads.entries.map { downloads.busy() }.distinctUntilChanged().collect { busy -> if (!busy) sessions.mediaStopped() }
        }
        // Open the playback cache off the main thread now, so starting music doesn't have to wait for it there.
        appScope.launch(Dispatchers.IO) { runCatching { playbackCache } }
    }

    /** Client for the signed-in account. Screens are only shown while signed in. */
    val api: SubsonicClient
        get() = sessions.active.value?.client ?: error("Not signed in")

    fun isOnCellular(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) && !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}

/** Short, stable tag for an account in playback-cache keys, so accounts never share cached songs. */
fun cacheTag(accountKey: String): String = SubsonicClient.md5(accountKey).take(12)

private val TAGGED_KEY = Regex("^[0-9a-f]{12}:")

val Context.container: AppContainer
    get() = (applicationContext as NaviCtrlApp).container
