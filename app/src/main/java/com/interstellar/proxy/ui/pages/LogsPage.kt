package com.interstellar.proxy.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.R
import com.interstellar.proxy.ui.LogLine
import com.interstellar.proxy.ui.LogsViewModel
import com.interstellar.proxy.ui.components.miuix.MxCard
import com.interstellar.proxy.ui.components.miuix.MxTopBar
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import com.interstellar.proxy.ui.components.dock.LocalDockBottomInset
import androidx.compose.foundation.layout.PaddingValues

@Composable
fun LogsPage(viewModel: LogsViewModel) {
    val colors = LocalInterstellarColors.current
    val logs by viewModel.logs.collectAsState()
    val connected by viewModel.connected.collectAsState()
    val listState = rememberLazyListState()

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) listState.animateScrollToItem(logs.size - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        MxTopBar(
            kicker = "LOGS",
            title = stringResource(R.string.logs_title),
            titleNote = if (!connected) stringResource(R.string.logs_not_running) else null,
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        text = stringResource(R.string.logs_copy),
                        onClick = {
                            val text = logs.joinToString("\n") { "[${levelName(it.level)}] ${it.message}" }
                            if (text.isNotBlank()) {
                                com.interstellar.proxy.InterstellarApplication.clipboard.setPrimaryClip(
                                    android.content.ClipData.newPlainText("logs", text.take(380_000)),
                                )
                            }
                        },
                    )
                    TextButton(
                        text = stringResource(R.string.logs_clear),
                        onClick = { viewModel.clearLogs() },
                    )
                }
            },
        )
        Spacer(Modifier.height(8.dp))

        val dockBottom = LocalDockBottomInset.current
        if (logs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(bottom = dockBottom)) {
                EmptyHint(
                    text = if (connected) stringResource(R.string.logs_waiting) else stringResource(R.string.logs_start_hint),
                )
            }
            return@Column
        }

        MxCard(
            modifier = Modifier.fillMaxSize(),
            contentPadding = 10.dp,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = dockBottom),
            ) {
                items(logs.size) { index ->
                    val entry = logs[index]
                    Text(
                        text = formatLog(entry),
                        color = logColor(entry.level, colors),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 1.dp),
                    )
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

private fun formatLog(entry: LogLine): String {
    return "[${levelName(entry.level)}] ${entry.message}"
}

private fun levelName(level: Int): String = when (level) {
    0 -> "PANIC"
    1 -> "FATAL"
    2 -> "ERROR"
    3 -> "WARN"
    4 -> "INFO"
    5 -> "DEBUG"
    6 -> "TRACE"
    else -> "LOG"
}

private fun logColor(
    level: Int,
    colors: com.interstellar.proxy.ui.theme.InterstellarColors,
): androidx.compose.ui.graphics.Color {
    return when (level) {
        0, 1, 2 -> colors.danger
        3 -> colors.warning
        4 -> colors.textSecondary
        else -> colors.textTertiary
    }
}
