package com.vknxworks.navictrl.data.auth

import okhttp3.HttpUrl
import com.vknxworks.navictrl.data.api.SignIns
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.vknxworks.navictrl.data.api.ApiException
import com.vknxworks.navictrl.data.api.ApiJson
import com.vknxworks.navictrl.data.api.SubsonicClient
import com.vknxworks.navictrl.data.api.ping
import com.vknxworks.navictrl.data.api.serverInfo
import com.vknxworks.navictrl.data.api.user
import com.vknxworks.navictrl.data.save
import com.vknxworks.navictrl.data.settings.SettingsRepository
import com.vknxworks.navictrl.data.lock.LockVault
import com.vknxworks.navictrl.data.net.CleartextPolicy
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import okhttp3.OkHttpClient
import com.vknxworks.navictrl.R
import com.vknxworks.navictrl.str

@Serializable
data class Account(
    val serverUrl: String,
    val username: String,
    /** Password encrypted with the Keystore. Needed to sign Subsonic requests and Navidrome sessions. */
    val passwordEnc: String,
    /** No longer used: auth salts are now fresh per request / per session. Kept so old saved accounts still load. */
    val salt: String = "",
    val serverVersion: String? = null,
    val isAdmin: Boolean = false,
) {
    val key: String get() = "$serverUrl|$username"

    /** "Music on this phone" instead of a Navidrome server. */
    val isLocal: Boolean get() = com.vknxworks.navictrl.data.local.LocalServer.isLocal(serverUrl)
    val serverName: String get() = if (isLocal) str(R.string.music_on_this_phone) else Uri.parse(serverUrl).host ?: serverUrl

    /** The address to show: the server's, or "On this phone". */
    val displayUrl: String get() = if (isLocal) str(R.string.on_this_phone) else serverUrl

    /** Nothing leaves the phone for the local library, so it never counts as an unencrypted connection. */
    val isEncrypted: Boolean get() = isLocal || serverUrl.startsWith("https://", ignoreCase = true)
}

/**
 * Thrown when HTTPS couldn't be reached for an address typed without a scheme. The UI asks the user
 * whether to try plain HTTP (which sends the password unencrypted) and calls signIn again with [httpUrl].
 */
class HttpFallbackNeeded(val httpUrl: String, cause: Throwable) :
    Exception(str(R.string.https_failed_try_http), cause)

data class ActiveSession(val account: Account, val client: SubsonicClient)

/** A saved sign-in that can't be opened. [busy]: the phone's secure storage only doesn't answer now; otherwise its key is lost. */
data class ShutSignIn(val account: Account, val busy: Boolean)

/** The list as it is saved. Throws when it is damaged. */
internal fun savedAccounts(text: String): List<Account> = ApiJson.decodeFromString(ListSerializer(Account.serializer()), text)

/**
 * Saved Navidrome accounts and the active one. Passwords never leave the Keystore-encrypted store and,
 * with the app lock on, are also sealed with the app lock's key, so they can only be read while it's unlocked.
 */
