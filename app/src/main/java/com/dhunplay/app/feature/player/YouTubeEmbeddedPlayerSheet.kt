package com.dhunplay.app.feature.player

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.dhunplay.app.core.common.ExternalAppLauncher
import com.dhunplay.app.core.common.formatDuration
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunOutlinedButton
import com.dhunplay.app.core.designsystem.DhunPrimaryButton
import com.dhunplay.app.core.designsystem.ProviderBadge
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.playback.YouTubePlayerController
import com.dhunplay.app.playback.YouTubePlayerState

/**
 * Policy-compliant embedded YouTube IFrame Player (WebView).
 * - Keeps playback inside DhunPlay when embedding is permitted by the video owner.
 * - Exposes JS-bridged play, pause, seek, state, and progress updates.
 * - Detects owner-blocked embeds (error 101 / 150) & unavailable videos (100) and
 *   offers an explicit "Open in YouTube" button — NEVER silently redirects.
 * - Does NOT remove ads or extract unauthorized audio streams.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeEmbeddedPlayerSheet(
    state: YouTubePlayerState,
    pendingJsCommand: String?,
    controller: YouTubePlayerController,
    isFavourite: Boolean,
    onToggleFavourite: (MediaItem) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val media = state.activeMedia ?: return
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(0f) }

    val contentKey = state.videoId ?: state.playlistId ?: return
    val htmlPayload = remember(state.videoId, state.playlistId) {
        buildYouTubeIFrameHtml(videoId = state.videoId, playlistId = state.playlistId)
    }

    LaunchedEffect(pendingJsCommand) {
        val cmd = pendingJsCommand ?: return@LaunchedEffect
        webViewRef?.evaluateJavascript("if (window.ytPlayer && window.ytPlayer.$cmd) { window.ytPlayer.$cmd; }", null)
        controller.consumeJsCommand()
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.destroy()
            }
            webViewRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DhunColors.AmoledBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close YouTube player", tint = DhunColors.TextPrimary)
                }
                ProviderBadge(ProviderType.YOUTUBE)
                IconButton(onClick = { onToggleFavourite(media) }) {
                    Icon(
                        imageVector = if (isFavourite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Save to library",
                        tint = if (isFavourite) DhunColors.YouTube else DhunColors.TextSecondary
                    )
                }
            }

            // 16:9 Official YouTube IFrame Player Surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (state.embeddingBlocked) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = state.errorMessage ?: "Embedded playback is disabled by the video owner.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DhunColors.TextPrimary
                        )
                        DhunPrimaryButton(
                            text = "Open in YouTube",
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            containerColor = DhunColors.YouTube,
                            onClick = {
                                ExternalAppLauncher.openUrl(
                                    context,
                                    media.sourceUrl,
                                    ProviderType.YOUTUBE.officialPackage
                                )
                            }
                        )
                    }
                } else {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                setBackgroundColor(android.graphics.Color.BLACK)

                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            controller.onError(5)
                                        }
                                    }
                                }

                                addJavascriptInterface(
                                    YouTubeBridge(controller),
                                    "DhunPlayYT"
                                )
                                tag = contentKey
                                loadDataWithBaseURL(
                                    "https://www.youtube-nocookie.com",
                                    htmlPayload,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                                webViewRef = this
                            }
                        },
                        update = { wv ->
                            if (wv.tag != contentKey) {
                                wv.tag = contentKey
                                wv.loadDataWithBaseURL(
                                    "https://www.youtube-nocookie.com",
                                    htmlPayload,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            }
                        }
                    )

                    if (state.isBuffering && state.errorMessage == null) {
                        CircularProgressIndicator(
                            color = DhunColors.YouTube,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // Metadata & Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = DhunColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = media.artist,
                    style = MaterialTheme.typography.titleMedium,
                    color = DhunColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (state.errorMessage != null && !state.embeddingBlocked) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = DhunColors.Warning
                    )
                }

                // Bridged seek & transport controls
                if (!state.embeddingBlocked && state.durationSec > 0f) {
                    Column {
                        Slider(
                            value = if (isDragging) dragPos else state.progress,
                            onValueChange = {
                                isDragging = true
                                dragPos = it
                            },
                            onValueChangeFinished = {
                                isDragging = false
                                controller.seekToSeconds(dragPos * state.durationSec)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = DhunColors.YouTube,
                                activeTrackColor = DhunColors.YouTube,
                                inactiveTrackColor = DhunColors.BorderBright
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val sec = if (isDragging) dragPos * state.durationSec else state.positionSec
                            Text(formatDuration((sec * 1000).toLong()), style = MaterialTheme.typography.labelSmall, color = DhunColors.TextSecondary)
                            Text(formatDuration((state.durationSec * 1000).toLong()), style = MaterialTheme.typography.labelSmall, color = DhunColors.TextSecondary)
                        }
                    }
                }

                if (!state.embeddingBlocked) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DhunPrimaryButton(
                            text = if (state.isPlaying) "Pause" else "Play",
                            icon = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            containerColor = DhunColors.YouTube,
                            onClick = controller::togglePlayPause,
                            modifier = Modifier.weight(1f)
                        )
                        DhunOutlinedButton(
                            text = "Open in YouTube",
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            onClick = {
                                ExternalAppLauncher.openUrl(
                                    context,
                                    media.sourceUrl,
                                    ProviderType.YOUTUBE.officialPackage
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(DhunColors.SurfaceDark)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Playing via official YouTube IFrame Player. Some music videos restrict embedding by owner policy—if blocked, use Open in YouTube above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DhunColors.TextSecondary
                    )
                }
            }
        }
    }
}

private class YouTubeBridge(private val controller: YouTubePlayerController) {
    @JavascriptInterface
    fun onReady() {
        controller.onReady()
    }

    @JavascriptInterface
    fun onStateChange(stateCode: Int) {
        controller.onPlayerStateChange(stateCode)
    }

    @JavascriptInterface
    fun onProgress(currentSec: Float, durationSec: Float) {
        controller.onProgressUpdate(currentSec, durationSec)
    }

    @JavascriptInterface
    fun onError(errorCode: Int) {
        controller.onError(errorCode)
    }
}

private fun buildYouTubeIFrameHtml(videoId: String?, playlistId: String?): String {
    val safeVideo = videoId?.replace(Regex("[^A-Za-z0-9_-]"), "").orEmpty()
    val safePlaylist = playlistId?.replace(Regex("[^A-Za-z0-9_-]"), "").orEmpty()

    val playerConfig = if (safePlaylist.isNotBlank() && safeVideo.isBlank()) {
        """
        playerVars: {
            listType: 'playlist',
            list: '$safePlaylist',
            autoplay: 1,
            playsinline: 1,
            rel: 0,
            modestbranding: 1
        }
        """.trimIndent()
    } else {
        """
        videoId: '$safeVideo',
        playerVars: {
            autoplay: 1,
            playsinline: 1,
            rel: 0,
            modestbranding: 1
        }
        """.trimIndent()
    }

    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
            <style>
                html, body, #player { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
            </style>
        </head>
        <body>
            <div id="player"></div>
            <script src="https://www.youtube.com/iframe_api"></script>
            <script>
                var ytPlayer;
                var timer;
                function onYouTubeIframeAPIReady() {
                    ytPlayer = new YT.Player('player', {
                        width: '100%',
                        height: '100%',
                        $playerConfig,
                        events: {
                            'onReady': function() {
                                if (window.DhunPlayYT) DhunPlayYT.onReady();
                                timer = setInterval(function() {
                                    if (ytPlayer && ytPlayer.getCurrentTime && ytPlayer.getDuration) {
                                        var t = ytPlayer.getCurrentTime() || 0;
                                        var d = ytPlayer.getDuration() || 0;
                                        if (window.DhunPlayYT) DhunPlayYT.onProgress(t, d);
                                    }
                                }, 500);
                            },
                            'onStateChange': function(e) {
                                if (window.DhunPlayYT) DhunPlayYT.onStateChange(e.data);
                            },
                            'onError': function(e) {
                                if (window.DhunPlayYT) DhunPlayYT.onError(e.data);
                            }
                        }
                    });
                }
            </script>
        </body>
        </html>
    """.trimIndent()
}
