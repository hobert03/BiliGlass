/*
 * Copyright (C) 2026 BiliGlass Contributors
 *
 * This file is part of BiliGlass (https://github.com/hobert03/BiliGlass).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */

package blbl.cat3399.ui.foundation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Immutable focus boundary configuration for TV D-pad navigation groups.
 * When a direction is trapped, focus movement past that edge is cancelled via
 * [FocusRequester.Cancel] instead of leaking to unrelated siblings.
 */
@Immutable
data class TvFocusBoundary(
    val trapUp: Boolean = false,
    val trapDown: Boolean = false,
    val trapLeft: Boolean = false,
    val trapRight: Boolean = false,
) {
    companion object {
        val None = TvFocusBoundary()
        val All = TvFocusBoundary(trapUp = true, trapDown = true, trapLeft = true, trapRight = true)
        val Vertical = TvFocusBoundary(trapUp = true, trapDown = true)
        val Horizontal = TvFocusBoundary(trapLeft = true, trapRight = true)
    }
}

/**
 * Immutable snapshot describing the active overlay focus state exposed to descendants.
 */
@Immutable
data class TvOverlayFocusState(
    val isOverlayOpen: Boolean = false,
)

/**
 * Lightweight tracker enabling underlying TV nodes to register their [FocusRequester]
 * when focused so [TvOverlayHost] can deterministically restore focus after an overlay closes.
 */
class TvFocusAnchorRegistry {
    internal var lastFocusedRequester: FocusRequester? by mutableStateOf(null)
        private set

    fun recordFocused(requester: FocusRequester) {
        lastFocusedRequester = requester
    }

    fun requestLastFocus(): Boolean {
        val target = lastFocusedRequester ?: return false
        return runCatching {
            target.requestFocus()
            true
        }.getOrDefault(false)
    }
}

val LocalTvOverlayFocusState = compositionLocalOf { TvOverlayFocusState() }
val LocalTvFocusAnchorRegistry = compositionLocalOf<TvFocusAnchorRegistry?> { null }

/**
 * Registers this focusable node with the nearest [TvOverlayHost] so that closing an overlay
 * restores D-pad focus back to the exact item that opened it.
 */
fun Modifier.tvFocusAnchor(
    requester: FocusRequester,
): Modifier = composed {
    val registry = LocalTvFocusAnchorRegistry.current
    this
        .focusRequester(requester)
        .onFocusChanged { state ->
            // Use hasFocus so wrapping a focusable card (e.g. GlassBangumiCard) still records its anchor
            if (state.hasFocus) {
                registry?.recordFocused(requester)
            }
        }
}

/**
 * Generic TV focus group modifier combining Compose Foundation's [focusGroup] with
 * configurable [FocusRequester.Cancel] edge traps and optional explicit directional targets.
 */
fun Modifier.tvFocusGroup(
    boundary: TvFocusBoundary = TvFocusBoundary.None,
    up: FocusRequester? = null,
    down: FocusRequester? = null,
    left: FocusRequester? = null,
    right: FocusRequester? = null,
): Modifier = this
    .focusProperties {
        when {
            up != null -> this.up = up
            boundary.trapUp -> this.up = FocusRequester.Cancel
        }
        when {
            down != null -> this.down = down
            boundary.trapDown -> this.down = FocusRequester.Cancel
        }
        when {
            left != null -> this.left = left
            boundary.trapLeft -> this.left = FocusRequester.Cancel
        }
        when {
            right != null -> this.right = right
            boundary.trapRight -> this.right = FocusRequester.Cancel
        }
    }
    .focusGroup()

/**
 * Automatically brings a focused item into view inside a `Column + verticalScroll` container
 * (such as BiliGlass's SettingsPage), preventing D-pad focus from scrolling off-screen.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.tvBringIntoViewOnFocus(
    bringIntoViewRequester: BringIntoViewRequester? = null,
): Modifier = composed {
    val requester = bringIntoViewRequester ?: remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    this
        .bringIntoViewRequester(requester)
        .onFocusChanged { state ->
            if (state.isFocused) {
                scope.launch {
                    runCatching { requester.bringIntoView() }
                }
            }
        }
}

/**
 * Pure-Foundation scrollable Settings container built on `Column + verticalScroll`
 * with edge focus trapping and [BringIntoViewRequester] friendliness.
 */
