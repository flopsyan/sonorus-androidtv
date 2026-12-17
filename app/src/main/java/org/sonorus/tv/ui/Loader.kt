package org.sonorus.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.lang.ref.SoftReference
import kotlinx.coroutines.CancellationException
import org.sonorus.tv.data.errorMessage
import org.sonorus.tv.ui.components.ErrorNote
import org.sonorus.tv.ui.components.Loading

/** What a screen is doing while it fetches its data. */
class Load<T> internal constructor(
    val value: T?,
    val error: String?,
    val loading: Boolean,
    /** Fetches again and keeps showing the old value meanwhile, so focus does not jump. */
    val reload: () -> Unit,
)

/**
 * The last answer of each load, so going back shows a page at once, with the focus where it
 * was, and refreshes it behind. Soft, so the runtime drops them before it runs short.
 */
object LoadCache {
    private const val MAX = 16
    private val entries = object : LinkedHashMap<List<Any?>, SoftReference<Any>>(MAX, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<List<Any?>, SoftReference<Any>>) =
            size > MAX
    }

    @Synchronized
    fun get(key: List<Any?>): Any? = entries[key]?.get()

    @Synchronized
    fun put(key: List<Any?>, value: Any) {
        entries[key] = SoftReference(value)
    }

    @Synchronized
    fun clear() = entries.clear()
}

/**
 * Fetches once per [key] and hands the screen its data, an error or a spinner.
 * [keep] = false for answers that must never be shown stale, like a player's resume point.
 */
@Composable
fun <T> rememberLoad(vararg key: Any?, keep: Boolean = true, fetch: suspend () -> T): Load<T> {
    @Suppress("UNCHECKED_CAST")
    var value by remember(*key) { mutableStateOf(if (keep) LoadCache.get(key.toList()) as T? else null) }
    var error by remember(*key) { mutableStateOf<String?>(null) }
    var loading by remember(*key) { mutableStateOf(true) }
    var attempt by remember(*key) { mutableIntStateOf(0) }

    LaunchedEffect(*key, attempt) {
        loading = true
        error = null
        try {
            val fresh = fetch()
            value = fresh
            if (keep && fresh != null) LoadCache.put(key.toList(), fresh)
        } catch (cancel: CancellationException) {
            // The screen was left; the effect that replaces this one owns the state now.
            throw cancel
        } catch (failure: Throwable) {
            error = errorMessage(failure)
        }
        loading = false
    }
    return Load(value, error, loading) { attempt++ }
}

/** Reloads when the screen comes back to the front, e.g. from the player with a new position. */
@Composable
fun ReloadOnReturn(load: Load<*>) {
    var first by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        if (first) first = false else load.reload()
        onPauseOrDispose { }
    }
}

private enum class Phase { WAITING, READY, FAILED }

/** Spinner, error or content. [content] must draw exactly one root composable. */
@Composable
fun <T> LoadBox(
    load: Load<T>,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val phase = when {
        load.value != null -> Phase.READY
        load.loading -> Phase.WAITING
        else -> Phase.FAILED
    }
    AnimatedContent(
        targetState = phase,
        transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(120))) },
        modifier = modifier,
        label = "load",
    ) { shown ->
        when (shown) {
            Phase.READY -> load.value?.let { content(it) }
            Phase.WAITING -> Loading()
            Phase.FAILED -> ErrorNote(load.error.orEmpty(), onRetry = load.reload)
        }
    }
}
