package com.example.dbmeter

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.dbmeter.i18n.*
import com.example.dbmeter.permissions.*

/**
 * Пускає в застосунок лише коли надано ВСІ потрібні дозволи.
 * Поки їх немає, вміст (а отже вимірювання, сервіс, облік) навіть не створюється.
 */
@Composable
internal fun PermissionGuard(gate: PermissionGate, content: @Composable () -> Unit) {
    var states by remember { mutableStateOf(gate.states()) }

    LaunchedEffect(gate) {
        while (true) {
            val fresh = gate.states()
            if (fresh != states) states = fresh
            delay(500)
        }
    }

    if (states.all { it.granted }) {
        content()
    } else {
        PermissionGateScreen(
            states = states,
            onRequest = { gate.requestMissing() },
            onOpenSettings = { gate.openAppSettings() }
        )
    }
}

private fun permissionIcon(permission: AppPermission): String = when (permission) {
    AppPermission.MICROPHONE -> "🎤"
    AppPermission.BLUETOOTH -> "📶"
    AppPermission.NOTIFICATIONS -> "🔔"
}

private fun permissionTitle(s: Strings, permission: AppPermission): String = when (permission) {
    AppPermission.MICROPHONE -> s.permMicTitle
    AppPermission.BLUETOOTH -> s.permBluetoothTitle
    AppPermission.NOTIFICATIONS -> s.permNotificationsTitle
}

private fun permissionWhy(s: Strings, permission: AppPermission): String = when (permission) {
    AppPermission.MICROPHONE -> s.permMicWhy
    AppPermission.BLUETOOTH -> s.permBluetoothWhy
    AppPermission.NOTIFICATIONS -> s.permNotificationsWhy
}

@Composable
private fun PermissionStatusChip(state: PermissionState) {
    val s = LocalStrings.current
    val (text, color) = when {
        state.granted -> s.permGranted to Palette.Green
        state.permanentlyDenied -> s.permBlocked to Palette.Red
        else -> s.permMissing to Palette.Amber
    }
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun PermissionRow(state: PermissionState) {
    val s = LocalStrings.current
    val scheme = MaterialTheme.colorScheme
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Dimens.cardPadding),
            verticalAlignment = Alignment.Top
        ) {
            IconBadge(
                permissionIcon(state.permission),
                if (state.granted) Palette.Green else scheme.primary
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    permissionTitle(s, state.permission),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    permissionWhy(s, state.permission),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            PermissionStatusChip(state)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PermissionGateScreen(
    states: List<PermissionState>,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val s = LocalStrings.current
    val scheme = MaterialTheme.colorScheme
    val anyRequestable = states.any { !it.granted && !it.permanentlyDenied }
    val anyBlocked = states.any { !it.granted && it.permanentlyDenied }

    Scaffold(containerColor = scheme.background) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.screenPadding, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Reveal(0) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🔒", fontSize = 56.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        s.permTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        s.permSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            states.forEachIndexed { index, state ->
                Reveal(index + 1) { PermissionRow(state) }
                Spacer(Modifier.height(10.dp))
            }

            if (anyBlocked) {
                Spacer(Modifier.height(4.dp))
                InfoBanner("ℹ️", s.permBlockedHint, Palette.Amber)
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = if (anyRequestable) onRequest else onOpenSettings,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    if (anyRequestable) s.permGrantButton else s.permSettingsButton,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (anyRequestable && anyBlocked) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(s.permSettingsButton)
                }
            }
        }
    }
}