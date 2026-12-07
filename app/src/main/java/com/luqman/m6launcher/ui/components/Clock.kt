package com.luqman.m6launcher.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.luqman.m6launcher.ui.theme.LauncherColors
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * The current time, updated once a minute exactly on the minute.
 * Stops ticking when the launcher is in the background (lifecycle-aware), so it costs nothing then.
 */
@Composable
fun rememberCurrentMinute(): State<LocalDateTime> {
    val lifecycleOwner = LocalLifecycleOwner.current
    return produceState(initialValue = LocalDateTime.now(), lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = LocalDateTime.now()
                val msToNextMinute = 60_000L - (System.currentTimeMillis() % 60_000L)
                delay(msToNextMinute + 50L)
            }
        }
    }
}

enum class ClockSize { LARGE, MEDIUM, SMALL }

/** Big thin clock and date. Follows the system 12/24-hour setting. */
@Composable
fun ClockAndDate(size: ClockSize, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val now by rememberCurrentMinute()
    val is24h = DateFormat.is24HourFormat(context)
    val locale = LocalLocale.current.platformLocale
    val time = now.format(DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm", locale))
    val amPm = now.format(DateTimeFormatter.ofPattern("a", locale))
    val date = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale))
    val base = MaterialTheme.typography.displayLarge
    val clockStyle = when (size) {
        ClockSize.LARGE -> base
        ClockSize.MEDIUM -> base.copy(fontSize = 64.sp)
        ClockSize.SMALL -> base.copy(fontSize = 46.sp, fontWeight = FontWeight.ExtraLight)
    }
    val amPmPadding = when (size) {
        ClockSize.LARGE -> 18.dp
        ClockSize.MEDIUM -> 10.dp
        ClockSize.SMALL -> 6.dp
    }

    Column(modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(time, style = clockStyle, maxLines = 1)
            if (!is24h) {
                Spacer(Modifier.width(8.dp))
                Text(
                    amPm,
                    style = if (size == ClockSize.SMALL) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                    color = LauncherColors.TextSecondary,
                    modifier = Modifier.padding(bottom = amPmPadding),
                )
            }
        }
        Text(
            date,
            style = if (size == ClockSize.SMALL) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
            color = LauncherColors.TextSecondary,
            maxLines = 1,
        )
    }
}
