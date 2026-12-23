package com.vknxworks.navictrl.data.library

import android.content.Context
import android.widget.Toast
import com.vknxworks.navictrl.ui.components.friendlyMessage
import com.vknxworks.navictrl.data.api.setRating
import com.vknxworks.navictrl.data.auth.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Star ratings changed in this session. Lists loaded earlier still carry the server's old value, so every
 * row and sheet reads through here (as the hearts do through [StarStore]).
 */
class RatingStore(private val context: Context, private val sessions: SessionManager, private val scope: CoroutineScope) {
    private val _overrides = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val order = Mutex()
    val overrides: StateFlow<Map<String, Int>> = _overrides.asStateFlow()

    /** Rates on the server (0 takes the rating away); shown at once, put back if the server says no. */
    fun set(id: String, rating: Int) {
        val client = sessions.active.value?.client ?: return
        val before = _overrides.value[id]
        _overrides.update { it + (id to rating.coerceIn(0, 5)) }
        scope.launch {
            // One after the other: two quick taps reach the server in the order they were made.
            runCatching { order.withLock { client.setRating(id, rating) } }.onFailure { e ->
                // Only put back what this tap set: a later tap keeps its own value.
                _overrides.update { if (it[id] != rating) it else if (before == null) it - id else it + (id to before) }
                withContext(Dispatchers.Main) { Toast.makeText(context, e.friendlyMessage(), Toast.LENGTH_SHORT).show() }
            }
        }
    }

    /** Another account: its ratings come fresh from its server. */
    fun clear() {
        _overrides.value = emptyMap()
    }

    companion object {
        /** The rating a song has now (0 = none), given what the server said when it was loaded. */
        fun of(overrides: Map<String, Int>, id: String, fromServer: Int?): Int = (overrides[id] ?: fromServer ?: 0).coerceIn(0, 5)

        /** What a tap on star [star] means when the song has [now] stars: that many, or no rating when it is the one already given. */
        fun afterTap(now: Int, star: Int): Int = if (now == star) 0 else star.coerceIn(1, 5)
    }
}
