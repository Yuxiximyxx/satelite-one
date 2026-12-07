package com.interstellar.proxy.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.R
import com.interstellar.proxy.data.net.IpRisk
import com.interstellar.proxy.data.net.IpRiskGroup
import com.interstellar.proxy.data.net.IpRiskLevel
import com.interstellar.proxy.data.net.IpRiskRepository
import com.interstellar.proxy.ui.components.miuix.MxBottomSheet
import com.interstellar.proxy.ui.components.miuix.MxButton
import com.interstellar.proxy.ui.components.miuix.MxButtonStyle
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun IpRiskSheet(
    show: Boolean,
    ip: String?,
    probeRunning: Boolean,
    probeError: String?,
    onDismiss: () -> Unit,
    onRetryProbe: () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    val scheme = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    var risk by remember { mutableStateOf<IpRisk?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }

    LaunchedEffect(show, ip) {
        if (!show) return@LaunchedEffect
        val target = ip?.trim().orEmpty()
        if (target.isEmpty()) {
            risk = null
            error = null
            loading = false
            return@LaunchedEffect
        }
        val cached = IpRiskRepository.readCache(target)
        if (cached != null) {
            risk = cached
            error = null
            loading = false
            return@LaunchedEffect
        }
        loading = true
        error = null
        when (val outcome = IpRiskRepository.query(target, force = false)) {
            is IpRiskRepository.Outcome.Success -> {
                risk = outcome.risk
                error = null
            }
            is IpRiskRepository.Outcome.Failure -> {
                if (risk?.ip != target) risk = null
                error = outcome.message
            }
        }
        loading = false
    }

    fun refresh() {
        val target = ip?.trim().orEmpty()
        if (target.isEmpty()) {
            onRetryProbe()
            return
        }
        scope.launch {
            loading = true
            error = null
            when (val outcome = IpRiskRepository.query(target, force = true)) {
                is IpRiskRepository.Outcome.Success -> {
                    risk = outcome.risk
                    error = null
                }
                is IpRiskRepository.Outcome.Failure -> error = outcome.message
            }
            loading = false
        }
    }

    MxBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.ip_risk_title),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
        ) {
            val target = ip?.trim().orEmpty()
            if (target.isEmpty()) {
                Text(
                    if (probeRunning) {
                        stringResource(R.string.ip_risk_probing)
                    } else {
                        probeError?.takeIf { it.isNotBlank() } ?: stringResource(R.string.ip_risk_need_probe)
                    },
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                )
                if (!probeRunning) {
                    Spacer(Modifier.height(14.dp))
                    MxButton(
                        text = stringResource(R.string.ip_risk_retry),
                        onClick = onRetryProbe,
                        style = MxButtonStyle.Primary,
                    )
                } else {
                    Spacer(Modifier.height(14.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = scheme.primary,
                    )
                }
                return@Column
            }

            IpAddressCard(
                ip = target,
                copied = copied,
                onCopy = {
                    runCatching {
                        com.interstellar.proxy.InterstellarApplication.clipboard.setPrimaryClip(
                            android.content.ClipData.newPlainText("ip", target),
                        )
                    }
                    copied = true
                },
                onRefresh = { refresh() },
                refreshing = loading,
            )

            Spacer(Modifier.height(12.dp))

            when {
                loading && risk == null -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.surfaceContainer)
                            .padding(16.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = scheme.primary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.ip_risk_loading),
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                        )
                    }
                }
                error != null && risk == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.surfaceContainer)
                            .padding(16.dp),
                    ) {
                        Text(
                            stringResource(R.string.ip_risk_failed),
                            color = colors.warning,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(error ?: "", color = colors.textTertiary, fontSize = 12.sp)
                        Spacer(Modifier.height(12.dp))
                        MxButton(
                            text = stringResource(R.string.ip_risk_retry),
                            onClick = { refresh() },
                            style = MxButtonStyle.Secondary,
                        )
                    }
                }
                risk != null -> {
                    val data = risk!!
                    FraudScoreCard(data)
                    Spacer(Modifier.height(12.dp))
                    CheckGroupCard(
                        title = stringResource(R.string.ip_risk_hosting),
                        items = listOf(
                            stringResource(R.string.ip_risk_datacenter) to data.check(IpRiskGroup.Datacenter, "Datacenter"),
                            stringResource(R.string.ip_risk_residential) to data.check(IpRiskGroup.Datacenter, "Residential Proxy"),
                        ),
                    )
                    Spacer(Modifier.height(12.dp))
                    CheckGroupCard(
                        title = stringResource(R.string.ip_risk_blacklists),
                        items = listOf(
                            "Firehol" to data.check(IpRiskGroup.Blacklist, "Firehol"),
                            "IP2ProxyLite" to data.check(IpRiskGroup.Blacklist, "IP2ProxyLite"),
                            "IPsum" to data.check(IpRiskGroup.Blacklist, "IPsum"),
                            "Spamhaus" to data.check(IpRiskGroup.Blacklist, "Spamhaus"),
                            "X4Bnet Spambot" to data.check(IpRiskGroup.Blacklist, "X4Bnet Spambot"),
                        ),
                    )
                    Spacer(Modifier.height(12.dp))
                    CheckGroupCard(
                        title = stringResource(R.string.ip_risk_proxy_types),
                        items = listOf(
                            stringResource(R.string.ip_risk_vpn) to data.check(IpRiskGroup.Proxy, "Anonymizing VPN"),
                            stringResource(R.string.ip_risk_tor) to data.check(IpRiskGroup.Proxy, "Tor Exit Node"),
                            stringResource(R.string.ip_risk_server) to data.check(IpRiskGroup.Proxy, "Server"),
                            stringResource(R.string.ip_risk_public_proxy) to data.check(IpRiskGroup.Proxy, "Public Proxy"),
                            stringResource(R.string.ip_risk_web_proxy) to data.check(IpRiskGroup.Proxy, "Web Proxy"),
                            stringResource(R.string.ip_risk_search_bot) to data.check(IpRiskGroup.Proxy, "Search Engine Robot"),
                        ),
                    )
                    Spacer(Modifier.height(12.dp))
                    LocationCard(data)
                    if (error != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(error ?: "", color = colors.warning, fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.ip_risk_source),
                color = colors.textTertiary,
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

@Composable
private fun IpAddressCard(
    ip: String,
    copied: Boolean,
    onCopy: () -> Unit,
    onRefresh: () -> Unit,
    refreshing: Boolean,
) {
    val colors = LocalInterstellarColors.current
    val scheme = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainer)
            .padding(14.dp),
    ) {
        Text(
            stringResource(R.string.ip_risk_address),
            color = colors.textTertiary,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                ip,
                color = colors.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onCopy,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(R.string.ip_risk_copy),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = { if (!refreshing) onRefresh() },
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.ip_risk_refresh),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (copied) {
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.ip_risk_copied), color = colors.success, fontSize = 11.sp)
        }
    }
}

