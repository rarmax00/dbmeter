package com.example.dbmeter

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.dbmeter.audio.*
import com.example.dbmeter.i18n.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReferenceUpdateRow(database: ReferenceHeadphoneDatabase) {
    if (!database.supportsUpdate()) return
    val s = LocalStrings.current
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var total by remember { mutableStateOf(database.entryCount()) }
    var message by remember { mutableStateOf<String?>(null) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                s.referenceCount(total),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant
            )
            message?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(
            enabled = !busy,
            shape = RoundedCornerShape(14.dp),
            onClick = {
                busy = true
                message = null
                scope.launch {
                    val result = database.updateFromServer()
                    total = database.entryCount()
                    message = when (result.status) {
                        ReferenceUpdateStatus.UPDATED -> s.referenceUpdated(result.added)
                        ReferenceUpdateStatus.NO_CHANGES -> s.referenceNoChanges
                        ReferenceUpdateStatus.FAILED -> s.referenceFailed
                    }
                    busy = false
                }
            }
        ) {
            Text(if (busy) s.referenceUpdating else s.referenceUpdate)
        }
    }
}