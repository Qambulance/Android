package com.qambulance.androidapp.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qambulance.androidapp.AppStrings
import com.qambulance.androidapp.R
import com.qambulance.androidapp.ui.theme.AppTheme
import kotlinx.coroutines.delay

/**
 * Loading screen featuring the supplied Qambulance brand logo.
 */
@Composable
fun LoadingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    autoDismissMillis: Long = 2000L,
) {
    if (autoDismissMillis > 0) {
        LaunchedEffect(Unit) {
            delay(autoDismissMillis)
            onFinished()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "pulseScale",
    )

    val themeColors = AppTheme.colors
    val foreground = androidx.compose.material3.MaterialTheme.colorScheme.onBackground

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(themeColors.background)
                .testTag("loading_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.qambulance_logo),
                contentDescription = AppStrings.appName,
                modifier =
                    Modifier
                        .size(190.dp)
                        .scale(pulseScale)
                        .shadow(16.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .testTag("loading_logo"),
                contentScale = ContentScale.Fit,
            )

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = AppStrings.appName,
                color = foreground,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("loading_title"),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = AppStrings.loadingDescription,
                color = themeColors.textSecondary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Manual enter button for quick navigation or tests
            Button(
                onClick = onFinished,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = themeColors.primary,
                        contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary,
                    ),
                shape = RoundedCornerShape(24.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                modifier = Modifier.testTag("enter_app_button"),
            ) {
                Text(
                    text = AppStrings.launch,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }
        }
    }
}
