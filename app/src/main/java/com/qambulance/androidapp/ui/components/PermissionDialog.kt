package com.qambulance.androidapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qambulance.androidapp.AppStrings
import com.qambulance.androidapp.ui.theme.AppTheme

@Composable
fun PermissionDialog(
    canRequestPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag("permission_dialog"),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.cardBackground,
        icon = {
            Box(
                modifier =
                    Modifier
                        .size(52.dp)
                        .background(colors.accent.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOff,
                    contentDescription = AppStrings.locationRequired,
                    tint = colors.accent,
                    modifier = Modifier.size(28.dp),
                )
            }
        },
        title = {
            Text(
                text = AppStrings.locationRequiredDialogTitle,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = colors.textPrimary,
            )
        },
        text = {
            Column {
                Text(
                    text = AppStrings.permissionDescription,
                    fontSize = 14.sp,
                    color = colors.textSecondary,
                    lineHeight = 20.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text =
                        if (canRequestPermission) {
                            AppStrings.permissionRequiredDescription
                        } else {
                            AppStrings.permissionBlockedDescription
                        },
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = if (canRequestPermission) onRequestPermission else onOpenAppSettings,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("grant_permission_button"),
            ) {
                Text(if (canRequestPermission) AppStrings.grantPermission else AppStrings.openAppSettings, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("dismiss_permission_button"),
            ) {
                Text(AppStrings.notNow)
            }
        },
    )
}
