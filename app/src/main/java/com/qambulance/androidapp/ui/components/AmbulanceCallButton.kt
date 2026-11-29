package com.qambulance.androidapp.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qambulance.androidapp.AppStrings
import com.qambulance.androidapp.ui.theme.AppTheme

/**
 * Single circular button that looks like an authentic ambulance emergency call button.
 */
@Composable
fun AmbulanceCallButton(
    onClick: () -> Unit,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val infiniteTransition = rememberInfiniteTransition(label = "halo")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "haloScale",
    )

    val buttonScale = if (isPressed) 0.94f else 1.0f

    val colors = AppTheme.colors

    Box(
        modifier =
            modifier
                .size(175.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Outer pulsing emergency halo using theme colors
        if (!isLoading) {
            Box(
                modifier =
                    Modifier
                        .size(170.dp)
                        .scale(haloScale)
                        .background(colors.haloColor, CircleShape),
            )
        }

        // Circular Button Body
        Box(
            modifier =
                Modifier
                    .size(145.dp)
                    .scale(buttonScale)
                    .shadow(elevation = if (isPressed) 6.dp else 16.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(
                        brush =
                            Brush.radialGradient(
                                colors =
                                    listOf(
                                        colors.buttonGradientStart,
                                        colors.buttonGradientEnd,
                                    ),
                            ),
                    ).border(
                        width = 4.dp,
                        color = if (colors.isDark) colors.primary.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.9f),
                        shape = CircleShape,
                    ).clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = Color.White),
                        enabled = enabled && !isLoading,
                        role = Role.Button,
                        onClick = onClick,
                    ).testTag("ambulance_call_button"),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier =
                        Modifier
                            .size(48.dp)
                            .testTag("loading_indicator"),
                    color = Color.White,
                    strokeWidth = 4.dp,
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalHospital,
                        contentDescription = AppStrings.ambulanceCallIcon,
                        tint = Color.White,
                        modifier = Modifier.size(44.dp),
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = AppStrings.call,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = AppStrings.ambulance,
                        color = Color.White.copy(alpha = 0.95f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
