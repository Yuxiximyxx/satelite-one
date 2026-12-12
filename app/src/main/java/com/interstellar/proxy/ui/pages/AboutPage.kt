package com.interstellar.proxy.ui.pages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.BuildConfig
import com.interstellar.proxy.R
import com.interstellar.proxy.data.Settings
import com.interstellar.proxy.data.net.AppUpdateChecker
import com.interstellar.proxy.ui.components.AppIconImage
import com.interstellar.proxy.ui.components.dock.DockScrollBottomSpacer
import com.interstellar.proxy.ui.components.glass.LiquidGlassStatusCard
import com.interstellar.proxy.ui.components.miuix.MxButton
import com.interstellar.proxy.ui.components.miuix.MxButtonStyle
import com.interstellar.proxy.ui.components.miuix.MxCard
import com.interstellar.proxy.ui.components.miuix.MxCardRadius
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 关于独立子页（规范 §8）：头部玻璃面板 → 版本卡 → 简介 → 项目 → 页脚。
 * 检查更新只直连自有仓库 Releases；作者信息仅用 GitHub 用户名。
 */
@Composable
fun AboutPage() {
    val colors = LocalInterstellarColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(com.interstellar.proxy.ui.components.miuix.topChromeClearance(64.dp)))
        AboutHeaderBlock()
        Spacer(Modifier.height(12.dp))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Text(
                stringResource(R.string.about_version_card),
                color = colors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.about_core_env, Settings.coreKind.displayName),
                color = colors.textTertiary,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                BuildConfig.VERSION_NAME,
                color = colors.textSecondary,
                fontSize = 14.sp,
            )
        }
        Spacer(Modifier.height(12.dp))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Text(
                stringResource(R.string.about_intro_title),
                color = colors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.about_intro_body),
                color = colors.textSecondary,
                fontSize = 14.sp,
            )
        }
        Spacer(Modifier.height(12.dp))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Text(
                stringResource(R.string.about_project_repo),
                color = colors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                AppUpdateChecker.REPO_URL,
                color = colors.primary,
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(AppUpdateChecker.REPO_URL),
                                ),
                            )
                        }
                    },
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            stringResource(R.string.about_footer_tagline),
            color = colors.textTertiary,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.about_copyright),
            color = colors.textTertiary,
            fontSize = 11.sp,
        )
        DockScrollBottomSpacer()
    }
}

@Composable
private fun AboutHeaderBlock() {
    val colors = LocalInterstellarColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        LiquidGlassStatusCard(
            modifier = Modifier.size(92.dp),
            // 圆角统一（0.5.29）：头部面板与首页状态卡同为
            // LiquidGlassStatusCard，原 24dp 是全应用唯一 outlier，
            // 归一到卡圆角令牌 16dp。
            shape = RoundedCornerShape(MxCardRadius),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AppIconImage(
                    size = 58.dp,
                    corner = 14.dp,
                    contentDescription = stringResource(R.string.app_name),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.app_name),
            color = colors.text,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.about_version_line, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
            color = colors.textTertiary,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(16.dp))
        CheckUpdatePrimaryButton()
    }
}

@Composable
private fun CheckUpdatePrimaryButton() {
    val colors = LocalInterstellarColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<AppUpdateChecker.Result?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val networkErrorText = stringResource(R.string.settings_check_update_network_error)

    fun openReleases() {
        runCatching {
            context.startActivity(
                android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse(AppUpdateChecker.RELEASES_PAGE),
                ),
            )
        }
    }

    fun startCheck() {
        if (checking) return
        checking = true
        error = null
        result = null
        scope.launch(Dispatchers.IO) {
            result = runCatching { AppUpdateChecker.check() }.getOrElse {
                error = it.message ?: networkErrorText
                null
            }
            checking = false
        }
    }

    val label = when {
        checking -> stringResource(R.string.settings_check_update_btn)
        result is AppUpdateChecker.Result.UpdateAvailable ->
            stringResource(R.string.settings_check_update_go)
        else -> stringResource(R.string.settings_check_update_title)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        MxButton(
            text = label,
            onClick = {
                when (result) {
                    is AppUpdateChecker.Result.UpdateAvailable -> openReleases()
                    else -> startCheck()
                }
            },
            style = MxButtonStyle.Primary,
            modifier = Modifier.width(200.dp),
            enabled = !checking,
            minWidth = 200.dp,
        )
        val feedback = when (val r = result) {
            is AppUpdateChecker.Result.UpdateAvailable ->
                stringResource(R.string.settings_check_update_available, r.latestTag)
            is AppUpdateChecker.Result.UpToDate ->
                stringResource(R.string.settings_check_update_uptodate, r.currentTag)
            null -> error?.let { stringResource(R.string.settings_check_update_failed, it) }
        }
        if (!feedback.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(feedback, color = colors.textTertiary, fontSize = 12.sp)
        }
        if (checking) {
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = colors.primary,
            )
        }
    }
}