class SessionManager(
    private val context: Context,
    private val settings: SettingsRepository,
    private val http: OkHttpClient,
    private val vault: LockVault,
    /** Whether what is written now is sealed with the app lock's key. Asked with [mutex] held. */
    private val sealNow: () -> Boolean,
    private val scope: CoroutineScope,
    private val signIns: SignIns,
) {
    private val safe = settings.safe
    private val accountsKey = stringPreferencesKey("accounts")
    private val activeKey = stringPreferencesKey("active_account")

    /** The setting of the lock from before the PIN. See [LastList.find]. */
    private val oldLockKey = booleanPreferencesKey("app_lock")
    private val last = settings.lastAccounts

    /** The list came from the copy, and couldn't be saved in the settings yet. */
    private var rescued = false

    private fun mayKeep(prefs: Preferences) = vault.enabled || prefs[oldLockKey] != true

    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()

    private val _active = MutableStateFlow<ActiveSession?>(null)
    val active: StateFlow<ActiveSession?> = _active.asStateFlow()

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    /** The saved accounts have been read (their passwords may still be sealed while the app is locked). */
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val _shut = MutableStateFlow<ShutSignIn?>(null)

    /** The chosen account can't be opened, and so there is no session. What is saved stays as it is until you sign in again. */
    val shut: StateFlow<ShutSignIn?> = _shut.asStateFlow()

    /** Goes up when you signed in: pages that couldn't load ask again. */
    private val _signedIn = MutableStateFlow(0)
    val signedIn: StateFlow<Int> = _signedIn.asStateFlow()

    /** Retry was tapped or a page pulled down: a password the server refused may be sent once more. */
    fun tryAgain() {
        _active.value?.account?.let { signIns.tryAgain(it.signInId) }
    }

    /** The app was opened. */
    fun newStart() = signIns.newStart()

    /** Whether [url] would send a password the server refused: covers and songs carry the sign-in in their address. */
    fun refused(url: HttpUrl): Boolean = clientFor(url)?.signIn?.waits == true

    /** Before a cover or song: when nothing is known about the password, one small request goes first, not a page full of covers. */
    fun goFirst(url: HttpUrl) {
        val client = clientFor(url) ?: return
        try {
            runBlocking { client.goFirst() }
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw IOException(e)
        }
    }

    private fun clientFor(url: HttpUrl): SubsonicClient? = _active.value?.client?.takeIf {
        url.queryParameter("t") != null && it.isOwnServer(url.toString()) &&
            url.pathSegments.let { p -> p.size > 1 && p[p.size - 2] == "rest" && p.last() in MEDIA }
    }

    private val Account.signInId get() = SubsonicClient.md5(key).take(12)

    /** Held while the saved accounts are read, changed or written, so no change gets lost. */
    private val mutex = Mutex()

    private val texts = SavedTexts(
        KeystoreCrypto,
        object : Sealer {
            override val isOpen get() = vault.isOpen
            override fun isSealed(plain: String) = LockVault.isSealed(plain)
            override fun seal(plain: String) = vault.seal(plain)
            override fun open(sealed: String) = vault.open(sealed)
        },
    )

    /** The app is locked (only ever true with the app lock on). */
    @Volatile var isLocked = false
        private set

    /**
     * Set by the app: whether music is playing (or paused with a queue) or downloads are running.
     * Those keep the signed-in session in memory while the app is locked, so playback, media
     * controls, scrobbling and downloads carry on. Everything else drops it until the next unlock.
     */
    @Volatile var mediaBusy: () -> Boolean = { false }

    init {
        scope.launch { load() }
    }

    /** A saved list of accounts that couldn't be read. */
    @Volatile private var damaged: String? = null

    private suspend fun load() {
        // Not with the mutex: this waits while the settings can't be read, and "Forgot PIN?" has to work then too.
        // And for the settings themselves: they say how something is loaded, and with a session things are loaded.
        settings.real.first { it }
        mutex.withLock { read() }
    }

    private suspend fun read() {
        if (_loaded.value) return
        val prefs = safe.data.first()
        val found = last.find(prefs[accountsKey], mayKeep(prefs), ::savedAccounts)
        // Damaged: kept, or the next change would take its place. With a full storage, together with that change.
        damaged = found.damaged
        found.damaged?.let { saved -> runCatching { safe.save { it.keepAside(ASIDE, saved, System.currentTimeMillis()) } } }
        val list = found.list
        rescued = found.fromCopy && runCatching { write(list, prefs[activeKey]) }.isFailure
        _accounts.value = list
        _loaded.value = true
        // With the app lock on, the password can only be decrypted after unlocking; onUnlocked() continues.
        if (vault.enabled && !vault.isOpen) {
            isLocked = true
            return
        }
        runCatching { sealAll() }
        activateSaved()
        _ready.value = true
    }

    /** Waits until the saved accounts have been read. False: they can't be now. */
    suspend fun loadedOrNot(): Boolean = combine(_loaded, safe.unreadable) { loaded, not -> if (loaded) true else if (not) false else null }.filterNotNull().first()

    private suspend fun activateSaved() {
        val activeKeyValue = safe.data.first()[activeKey]
        val list = _accounts.value
        val acc = list.firstOrNull { it.key == activeKeyValue } ?: list.firstOrNull()
        if (acc != null) activate(acc) else none()
    }

    private fun none() {
        _active.value = null
        _shut.value = null
    }

    /** "Try again": opens the chosen account once more. */
    suspend fun retry() = mutex.withLock { openShut() }

    private suspend fun openShut() {
        val acc = _shut.value?.account ?: return
        _accounts.value.firstOrNull { it.key == acc.key }?.let { activate(it) } ?: activateSaved()
    }

    /** The phone's secure storage was busy: asked again by itself, further and further apart. */
    private var asking: Job? = null

    private fun askAgain() {
        if (asking?.isActive == true) return
        asking = scope.launch {
            for (pause in PAUSES) {
                delay(pause)
                mutex.withLock { if (!isLocked && _shut.value?.busy == true) openShut() }
                if (_shut.value?.busy != true) break
            }
        }
    }

    /** Encrypts a password for saving: with the Keystore, and also with the app lock's key when it's on. */
    private fun storePassword(password: String): String = try {
        texts.write(password, seal = sealNow()).orEmpty()
    } catch (e: LockedException) {
        throw ApiException(str(R.string.unlock_navictrl_first))
    }

    /** The app locked: forget the session and its password until the next unlock, unless music or downloads need it. */
    fun onLocked() {
        if (!vault.enabled) return
        isLocked = true
        if (!mediaBusy()) dropSession()
    }

    /** Music or the downloads stopped: if the app is locked, nothing needs the session any more. */
    fun mediaStopped() {
        if (isLocked && vault.enabled && !mediaBusy()) dropSession()
    }

    private fun dropSession() {
        scope.launch {
            mutex.withLock {
                if (!isLocked || mediaBusy()) return@withLock
                _ready.value = false
                none()
            }
        }
    }

    /** The app unlocked: decrypt the password and open the session again. */
    fun onUnlocked() {
        isLocked = false
        scope.launch {
            mutex.withLock {
                if (!_loaded.value) return@withLock // load() is still running and will activate it
                // If the app stopped between turning the lock on and sealing the passwords, they are still
                // only Keystore-encrypted: seal them now.
                runCatching { sealAll() }
                if (_active.value == null) activateSaved()
                _ready.value = true
            }
        }
    }

    /**
     * Saves every password the way it should be now: sealed with the app lock's key when that is on, and with a key of
     * today. One that can't be opened or sealed now stays as it is and doesn't keep the others from it. Call with [mutex] held.
     */
    private suspend fun sealAll() {
        if (vault.enabled && !vault.isOpen) return
        val seal = sealNow()
        save(_accounts.value.map { acc -> runCatching { acc.with(texts.again(acc.passwordEnc, seal)) }.getOrDefault(acc) })
    }

    /** The app lock was turned on: seal every saved password with its key too. */
    suspend fun sealPasswords() = mutex.withLock { sealAll() }

    /**
     * The app lock is being turned off (while unlocked): back to Keystore-only encryption. Throws when that can't be done
     * now; the lock has to stay on then, or the passwords would be lost with it.
     */
    suspend fun unsealPasswords() = mutex.withLock {
        save(_accounts.value.map { acc -> acc.with(texts.again(acc.passwordEnc, seal = false)) })
    }

    private fun Account.with(text: String?) = if (text == null || text == passwordEnc) this else copy(passwordEnc = text)

    /** The same accounts with their passwords saved another way. */
    private suspend fun save(list: List<Account>) {
        if (list == _accounts.value) return
        persist(list, safe.data.first()[activeKey])
        _active.value?.let { s -> list.firstOrNull { it.key == s.account.key }?.let { _active.value = s.copy(account = it) } }
    }

    /** "Forgot PIN?": the passwords can't be decrypted any more, so forget every account. [wipe] throws when that isn't possible. */
    suspend fun forgetAllAccounts(wipe: suspend () -> Unit) = mutex.withLock {
        last.change(null) { wipe(); false }
        rescued = false
        none()
        damaged = null
        _accounts.value = emptyList()
        isLocked = false
        _loaded.value = true
        _ready.value = true
    }

    /**
     * Checks the address and credentials, then saves and switches to the account.
     * An address without a scheme is tried over HTTPS only. If that fails with a connection error
     * (not a TLS/certificate error), [HttpFallbackNeeded] is thrown so the UI can ask before using
     * plain HTTP. An explicit http:// address is used as typed (the sign-in screen warns about it).
     */
    suspend fun signIn(address: String, username: String, password: String): Account {
        val raw = address.trim()
        val explicit = raw.startsWith("http://", true) || raw.startsWith("https://", true)
        val url = if (explicit) raw else "https://$raw"
        val client = SubsonicClient(url, username.trim(), password, http)
        // Plain HTTP only to an address on your own network (or VPN): over the internet the password would be
        // readable on the way. Accounts added before this rule keep working.
        client.baseUrl.toHttpUrlOrNull()?.let { u ->
            if (!u.isHttps && !com.vknxworks.navictrl.data.net.PrivateHosts.isPrivateHost(u.host)) {
                throw ApiException(str(R.string.error_http_public, u.host))
            }
        }
        // Only reached for an http:// address the user typed or confirmed in the "unencrypted" dialog.
        CleartextPolicy.allowServer(client.baseUrl)
        val (info, isAdmin) = try {
            val info = client.ping().serverInfo(client.baseUrl)
            if (info.type != null && !info.type.equals("navidrome", ignoreCase = true)) {
                throw ApiException(str(R.string.this_is_a_x_server_navictrl, info.type))
            }
            // Navidrome's own API powers the sortable song list; signing in to it also confirms admin rights.
            val isAdmin = runCatching { client.nativeLogin().isAdmin }
                .recoverCatching { client.user().adminRole }
                .getOrDefault(false)
            info to isAdmin
        } catch (e: ApiException) {
            // A real answer from the server (wrong password, not Navidrome).
            throw e
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: java.net.UnknownHostException) {
            throw e
        } catch (e: java.io.IOException) {
            // TLS and certificate failures never lead to HTTP: the server (or someone in between)
            // answered on the HTTPS port. Plain connection failures may offer HTTP, but only behind
            // the explicit "unencrypted" confirmation.
            if (explicit) throw e
            if (e.isTlsProblem()) {
                throw ApiException(str(R.string.tls_failed_sign_in, e.message ?: str(R.string.tls_error)))
            }
            throw HttpFallbackNeeded("http://$raw", e)
        }
        // Outside the block above: a save that fails says nothing about the connection, so it must never lead to HTTP.
        val account = mutex.withLock {
            // In here: whether it's sealed with the app lock's key has to stay true until it's saved.
            val new = Account(
                serverUrl = client.baseUrl,
                username = username.trim(),
                passwordEnc = storePassword(password),
                serverVersion = info.serverVersion,
                isAdmin = isAdmin,
            )
            persist(_accounts.value.filterNot { it.key == new.key } + new, new.key)
            signIns.savedAnew(new.signInId)
            activate(new, clientFor(new, password))
            new
        }
        _signedIn.value++
        return account
    }

    /**
     * Adds (or switches to) "Music on this phone": the songs stored on the phone, played without a server. Needs the
     * music permission, which the sign-in screen asks for first.
     */
    suspend fun signInLocal(): Account = mutex.withLock {
        val lib = com.vknxworks.navictrl.data.local.LocalServer
        _accounts.value.firstOrNull { it.isLocal }?.let { existing ->
            safe.save { it[activeKey] = existing.key }
            activate(existing)
            return@withLock existing
        }
        val client = SubsonicClient(lib.BASE_URL, lib.USER, lib.PASSWORD, http)
        val account = Account(
            serverUrl = client.baseUrl,
            username = lib.USER,
            passwordEnc = storePassword(lib.PASSWORD),
            serverVersion = null,
            isAdmin = false,
        )
        persist(_accounts.value.filterNot { it.key == account.key } + account, account.key)
        activate(account, client)
        account
    }

    private fun Throwable.isTlsProblem(): Boolean {
        var t: Throwable? = this
        while (t != null) {
            if (t is javax.net.ssl.SSLException ||
                t is java.security.cert.CertificateException ||
                t is java.security.cert.CertPathValidatorException
            ) return true
            t = t.cause
        }
        return false
    }

    suspend fun switchTo(key: String) = mutex.withLock {
        val acc = _accounts.value.firstOrNull { it.key == key } ?: return@withLock
        safe.save { it[activeKey] = key }
        activate(acc)
    }

    suspend fun signOut(key: String) = mutex.withLock {
        val remaining = _accounts.value.filterNot { it.key == key }
        val nextActive = if (_active.value?.account?.key == key) remaining.firstOrNull() else _active.value?.account
        persist(remaining, nextActive?.key, signedOut = true)
        signIns.savedAnew(SubsonicClient.md5(key).take(12))
        if (nextActive != null) activate(nextActive) else none()
    }

    fun updateAdmin(isAdmin: Boolean) {
        if (_active.value?.account?.isAdmin != !isAdmin) return
        scope.launch {
            mutex.withLock {
                val s = _active.value ?: return@withLock
                val updated = s.account.copy(isAdmin = isAdmin)
                _active.value = s.copy(account = updated)
                persist(_accounts.value.map { if (it.key == updated.key) updated else it }, updated.key)
            }
        }
    }

    private fun clientFor(acc: Account, password: String): SubsonicClient {
        // Reconnects always use the saved address and scheme; never switch an https account to http.
        if (!acc.isLocal) CleartextPolicy.allowServer(acc.serverUrl)
        return SubsonicClient(acc.serverUrl, acc.username, password, http, if (acc.isLocal) null else signIns.of(acc.signInId))
    }

    /** Opens [acc]; [shut] says so when that can't be done now. Call with [mutex] held. */
    private suspend fun activate(acc: Account, client: SubsonicClient? = null) {
        // "Music on this phone" has no password to open.
        val password = when {
            client != null -> null
            acc.isLocal -> Secret.Text(com.vknxworks.navictrl.data.local.LocalServer.PASSWORD)
            else -> withContext(Dispatchers.IO) { texts.read(acc.passwordEnc, wait = true) }
        }
        val shut = (password as? Secret.Unreadable)?.let { ShutSignIn(acc, it.busy) }
        // This one first, or the page for a first sign-in would show for a moment.
        if (shut != null) _shut.value = shut
        _active.value = (client ?: (password as? Secret.Text)?.let { clientFor(acc, it.value) })?.let { ActiveSession(acc, it) }
        _shut.value = shut
        if (shut?.busy == true) askAgain()
    }

    /** [signedOut]: you signed out yourself. With the last one what was set aside goes too: no other sign-in can be in it any more. */
    private suspend fun persist(list: List<Account>, activeKeyValue: String?, signedOut: Boolean = false) {
        // Not cut off halfway when the screen that asked for it is closed.
        withContext(NonCancellable) {
            val none = signedOut && list.isEmpty()
            if (none) withContext(Dispatchers.IO) { settings.dropAsides() }
            // Saved before the copy goes, or a stop in between would lose it.
            if (rescued) write(_accounts.value, activeKeyValue)
            rescued = false
            last.change(encode(list)) { write(list, activeKeyValue, dropAsides = none) }
            damaged = null
            _accounts.value = list
        }
    }

    private fun encode(list: List<Account>) = ApiJson.encodeToString(ListSerializer(Account.serializer()), list)

    /** Into the settings only. When that fails, everything stays as it was. True: there may be a copy, see [LastList.find]. */
    private suspend fun write(list: List<Account>, activeKeyValue: String?, dropAsides: Boolean = false): Boolean {
        var mayKeep = false
        safe.save { prefs ->
            if (dropAsides) prefs.dropAsides(ASIDE) else damaged?.let { prefs.keepAside(ASIDE, it, System.currentTimeMillis()) }
            prefs[accountsKey] = encode(list)
            mayKeep = mayKeep(prefs)
            if (activeKeyValue != null) prefs[activeKey] = activeKeyValue else prefs.remove(activeKey)
        }
        return mayKeep
    }

    private companion object {
        /** A list of accounts that couldn't be read is kept under this name and the time. */
        const val ASIDE = "accounts_unreadable_"
        val MEDIA = setOf("getCoverArt", "stream", "download")
        val PAUSES = listOf(1_000L, 4_000L, 15_000L, 60_000L, 300_000L)
    }
}

/** Keeps a list that can't be read under a name of its own. Once: it is found again at every start until another list is saved. */
internal fun androidx.datastore.preferences.core.MutablePreferences.keepAside(name: String, saved: String, now: Long) {
    if (asMap().none { (key, text) -> key.name.startsWith(name) && text == saved }) this[stringPreferencesKey(name + now)] = saved
}

internal fun androidx.datastore.preferences.core.MutablePreferences.dropAsides(name: String) {
    asMap().keys.filter { it.name.startsWith(name) }.forEach { remove(it) }
}
