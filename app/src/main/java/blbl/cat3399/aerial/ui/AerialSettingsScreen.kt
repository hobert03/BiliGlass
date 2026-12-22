package blbl.cat3399.aerial.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import blbl.cat3399.BuildConfig
import blbl.cat3399.aerial.audio.AerialDolbyRenderersFactory
import blbl.cat3399.aerial.audio.DolbyDecoderMode
import blbl.cat3399.aerial.audio.DolbyVisionPolicy
import blbl.cat3399.aerial.glass.BiliImageCache
import blbl.cat3399.aerial.glass.GlassThemeMode
import blbl.cat3399.aerial.glass.GlassType
import blbl.cat3399.aerial.glass.GlassVisualStyle
import blbl.cat3399.core.device.DeviceProfileEngine
import blbl.cat3399.player.hdr.DisplayHdrCapabilityTier
import blbl.cat3399.player.hdr.HdrCompatEngine
import blbl.cat3399.player.hdr.HdrDeviceProfile
import blbl.cat3399.ui.theme.AccentColorStyle
import blbl.cat3399.ui.theme.BiliGlassBackdropBox
import blbl.cat3399.ui.theme.BiliGlassThemeStyle
import blbl.cat3399.ui.theme.LocalBiliGlassVisualConfig
import blbl.cat3399.ui.theme.RenderEffectTier

