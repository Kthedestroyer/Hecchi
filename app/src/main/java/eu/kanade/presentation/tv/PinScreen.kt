package eu.kanade.presentation.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.security.PinLock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Number pad usable with only the arrow keys, or directly with the number keys of remotes that have them.
 *
 * @param creating whether a new PIN is being chosen, which has to be typed twice.
 * @param onSubmit returns whether the PIN was accepted.
 */
@Composable
fun PinScreen(
    creating: Boolean,
    onSubmit: (String) -> Boolean,
    onAccepted: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val initialFocus = remember { FocusRequester() }
    var entered by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf<String?>(null) }
    var failures by remember { mutableIntStateOf(0) }
    var showError by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    fun type(digit: Int) {
        if (busy || entered.length >= PinLock.MAX_LENGTH) return
        showError = false
        entered += digit
    }

    fun submit() {
        if (busy || entered.length < PinLock.MIN_LENGTH) return
        val pin = entered
        entered = ""
        if (creating) {
            val first = firstPin
            if (first == null) {
                firstPin = pin
                return
            }
            if (first != pin) {
                firstPin = null
                showError = true
                return
            }
        }
        busy = true
        scope.launch {
            val accepted = withIOContext { onSubmit(pin) }
            if (accepted) {
                onAccepted()
            } else {
                failures++
                showError = true
                // Slow down guessing
                if (failures >= FREE_ATTEMPTS) delay(RETRY_DELAY_MS)
                busy = false
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(FOCUS_DELAY_MS)
        runCatching { initialFocus.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onPreviewKeyEvent { event ->
                val code = event.key.nativeKeyCode
                val digit = when (code) {
                    in android.view.KeyEvent.KEYCODE_0..android.view.KeyEvent.KEYCODE_9 ->
                        code - android.view.KeyEvent.KEYCODE_0
                    in android.view.KeyEvent.KEYCODE_NUMPAD_0..android.view.KeyEvent.KEYCODE_NUMPAD_9 ->
                        code - android.view.KeyEvent.KEYCODE_NUMPAD_0
                    else -> return@onPreviewKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown) type(digit)
                true
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(
                when {
                    !creating -> AYMR.strings.tv_pin_enter
                    firstPin == null -> AYMR.strings.tv_pin_choose
                    else -> AYMR.strings.tv_pin_repeat
                },
            ),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "●".repeat(entered.length).ifEmpty { "—" },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = when {
                !showError -> ""
                creating -> stringResource(AYMR.strings.tv_pin_mismatch)
                else -> stringResource(AYMR.strings.tv_pin_wrong)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        for (row in listOf(1..3, 4..6, 7..9)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                for (digit in row) {
                    PinKey(
                        label = digit.toString(),
                        onClick = { type(digit) },
                        modifier = if (digit == 5) Modifier.focusRequester(initialFocus) else Modifier,
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            PinKey(label = "⌫", onClick = { entered = entered.dropLast(1) })
            PinKey(label = "0", onClick = { type(0) })
            PinKey(label = "OK", onClick = ::submit)
        }
    }
}

@Composable
private fun PinKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(width = 84.dp, height = 60.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private const val FREE_ATTEMPTS = 5
private const val RETRY_DELAY_MS = 10_000L
private const val FOCUS_DELAY_MS = 100L
