package com.vknxworks.navictrl.ui.components
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.navictrl.ui.nav.AddAccountRoute
import com.vknxworks.navictrl.ui.nav.LocalNavigator
import com.vknxworks.navictrl.container
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vknxworks.navictrl.data.api.ApiException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.ui.res.stringResource
import com.vknxworks.navictrl.R
import com.vknxworks.navictrl.str

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ok<T>(val value: T) : Load<T>
    data class Err(val message: String) : Load<Nothing>
}

fun Throwable.friendlyMessage(): String = when (this) {
    is ApiException -> message ?: str(R.string.server_error)
    is UnknownHostException -> str(R.string.can_t_reach_the_server_check)
    // Saving something encrypted failed: nothing to do with the server or the network.
    is java.security.GeneralSecurityException, is java.security.ProviderException, is com.vknxworks.navictrl.data.auth.StorageBusyException -> str(R.string.storage_no_save)
    is java.net.ConnectException -> str(R.string.connection_refused_is_the_server_running)
    is java.net.SocketTimeoutException -> str(R.string.the_server_took_too_long_to)
    is javax.net.ssl.SSLException -> str(R.string.tls_failed, message ?: str(R.string.certificate_problem))
    is com.vknxworks.navictrl.data.NotSavedException -> str(R.string.not_saved_on_phone)
    is com.vknxworks.navictrl.data.NotErasedException -> str(R.string.lock_erase_failed)
    is com.vknxworks.navictrl.data.lock.LockStillOnException -> str(R.string.lock_off_failed)
    is IOException -> message ?: str(R.string.network_error)
    else -> message ?: this::class.simpleName ?: str(R.string.something_went_wrong)
}.redactAuth()

/** Subsonic sign-in parameters (user, token, salt, password) never show up in a message on screen. */
private val AUTH_QUERY = Regex("""([?&](?:u|t|s|p|jwt|apikey)=)[^&#\s]*""", RegexOption.IGNORE_CASE)

private fun String.redactAuth(): String = replace(AUTH_QUERY, "$1…")

/** Loads a value once and keeps it for the life of the screen's back stack entry. */
class Loader<T>(private val scope: CoroutineScope, private val block: suspend () -> T) {
    var state by mutableStateOf<Load<T>>(Load.Loading)
        private set
    var refreshing by mutableStateOf(false)
        private set
    private var job: Job? = null

    val value: T? get() = (state as? Load.Ok<T>)?.value

    init {
        reload()
    }

    /** Re-fetch. A silent reload keeps the current content on screen while it runs. */
    fun reload(silent: Boolean = false) {
        job?.cancel()
        if (!silent || state !is Load.Ok) state = Load.Loading
        refreshing = silent
        job = scope.launch {
            try {
                state = Load.Ok(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (!silent || state !is Load.Ok) state = Load.Err(e.friendlyMessage())
            } finally {
                refreshing = false
            }
        }
    }

    fun set(value: T) {
        state = Load.Ok(value)
    }
}

/** Incrementally loaded list for big libraries. */
class PagedLoader<T>(
    private val scope: CoroutineScope,
    private val pageSize: Int = 100,
    private val fetch: suspend (start: Int, limit: Int) -> Pair<List<T>, Int>,
) {
    val items = mutableStateListOf<T>()
    var total by mutableStateOf(-1)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private var job: Job? = null

    val endReached: Boolean get() = total >= 0 && items.size >= total

    init {
        loadMore()
    }

    fun loadMore() {
        if (loading || endReached) return
        loading = true
        job = scope.launch {
            try {
                val (page, count) = fetch(items.size, pageSize)
                items.addAll(page)
                total = if (page.isEmpty()) items.size else count
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                error = e.friendlyMessage()
            } finally {
                loading = false
            }
        }
    }

    fun refresh() {
        job?.cancel()
        loading = false
        items.clear()
        total = -1
        error = null
        loadMore()
    }
}

class LoaderStore : ViewModel() {
    val map = mutableMapOf<String, Any>()
}

@Composable
fun <T> rememberLoader(key: String, block: suspend () -> T): Loader<T> {
    val store: LoaderStore = viewModel()
    @Suppress("UNCHECKED_CAST")
    return remember(key) { store.map.getOrPut("L:$key") { Loader(store.viewModelScope, block) } as Loader<T> }
}

@Composable
fun <T> rememberPagedLoader(key: String, pageSize: Int = 100, fetch: suspend (Int, Int) -> Pair<List<T>, Int>): PagedLoader<T> {
    val store: LoaderStore = viewModel()
    @Suppress("UNCHECKED_CAST")
    return remember(key) { store.map.getOrPut("P:$key") { PagedLoader(store.viewModelScope, pageSize, fetch) } as PagedLoader<T> }
}

@Composable
fun <T> LoadContent(
    loader: Loader<T>,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    when (val s = loader.state) {
        is Load.Loading -> LoadingView(modifier)
        is Load.Err -> ErrorView(s.message, modifier) { loader.reload() }
        is Load.Ok -> content(s.value)
    }
}

@Composable
fun LoadingView(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = com.vknxworks.navictrl.ui.theme.CtrlColors.AccentText) }
}

@Composable
fun ErrorView(message: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    val c = LocalContext.current.container
    val nav = LocalNavigator.current
    // Signed in again meanwhile: the page asks by itself.
    val signedIn by c.sessions.signedIn.collectAsStateWithLifecycle()
    var seen by rememberSaveable { mutableIntStateOf(signedIn) }
    LaunchedEffect(signedIn) {
        if (seen != signedIn) {
            seen = signedIn
            onRetry?.invoke()
        }
    }
    val refused = message == stringResource(R.string.wrong_username_or_password) || message == stringResource(R.string.the_server_refused_the_sign_in)
    MessageView(
        Icons.Outlined.ErrorOutline, stringResource(R.string.couldn_t_load_this), message, modifier,
        actionLabel = onRetry?.let { stringResource(R.string.retry) },
        onAction = onRetry?.let { retry -> { c.sessions.tryAgain(); retry() } },
        secondLabel = if (refused) stringResource(R.string.signin_shut_again) else null,
        onSecond = { nav.navigate(AddAccountRoute(again = true)) },
    )
}

@Composable
fun MessageView(
    icon: ImageVector,
    title: String,
    body: String? = null,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondLabel: String? = null,
    onSecond: () -> Unit = {},
) {
    // Clear of the floating bottom bar, and scrolling when large text or a short window doesn't fit it all.
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxSize().padding(bottom = LocalBottomClearance.current)) {
        // Inside a parent that already scrolls (unbounded height), no scrolling of its own: nested scrolling crashes.
        val minHeight = maxHeight
        val scroll = if (constraints.hasBoundedHeight) {
            Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()).heightIn(min = minHeight)
        } else {
            Modifier
        }
    Box(Modifier.fillMaxWidth().then(scroll).padding(32.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CtrlIconTile(icon)
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            if (body != null) {
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (actionLabel != null && onAction != null) {
                CtrlButton(actionLabel, onClick = onAction, secondary = true, height = 48.dp)
            }
            if (secondLabel != null) CtrlButton(secondLabel, onClick = onSecond, secondary = true, height = 48.dp)
        }
    }
    }
}