@Composable
private fun FraudScoreCard(risk: IpRisk) {
    val colors = LocalInterstellarColors.current
    val scheme = MiuixTheme.colorScheme
    val (badge, badgeColor) = when (risk.level) {
        IpRiskLevel.Low -> stringResource(R.string.ip_risk_low) to colors.success
        IpRiskLevel.Medium -> stringResource(R.string.ip_risk_medium) to colors.warning
        IpRiskLevel.High -> stringResource(R.string.ip_risk_high) to colors.danger
        IpRiskLevel.VeryHigh -> stringResource(R.string.ip_risk_very_high) to Color(0xFFE53935)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainer)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.ip_risk_score),
                color = colors.textTertiary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(badgeColor.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(badge, color = badgeColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                risk.score.toString(),
                color = colors.text,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                " / 100",
                color = colors.textTertiary,
                fontSize = 16.sp,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        ScoreBar(score = risk.score)
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.ip_risk_low_end), color = colors.textTertiary, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.ip_risk_high_end), color = colors.textTertiary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ScoreBar(score: Int) {
    val fraction = (score.coerceIn(0, 100) / 100f)
    val stops = listOf(
        0f to Color(0xFF2E7D32),
        0.35f to Color(0xFFF9A825),
        0.65f to Color(0xFFEF6C00),
        1f to Color(0xFFC62828),
    )
    val gradient = Brush.horizontalGradient(colorStops = stops.toTypedArray())
    // 滑块描边随分数取渐变同点色（旧版写死绿色、高风险端仍绿环，与条身语义打架）
    val thumbRing = if (fraction <= stops.first().first) {
        stops.first().second
    } else {
        stops.zipWithNext().firstOrNull { (a, b) -> fraction <= b.first }?.let { (a, b) ->
            androidx.compose.ui.graphics.lerp(
                a.second,
                b.second,
                (fraction - a.first) / (b.first - a.first),
            )
        } ?: stops.last().second
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .align(Alignment.Center)
                .clip(RoundedCornerShape(50))
                .background(gradient),
        )
        val thumb = 10.dp
        val start = (maxWidth - thumb) * fraction
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = start)
                .size(thumb)
                .clip(CircleShape)
                .background(Color.White)
                .border(2.dp, thumbRing, CircleShape),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckGroupCard(title: String, items: List<Pair<String, Boolean?>>) {
    val colors = LocalInterstellarColors.current
    val scheme = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainer)
            .padding(14.dp),
    ) {
        Text(title, color = colors.textTertiary, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items.forEach { (label, hit) ->
                CheckChip(label = label, hit = hit)
            }
        }
    }
}

@Composable
private fun CheckChip(label: String, hit: Boolean?) {
    val colors = LocalInterstellarColors.current
    val highlight = colors.warning
    val on = hit == true
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .then(
                    if (on) Modifier.background(highlight)
                    else Modifier.border(1.5.dp, colors.textTertiary.copy(alpha = 0.55f), CircleShape),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (on) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.9f)),
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            color = if (on) highlight else colors.textSecondary,
            fontSize = 13.sp,
            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun LocationCard(risk: IpRisk) {
    val scheme = MiuixTheme.colorScheme
    val regionCity = listOf(risk.region, risk.city).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "—" }
    val country = listOf(countryFlag(risk.countryCode), risk.country.ifBlank { risk.countryCode })
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { "—" }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainer)
            .padding(14.dp),
    ) {
        LocationRow(stringResource(R.string.ip_risk_country), country)
        Spacer(Modifier.height(10.dp))
        LocationRow(stringResource(R.string.ip_risk_region_city), regionCity)
        Spacer(Modifier.height(10.dp))
        LocationRow(stringResource(R.string.ip_risk_asn), risk.asn.ifBlank { "—" })
        Spacer(Modifier.height(10.dp))
        LocationRow(stringResource(R.string.ip_risk_isp), risk.isp.ifBlank { "—" })
    }
}

@Composable
private fun LocationRow(label: String, value: String) {
    val colors = LocalInterstellarColors.current
    Column {
        Text(label, color = colors.textTertiary, fontSize = 12.sp)
        Spacer(Modifier.height(2.dp))
        Text(value, color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun countryFlag(code: String): String {
    val normalized = code.trim().uppercase()
    if (normalized.length != 2) return ""
    val a = normalized[0]
    val b = normalized[1]
    if (a !in 'A'..'Z' || b !in 'A'..'Z') return ""
    return String(intArrayOf(0x1F1E6 + (a - 'A'), 0x1F1E6 + (b - 'A')), 0, 2)
}