@Composable
fun TvScrollableSettingsColumn(
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    contentPadding: PaddingValues = PaddingValues(horizontal = 32.dp, vertical = 24.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(16.dp),
    boundary: TvFocusBoundary = TvFocusBoundary(trapUp = true, trapDown = true, trapRight = true),
    leftExitRequester: FocusRequester? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(contentPadding)
            .tvFocusGroup(
                boundary = boundary,
                left = leftExitRequester,
            ),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

/**
 * Root host for TV modals, episode drawers, diagnostic panels, and comment sheets.
 *
 * Behavior:
 * 1. While [overlayVisible] is true, the underlying [content] layer receives
 *    `focusProperties { canFocus = false }` so D-pad events can never escape behind the modal.
 * 2. Intercepts Android Back ([BackHandler]) as well as hardware `Key.Back` / `Key.Escape`
 *    to invoke [onDismissOverlay].
 * 3. Moves initial focus to [overlayInitialFocus] when opened, and restores focus to
 *    [fallbackRestoreFocus] or the last recorded [tvFocusAnchor] when dismissed.
 */
@Composable
fun TvOverlayHost(
    overlayVisible: Boolean,
    onDismissOverlay: () -> Unit,
    modifier: Modifier = Modifier,
    overlayInitialFocus: FocusRequester = remember { FocusRequester() },
    fallbackRestoreFocus: FocusRequester? = null,
    content: @Composable BoxScope.() -> Unit,
    overlay: @Composable BoxScope.(initialFocusRequester: FocusRequester) -> Unit,
) {
    val anchorRegistry = remember { TvFocusAnchorRegistry() }
    var wasOverlayOpen by remember { mutableStateOf(false) }

    BackHandler(enabled = overlayVisible) {
        onDismissOverlay()
    }

    LaunchedEffect(overlayVisible) {
        if (overlayVisible) {
            wasOverlayOpen = true
            // Wait for Popup window + Compose layout attachment before requesting focus
            withFrameNanos { }
            withFrameNanos { }
            val focused = runCatching {
                overlayInitialFocus.requestFocus()
                true
            }.getOrDefault(false)
            if (!focused) {
                kotlinx.coroutines.delay(32L)
                runCatching { overlayInitialFocus.requestFocus() }
            }
        } else if (wasOverlayOpen) {
            wasOverlayOpen = false
            withFrameNanos { }
            val restored = anchorRegistry.requestLastFocus()
            if (!restored && fallbackRestoreFocus != null) {
                runCatching { fallbackRestoreFocus.requestFocus() }
            }
        }
    }

    CompositionLocalProvider(
        LocalTvOverlayFocusState provides TvOverlayFocusState(isOverlayOpen = overlayVisible),
        LocalTvFocusAnchorRegistry provides anchorRegistry,
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            // Underlying content layer: locked out while overlay Popup window is active.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusProperties {
                        canFocus = false
                        onEnter = {
                            if (overlayVisible) cancelFocusChange()
                        }
                    }
                    .focusGroup(),
                content = content,
            )

            // Active overlay hosted in a dedicated focusable Popup window for true TV focus isolation.
            if (overlayVisible) {
                Popup(
                    alignment = Alignment.Center,
                    onDismissRequest = onDismissOverlay,
                    properties = PopupProperties(
                        focusable = true,
                        dismissOnBackPress = true,
                        dismissOnClickOutside = false,
                        clippingEnabled = false,
                    ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .tvFocusGroup(boundary = TvFocusBoundary.All)
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyUp &&
                                    (event.key == Key.Back || event.key == Key.Escape)
                                ) {
                                    onDismissOverlay()
                                    true
                                } else {
                                    false
                                }
                            },
                    ) {
                        overlay(overlayInitialFocus)
                    }
                }
            }
        }
    }
}