private enum class SettingsCategory(val label: String, val summary: String) {
    APPEARANCE("外觀與主題", "選擇視覺風格與動態背景偏好"),
    PLAYBACK("播放與解碼", "調整音訊、HDR、畫質編碼與連播行為"),
    SYSTEM("系統與診斷", "檢視晶片狀態、檢查更新與版本資訊"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MasterDetailSettingsPage(
    ambientEnabled: Boolean,
    onAmbientChanged: (Boolean) -> Unit,
    onVisualStyleChanged: (GlassVisualStyle) -> Unit,
    onThemeModeChanged: (GlassThemeMode) -> Unit,
    glassThemeStyle: BiliGlassThemeStyle,
    onGlassThemeStyleChanged: (BiliGlassThemeStyle) -> Unit,
    accentColorStyle: AccentColorStyle = AccentColorStyle.DEFAULT,
    onAccentColorStyleChanged: (AccentColorStyle) -> Unit = {},
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    checkingUpdate: Boolean,
    updateStatusText: String?,
    onCheckUpdate: () -> Unit,
) {
    val context = LocalContext.current
    val visualConfig = LocalBiliGlassVisualConfig.current
    val m3 = visualConfig.m3Tonal
    val isGapps = glassThemeStyle.isGapps

    var selectedCat by remember { mutableStateOf(SettingsCategory.APPEARANCE) }
    val leftFocusRequesters = remember { SettingsCategory.entries.associateWith { FocusRequester() } }
    val rightFirstFocus = remember { FocusRequester() }

    val deviceSnap = remember { DeviceProfileEngine.getSnapshot(context) }
    val caps = remember { AerialDolbyRenderersFactory.probeCapabilities(context) }
    var hdrProfile by remember { mutableStateOf(HdrCompatEngine.peekCachedProfile() ?: HdrDeviceProfile.SafeSdrFallback) }
    LaunchedEffect(Unit) {
        hdrProfile = HdrCompatEngine.probeOnce(context)
    }

    var dolbyMode by remember { mutableStateOf(AerialPrefs.getDolbyDecoderMode(context)) }
    var dvPolicy by remember { mutableStateOf(AerialPrefs.getDolbyVisionPolicy(context)) }
    var prefQn by remember { mutableIntStateOf(AerialPrefs.preferredQn()) }
    var prefCodec by remember { mutableStateOf(AerialPrefs.getPreferredCodecMode(context)) }
    var autoNext by remember { mutableStateOf(AerialPrefs.isAutoPlayNextEnabled(context)) }
    var singleLoop by remember { mutableStateOf(AerialPrefs.isSingleLoopEnabled(context)) }
    var cacheMbText by remember { mutableStateOf(String.format(java.util.Locale.US, "%.1f MB", BiliImageCache.cacheUsageMb())) }

    val activeLeftFocus = leftFocusRequesters[selectedCat] ?: leftFocusRequesters.values.first()
    val rightScroll = rememberScrollState()

    val outerContainer: @Composable (Modifier, @Composable () -> Unit) -> Unit = { mod, content ->
        if (isGapps) {
            Box(
                modifier = mod
                    .clip(RoundedCornerShape(24.dp))
                    .background(m3.surfaceContainer),
            ) { content() }
        } else {
            // Lightweight translucent surface (never calls BiliGlassBackdropBox inside the main
            // BiliGlassBackdropHost backdrop slot, eliminating any RenderNode cycle).
            val glassTint = if (m3.isDark) {
                Color(0xFF141820).copy(alpha = 0.56f)
            } else {
                Color.White.copy(alpha = 0.62f)
            }
            val glassRim = if (m3.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.85f)
            Box(
                modifier = mod
                    .clip(RoundedCornerShape(24.dp))
                    .background(glassTint)
                    .border(1.dp, glassRim, RoundedCornerShape(24.dp)),
            ) { content() }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 104.dp, end = 32.dp, top = 24.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Left Rail Navigation Island (260.dp wide)
        outerContainer(
            Modifier
                .width(260.dp)
                .fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BasicText(
                    text = "設定",
                    style = GlassType.LargeTitle.copy(
                        color = m3.onSurface,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                BasicText(
                    text = "BiliGlass",
                    style = GlassType.Caption.copy(
                        color = m3.onSurfaceVariant,
                        fontSize = 13.sp,
                    ),
                )
                Spacer(Modifier.height(10.dp))
                SettingsCategory.entries.forEach { cat ->
                    val isSelected = selectedCat == cat
                    val interaction = remember { MutableInteractionSource() }
                    val focused by interaction.collectIsFocusedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (focused) 1.02f else 1f,
                        animationSpec = tween(140),
                        label = "catScale",
                    )
                    LaunchedEffect(focused) {
                        if (focused && selectedCat != cat) {
                            selectedCat = cat
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isSelected) m3.pillActiveContainer else Color.Transparent)
                            .then(
                                if (focused) Modifier.border(2.dp, m3.pillFocusedBorder, RoundedCornerShape(999.dp))
                                else Modifier,
                            )
                            .focusRequester(leftFocusRequesters[cat]!!)
                            .focusProperties {
                                right = rightFirstFocus
                            }
                            .focusable(interactionSource = interaction)
                            .onPreviewKeyEvent { ev ->
                                if (ev.type == KeyEventType.KeyDown &&
                                    (ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter)
                                ) {
                                    selectedCat = cat
                                    runCatching { rightFirstFocus.requestFocus() }
                                    true
                                } else {
                                    false
                                }
                            }
                            .clickable(interactionSource = interaction, indication = null) {
                                selectedCat = cat
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        BasicText(
                            text = cat.label,
                            style = GlassType.Body.copy(
                                color = if (isSelected) m3.pillActiveContent else m3.onSurface,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Right Detail Panel (weight(1f), maxWidth 860.dp)
        outerContainer(
            Modifier
                .weight(1f)
                .widthIn(max = 860.dp)
                .fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rightScroll)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BasicText(
                    text = selectedCat.label,
                    style = GlassType.Title.copy(
                        color = m3.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                BasicText(
                    text = selectedCat.summary,
                    style = GlassType.Caption.copy(color = m3.onSurfaceVariant),
                )
                Spacer(Modifier.height(4.dp))

                when (selectedCat) {
                    SettingsCategory.APPEARANCE -> {
                        SettingsInnerCard(title = "外觀主題", subtitle = glassThemeStyle.descHk, isGapps = isGapps) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BiliGlassThemeStyle.entries.forEachIndexed { idx, st ->
                                    SettingsRadioPill(
                                        text = st.labelHk,
                                        selected = glassThemeStyle == st,
                                        modifier = Modifier
                                            .then(if (idx == 0) Modifier.focusRequester(rightFirstFocus) else Modifier)
                                            .then(if (idx == 0) Modifier.focusProperties { left = activeLeftFocus } else Modifier),
                                        onClick = {
                                            AerialPrefs.setBiliGlassThemeStyle(context, st)
                                            onGlassThemeStyleChanged(st)
                                            onThemeModeChanged(AerialPrefs.getThemeMode(context))
                                            onVisualStyleChanged(AerialPrefs.getVisualStyle(context))
                                            onAmbientChanged(AerialPrefs.isAmbientBackdropEnabled(context))
                                        },
                                    )
                                }
                            }
                        }

                        SettingsInnerCard(
                            title = "色彩風格",
                            subtitle = "套用至選中膠囊、開關軌道與焦點外框（即時生效）",
                            isGapps = isGapps,
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AccentColorStyle.entries.forEachIndexed { idx, acc ->
                                    val dotColor = if (m3.isDark) acc.swatchDark else acc.swatchLight
                                    SettingsRadioPill(
                                        text = acc.labelHk,
                                        selected = accentColorStyle == acc,
                                        leadingDotColor = dotColor,
                                        modifier = if (idx == 0) Modifier.focusProperties { left = activeLeftFocus } else Modifier,
                                        onClick = {
                                            AerialPrefs.setAccentColorStyle(context, acc)
                                            onAccentColorStyleChanged(acc)
                                        },
                                    )
                                }
                            }
                        }

                        val ambientSubtitle = if (isGapps) {
                            "類 GApps 主題採用純實底分層，已停用動態背景"
                        } else {
                            "依據當前焦點海報動態暈染背景色彩（僅 Liquid Glass 模式支援）"
                        }
                        SettingsSwitchCard(
                            title = "動態背景",
                            subtitle = ambientSubtitle,
                            checked = ambientEnabled && !isGapps,
                            enabled = !isGapps,
                            isGapps = isGapps,
                            leftFocus = activeLeftFocus,
                            onToggle = {
                                if (!isGapps) {
                                    val next = !ambientEnabled
                                    AerialPrefs.setAmbientBackdropEnabled(context, next)
                                    onAmbientChanged(next)
                                }
                            },
                        )
                    }

                    SettingsCategory.PLAYBACK -> {
                        SettingsSubHeader("音訊與 HDR 解碼")
                        SettingsInnerCard(title = "杜比全景聲解碼引擎", subtitle = dolbyMode.descHk, isGapps = isGapps) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DolbyDecoderMode.entries.forEachIndexed { idx, mode ->
                                    SettingsRadioPill(
                                        text = mode.labelHk,
                                        selected = dolbyMode == mode,
                                        modifier = Modifier
                                            .then(if (idx == 0) Modifier.focusRequester(rightFirstFocus) else Modifier)
                                            .then(if (idx == 0) Modifier.focusProperties { left = activeLeftFocus } else Modifier),
                                        onClick = {
                                            dolbyMode = mode
                                            AerialPrefs.setDolbyDecoderMode(context, mode)
                                        },
                                    )
                                }
                            }
                        }

                        SettingsInnerCard(
                            title = "杜比視界策略",
                            subtitle = "AUTO 自動偵測硬解能力；不支援時自動降級為 HEVC Main10 / SDR",
                            isGapps = isGapps,
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DolbyVisionPolicy.entries.forEachIndexed { idx, pol ->
                                    SettingsRadioPill(
                                        text = pol.labelHk,
                                        selected = dvPolicy == pol,
                                        modifier = if (idx == 0) Modifier.focusProperties { left = activeLeftFocus } else Modifier,
                                        onClick = {
                                            dvPolicy = pol
                                            AerialPrefs.setDolbyVisionPolicy(context, pol)
                                        },
                                    )
                                }
                            }
                        }

                        SettingsInnerCard(title = "默認畫質與編碼偏好", subtitle = "配合晶片硬解上限自動選取最流暢串流", isGapps = isGapps) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf(126 to "杜比視界", 125 to "HDR", 120 to "4K", 116 to "1080P60", 80 to "1080P", 64 to "720P").forEachIndexed { idx, (qn, lbl) ->
                                        SettingsRadioPill(
                                            text = lbl,
                                            selected = prefQn == qn,
                                            modifier = if (idx == 0) Modifier.focusProperties { left = activeLeftFocus } else Modifier,
                                            onClick = {
                                                prefQn = qn
                                                AerialPrefs.setPreferredQn(qn)
                                            },
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf("AUTO" to "自動智能", "HEVC" to "HEVC", "AV1" to "AV1", "AVC" to "AVC 相容").forEachIndexed { idx, (code, lbl) ->
                                        SettingsRadioPill(
                                            text = lbl,
                                            selected = prefCodec == code,
                                            modifier = if (idx == 0) Modifier.focusProperties { left = activeLeftFocus } else Modifier,
                                            onClick = {
                                                prefCodec = code
                                                AerialPrefs.setPreferredCodecMode(context, code)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        SettingsSubHeader("播放行為")
                        SettingsSwitchCard(
                            title = "單片循環播放",
                            subtitle = if (singleLoop) "已開啟 REPEAT_MODE_ONE（已自動關閉連播下一部）" else "播完自動重複播放當前影片",
                            checked = singleLoop,
                            enabled = true,
                            isGapps = isGapps,
                            leftFocus = activeLeftFocus,
                            onToggle = {
                                val next = !singleLoop
                                singleLoop = next
                                AerialPrefs.setSingleLoopEnabled(context, next)
                                if (next && autoNext) {
                                    autoNext = false
                                    AerialPrefs.setAutoPlayNextEnabled(context, false)
                                }
                            },
                        )
                        SettingsSwitchCard(
                            title = "自動連播下一個影片",
                            subtitle = if (singleLoop) "單片循環開啟期間暫時停用自動連播" else "播完後自動切換下一 P、合集下一集或相關推薦",
                            checked = autoNext && !singleLoop,
                            enabled = !singleLoop,
                            isGapps = isGapps,
                            leftFocus = activeLeftFocus,
                            onToggle = {
                                if (!singleLoop) {
                                    val next = !autoNext
                                    autoNext = next
                                    AerialPrefs.setAutoPlayNextEnabled(context, next)
                                }
                            },
                        )
                    }

                    SettingsCategory.SYSTEM -> {
                        val hdrLabel = when (hdrProfile.capabilityTier) {
                            DisplayHdrCapabilityTier.DUAL_DOLBY_VISION -> "雙杜比就緒 (DV)"
                            DisplayHdrCapabilityTier.HDR10_ONLY -> "HDR10 / HLG"
                            DisplayHdrCapabilityTier.SDR_ONLY -> "SDR 直出"
                        }
                        val pipeLabel = "${visualConfig.effectiveTier.name} · API ${android.os.Build.VERSION.SDK_INT}"
                        val backdropLabel = if (visualConfig.effectiveTier == RenderEffectTier.REALTIME_GLASS && android.os.Build.VERSION.SDK_INT >= 33) "ON" else "OFF"

                        // Read-only Diagnostic Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(m3.surfaceHigh)
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DiagRow("裝置檔位", "${deviceSnap.tier.labelHk} (${deviceSnap.totalRamMb} MB)", m3.onSurfaceVariant, m3.onSurface)
                                DiagRow("晶片型號", "${deviceSnap.manufacturer} ${deviceSnap.model} · ${deviceSnap.socModel}", m3.onSurfaceVariant, m3.onSurface)
                                DiagRow("HDR 顯示", hdrLabel, m3.onSurfaceVariant, m3.onSurface)
                                DiagRow("視覺管線", "$pipeLabel · Backdrop=$backdropLabel", m3.onSurfaceVariant, m3.onSurface)
                                DiagRow("杜比音訊", if (caps.canDecodeDolbyAtmos) "已就緒（FFmpeg / 系統）" else "標準 PCM", m3.onSurfaceVariant, m3.onSurface)
                            }
                        }

                        SettingsInnerCard(
                            title = "檢查更新",
                            subtitle = updateStatusText ?: "前往 GitHub Releases 檢視最新版本",
                            isGapps = isGapps,
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SettingsRadioPill(
                                    text = if (checkingUpdate) "檢查中..." else "檢查更新",
                                    selected = false,
                                    modifier = Modifier
                                        .focusRequester(rightFirstFocus)
                                        .focusProperties { left = activeLeftFocus },
                                    onClick = { if (!checkingUpdate) onCheckUpdate() },
                                )
                                SettingsRadioPill(
                                    text = "清除圖片快取 ($cacheMbText)",
                                    selected = false,
                                    onClick = {
                                        BiliImageCache.clearCache()
                                        cacheMbText = "0.0 MB"
                                    },
                                )
                            }
                        }

                        SettingsInnerCard(
                            title = "帳號管理",
                            subtitle = "掃碼登入以解鎖高碼率、歷史記錄與收藏夾",
                            isGapps = isGapps,
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SettingsRadioPill(
                                    text = "掃碼登入 / 切換帳號",
                                    selected = false,
                                    modifier = Modifier.focusProperties { left = activeLeftFocus },
                                    onClick = onOpenLogin,
                                )
                                SettingsRadioPill(
                                    text = "清除登入 Cookie",
                                    selected = false,
                                    onClick = onLogout,
                                )
                            }
                        }

                        SettingsInnerCard(
                            title = "關於版本",
                            subtitle = "BiliGlass v${BuildConfig.VERSION_NAME} · GPL-3.0 · github.com/hobert03/BiliGlass",
                            isGapps = isGapps,
                        ) {}
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSubHeader(title: String) {
    val m3 = LocalBiliGlassVisualConfig.current.m3Tonal
    BasicText(
        text = title,
        style = GlassType.Caption.copy(color = m3.onSurfaceVariant, fontWeight = FontWeight.SemiBold),
        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
    )
}

@Composable
private fun DiagRow(label: String, value: String, labelColor: Color, valueColor: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BasicText(label, style = GlassType.Caption.copy(color = labelColor), modifier = Modifier.width(84.dp))
        BasicText(
            text = value,
            style = GlassType.Caption.copy(color = valueColor),
            softWrap = true,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SettingsInnerCard(
    title: String,
    subtitle: String,
    isGapps: Boolean,
    content: @Composable () -> Unit,
) {
    val m3 = LocalBiliGlassVisualConfig.current.m3Tonal
    val cardBg = if (isGapps) m3.surfaceHigh.copy(alpha = 0.65f) else Color.White.copy(alpha = if (m3.isDark) 0.06f else 0.35f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BasicText(title, style = GlassType.Body.copy(color = m3.onSurface, fontWeight = FontWeight.SemiBold))
        BasicText(subtitle, style = GlassType.Caption.copy(color = m3.onSurfaceVariant))
        content()
    }
}

@Composable
private fun SettingsRadioPill(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    leadingDotColor: Color? = null,
    onClick: () -> Unit,
) {
    val m3 = LocalBiliGlassVisualConfig.current.m3Tonal
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.02f else 1f,
        animationSpec = tween(140),
        label = "pillScale",
    )
    val bg = if (selected) m3.pillActiveContainer else m3.pillContainer
    val fg = if (selected) m3.pillActiveContent else m3.onSurface

    Box(
        modifier = modifier
            .padding(4.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .then(
                if (focused) Modifier.border(2.dp, m3.pillFocusedBorder, RoundedCornerShape(999.dp))
                else Modifier,
            )
            .focusable(interactionSource = interaction)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown &&
                    (ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (leadingDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(leadingDotColor),
                )
            }
            BasicText(
                text = text,
                style = GlassType.Caption.copy(
                    color = fg,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun SettingsSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    isGapps: Boolean,
    leftFocus: FocusRequester,
    onToggle: () -> Unit,
) {
    val m3 = LocalBiliGlassVisualConfig.current.m3Tonal
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.02f else 1f,
        animationSpec = tween(140),
        label = "swScale",
    )
    val cardBg = if (isGapps) m3.surfaceHigh.copy(alpha = 0.65f) else Color.White.copy(alpha = if (m3.isDark) 0.06f else 0.35f)
    val trackBg = if (checked) m3.pillFocusedBorder else m3.surfaceHigh
    val thumbColor = if (checked) m3.surfaceLowest else m3.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(3.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .then(
                if (focused) Modifier.border(2.dp, m3.pillFocusedBorder, RoundedCornerShape(16.dp))
                else Modifier,
            )
            .focusProperties { left = leftFocus }
            .focusable(interactionSource = interaction)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown &&
                    (ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter)
                ) {
                    if (enabled) onToggle()
                    true
                } else {
                    false
                }
            }
            .clickable(interactionSource = interaction, indication = null) {
                if (enabled) onToggle()
            }
            .alpha(if (enabled) 1f else 0.55f)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText(title, style = GlassType.Body.copy(color = m3.onSurface, fontWeight = FontWeight.SemiBold))
            BasicText(
                text = subtitle,
                style = GlassType.Caption.copy(color = m3.onSurfaceVariant),
                softWrap = true,
                maxLines = 3,
            )
        }
        // Switch track 52x30dp, thumb 22dp
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 30.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackBg)
                .then(
                    if (!checked) Modifier.border(1.dp, m3.outlineSubtle, RoundedCornerShape(999.dp))
                    else Modifier,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = if (checked) 26.dp else 4.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(thumbColor),
            )
        }
    }
}
