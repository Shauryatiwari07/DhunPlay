package com.dhunplay.app.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunLogoMark
import com.dhunplay.app.core.designsystem.DhunOutlinedButton
import com.dhunplay.app.core.designsystem.DhunPrimaryButton
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val subtitle: String
)

@Composable
fun OnboardingScreen(
    onRequestAudioPermission: () -> Unit,
    onFinish: () -> Unit
) {
    val pages = listOf(
        OnboardingPage(
            icon = Icons.Rounded.Link,
            title = "Universal Link Recognition",
            subtitle = "Paste any YouTube, Spotify, or SoundCloud link. DhunPlay detects the platform, media type, and fetches artwork previews automatically."
        ),
        OnboardingPage(
            icon = Icons.Rounded.GraphicEq,
            title = "One Unified Media Experience",
            subtitle = "Play your local device audio natively with background playback, notifications, lock-screen controls, queues, and custom playlists."
        ),
        OnboardingPage(
            icon = Icons.Rounded.Security,
            title = "Honest & Privacy-First",
            subtitle = "No ad blocking, no unauthorized extraction, and zero hidden clipboard reads. Protected streaming links hand off cleanly to official apps."
        )
    )

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        DhunColors.VioletDeep.copy(alpha = 0.35f),
                        DhunColors.AmoledBlack,
                        DhunColors.AmoledBlack
                    )
                )
            )
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DhunLogoMark()
            TextButton(onClick = onFinish) {
                Text("Skip", color = DhunColors.TextSecondary)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.align(Alignment.Center).fillMaxWidth()
        ) { index ->
            val page = pages[index]
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(DhunColors.VioletPrimary.copy(alpha = 0.35f), DhunColors.SurfaceElevated)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(page.icon, contentDescription = null, tint = DhunColors.VioletBright, modifier = Modifier.size(52.dp))
                }
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = DhunColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = page.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = DhunColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(pages.size) { i ->
                    val selected = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (selected) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (selected) DhunColors.VioletPrimary else DhunColors.BorderBright)
                    )
                }
            }

            if (pagerState.currentPage == pages.lastIndex) {
                DhunOutlinedButton(
                    text = "Allow Local Audio Access",
                    onClick = onRequestAudioPermission,
                    modifier = Modifier.fillMaxWidth()
                )
                DhunPrimaryButton(
                    text = "Start Listening",
                    onClick = onFinish,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                DhunPrimaryButton(
                    text = "Next",
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
