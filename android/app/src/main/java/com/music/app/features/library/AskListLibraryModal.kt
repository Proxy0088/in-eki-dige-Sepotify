package com.music.app.features.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentGold
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import com.music.app.core.designsystem.theme.tactileClickable

@Composable
fun AskListLibraryModal(
    isOpen: Boolean,
    onClose: () -> Unit,
    onSelectLibrary: (String) -> Unit,
    libraries: List<String> = listOf("Liked Songs", "Chill Waves", "Gaming Sessions", "Recent Grooves", "Favorites"),
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current

    AnimatedVisibility(
        visible = isOpen,
        enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
        exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (colors.isDark) 0.68f else 0.40f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onClose() },
            contentAlignment = Alignment.Center
        ) {
            val modalShape = RoundedCornerShape(24.dp)

            Column(
                modifier = Modifier
                    .animateEnterExit(
                        enter = scaleIn(
                            initialScale = 0.94f,
                            transformOrigin = TransformOrigin.Center,
                            animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_MODAL)
                        ),
                        exit = scaleOut(
                            targetScale = 0.96f,
                            transformOrigin = TransformOrigin.Center,
                            animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)
                        )
                    )
                    .width(340.dp)
                    .height(400.dp)
                    .shadow(elevation = 24.dp, shape = modalShape)
                    .clip(modalShape)
                    .background(colors.surfaceCard)
                    .border(1.dp, colors.borderMedium, modalShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* consume click */ }
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        val strings = LocalAppStrings.current
                        Text(
                            text = strings.saveToLibrary,
                            fontFamily = UbuntuFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = strings.collectionsCount(libraries.size),
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceSubtle)
                            .border(1.dp, colors.borderSubtle, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = LocalAppStrings.current.close,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(0.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(libraries) { libName ->
                        val isHeart = libName.lowercase().contains("like") || libName.lowercase().contains("favorite")
                        val itemShape = RoundedCornerShape(16.dp)
                        val iconTint = if (isHeart) colors.accentPrimary else AccentGold

                        Column(
                            modifier = Modifier
                                .height(104.dp)
                                .tactileClickable(pressedScale = 0.96f) {
                                    onSelectLibrary(libName)
                                    onClose()
                                }
                                .clip(itemShape)
                                .background(colors.surfaceSubtle)
                                .border(1.dp, colors.borderSubtle, itemShape)
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(iconTint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isHeart) Icons.Default.Favorite else Icons.Default.Bookmark,
                                    contentDescription = libName,
                                    tint = iconTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = libName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
