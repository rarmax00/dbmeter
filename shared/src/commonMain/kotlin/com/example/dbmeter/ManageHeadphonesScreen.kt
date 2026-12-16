package com.example.dbmeter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.example.dbmeter.audio.*
import com.example.dbmeter.i18n.*

private fun connectionIcon(type: ProfileConnectionType): String = when (type) {
    ProfileConnectionType.WIRED_3_5MM -> "🎧"
    ProfileConnectionType.USB_C -> "🔌"
    ProfileConnectionType.BLUETOOTH -> "📶"
}

/** Три протоколи підключення в один рядок: рівна ширина, короткі підписи, без переносу. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConnectionChipRow(
    selected: ProfileConnectionType,
    onSelect: (ProfileConnectionType) -> Unit,
    labelFor: (ProfileConnectionType) -> String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ProfileConnectionType.values().forEach { type ->
            FilterChip(
                selected = selected == type,
                onClick = { onSelect(type) },
                label = {
                    Text(
                        labelFor(type),
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    selectedLabelColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
private fun ProfileRow(
    profile: HeadphoneProfile,
    isActive: Boolean,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalStrings.current
    val scheme = MaterialTheme.colorScheme
    val borderColor by animateColorAsState(
        targetValue = if (isActive) scheme.primary else scheme.outlineVariant,
        animationSpec = tween(300)
    )
    val details = if (profile.sensitivityReference == SensitivityReference.MAX_OUTPUT_SPL) {
        "${s.connectionLabel(profile.connectionType)} · ${profile.sensitivityDb} ${s.unitDb} ${s.outputLevelChip}"
    } else if (profile.connectionType == ProfileConnectionType.BLUETOOTH) {
        s.connectionLabel(profile.connectionType)
    } else {
        val refShort = if (profile.sensitivityReference == SensitivityReference.PER_MILLIWATT)
            s.refMilliwatt else s.refVolt
        "${s.connectionLabel(profile.connectionType)} · ${profile.sensitivityDb} ${s.unitDb} " +
                "($refShort) · ${profile.impedanceOhms} ${s.unitOhm}"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onActivate)
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(
                connectionIcon(profile.connectionType),
                if (isActive) scheme.primary else scheme.secondary
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        profile.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isActive) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            s.profileActive,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary,
                            modifier = Modifier
                                .background(scheme.primary.copy(alpha = 0.14f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    details,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEdit) { Text("✎", fontSize = 18.sp) }
            IconButton(onClick = onDelete) { Text("🗑", fontSize = 18.sp) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ManageHeadphonesScreen(
    profiles: List<HeadphoneProfile>,
    referenceDatabase: ReferenceHeadphoneDatabase,
    currentOutputType: OutputType,
    matchedProfile: HeadphoneProfile?,
    onAdd: (HeadphoneProfile) -> Unit,
    onUpdate: (HeadphoneProfile) -> Unit,
    onDelete: (String) -> Unit,
    onSelectWiredProfile: (String?) -> Unit,
    onSetDeviceMapping: (String?) -> Unit
) {
    val s = LocalStrings.current
    val scheme = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<ReferenceHeadphoneSpec>>(emptyList()) }

    LaunchedEffect(searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            searchResults = emptyList()
            return@LaunchedEffect
        }
        delay(120)
        searchResults = withContext(Dispatchers.Default) {
            referenceDatabase.search(query).take(15)
        }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingProfileId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var connectionType by remember { mutableStateOf(ProfileConnectionType.WIRED_3_5MM) }
    var sensitivityText by remember { mutableStateOf("") }
    var sensitivityRef by remember { mutableStateOf(SensitivityReference.PER_MILLIWATT) }
    var impedanceText by remember { mutableStateOf("32") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var selectedSource by remember { mutableStateOf<String?>(null) }

    var pendingDeleteProfile by remember { mutableStateOf<HeadphoneProfile?>(null) }
    var pendingMismatchProfile by remember { mutableStateOf<HeadphoneProfile?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(infoMessage) {
        if (infoMessage != null) {
            delay(2500)
            infoMessage = null
        }
    }

    fun openAddDialog(prefill: ReferenceHeadphoneSpec? = null, prefillName: String? = null) {
        editingProfileId = null
        name = prefill?.name ?: prefillName ?: ""
        connectionType = prefill?.connectionType ?: ProfileConnectionType.WIRED_3_5MM
        sensitivityText = prefill?.sensitivityDb?.toString() ?: ""
        sensitivityRef = prefill?.sensitivityReference ?: SensitivityReference.PER_MILLIWATT
        impedanceText = prefill?.impedanceOhms?.toString() ?: "32"
        selectedSource = prefill?.source
        errorText = null
        showAddDialog = true
    }

    fun openEditDialog(profile: HeadphoneProfile) {
        editingProfileId = profile.id
        name = profile.name
        connectionType = profile.connectionType
        sensitivityText = profile.sensitivityDb.toString()
        sensitivityRef = profile.sensitivityReference
        impedanceText = profile.impedanceOhms.toString()
        selectedSource = null
        errorText = null
        showAddDialog = true
    }

    fun expectedOutputType(type: ProfileConnectionType): OutputType = when (type) {
        ProfileConnectionType.WIRED_3_5MM -> OutputType.WIRED_ANALOG
        ProfileConnectionType.USB_C -> OutputType.WIRED_USB
        ProfileConnectionType.BLUETOOTH -> OutputType.BLUETOOTH
    }

    fun applyProfile(profile: HeadphoneProfile) {
        when (profile.connectionType) {
            ProfileConnectionType.WIRED_3_5MM -> onSelectWiredProfile(profile.id)
            ProfileConnectionType.USB_C, ProfileConnectionType.BLUETOOTH -> onSetDeviceMapping(profile.id)
        }
    }

    fun requestActivate(profile: HeadphoneProfile) {
        when (currentOutputType) {
            OutputType.SPEAKER, OutputType.UNKNOWN -> infoMessage = s.connectFirst
            else ->
                if (expectedOutputType(profile.connectionType) == currentOutputType) {
                    applyProfile(profile)
                } else {
                    pendingMismatchProfile = profile
                }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = Dimens.screenPadding)) {
        Spacer(Modifier.height(8.dp))

        // Поле пошуку і кнопка "+" мають однакову висоту (64 dp) і вирівняні по центру
        Row(
            modifier = Modifier.fillMaxWidth().height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(s.searchDatabase) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            Spacer(Modifier.width(10.dp))
            FilledIconButton(
                onClick = { openAddDialog() },
                modifier = Modifier.size(64.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("+", fontSize = 30.sp, fontWeight = FontWeight.Bold)
            }
        }

        AnimatedVisibility(
            visible = searchQuery.isNotBlank(),
            enter = fadeIn() + expandVertically(),
            exit = ExitTransition.None
        ) {
            Column {
                Spacer(Modifier.height(10.dp))
                if (searchResults.isNotEmpty()) {
                    AppCard {
                        searchResults.forEach { spec ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { openAddDialog(prefill = spec) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    spec.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    spec.source,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    AppCard {
                        Column(modifier = Modifier.padding(Dimens.cardPadding)) {
                            Text(
                                s.notFoundInReference,
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            FilledTonalButton(
                                onClick = { openAddDialog(prefillName = searchQuery) },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(s.addManually(searchQuery))
                            }
                            Spacer(Modifier.height(6.dp))
                            TextButton(
                                onClick = { uriHandler.openUri(ProjectLinks.suggestHeadphoneUrl(searchQuery)) }
                            ) {
                                Text(s.suggestModel)
                            }
                            Text(
                                s.suggestModelHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Spacer(Modifier.height(8.dp))
        SectionLabel(s.savedHeadphones)

        AnimatedVisibility(visible = infoMessage != null) {
            Column {
                InfoBanner("ℹ️", infoMessage ?: "", Palette.Amber)
                Spacer(Modifier.height(10.dp))
            }
        }

        if (profiles.isEmpty()) {
            Text(
                s.profilesEmpty,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 16.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(profiles, key = { it.id }) { profile ->
                ProfileRow(
                    profile = profile,
                    isActive = matchedProfile?.id == profile.id,
                    onActivate = { requestActivate(profile) },
                    onEdit = { openEditDialog(profile) },
                    onDelete = { pendingDeleteProfile = profile }
                )
            }
        }
    }

    if (showAddDialog) {
        val isBluetooth = connectionType == ProfileConnectionType.BLUETOOTH
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (editingProfileId != null) s.editHeadphone else s.addHeadphone) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; errorText = null },
                        label = { Text(s.nameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    ConnectionChipRow(
                        selected = connectionType,
                        onSelect = { type ->
                            connectionType = type
                            if (type != ProfileConnectionType.USB_C &&
                                sensitivityRef == SensitivityReference.MAX_OUTPUT_SPL
                            ) sensitivityRef = SensitivityReference.PER_MILLIWATT
                        },
                        labelFor = { s.connectionLabel(it) }
                    )

                    if (isBluetooth) {
                        InfoBanner("📶", s.bluetoothSpecsNotUsed, scheme.primary)
                    } else {
                        OutlinedTextField(
                            value = sensitivityText,
                            onValueChange = { sensitivityText = it; errorText = null },
                            label = {
                                Text(
                                    if (sensitivityRef == SensitivityReference.MAX_OUTPUT_SPL) s.outputLevelLabel
                                    else s.sensitivityLabel
                                )
                            },
                            supportingText = if (sensitivityRef == SensitivityReference.MAX_OUTPUT_SPL) {
                                { Text(s.outputLevelHint) }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SensitivityReference.values()
                                .filter {
                                    it != SensitivityReference.MAX_OUTPUT_SPL ||
                                            connectionType == ProfileConnectionType.USB_C
                                }
                                .forEach { ref ->
                                    AppChip(
                                        selected = sensitivityRef == ref,
                                        onClick = { sensitivityRef = ref },
                                        label = s.sensitivityRefLabel(ref)
                                    )
                                }
                        }
                        OutlinedTextField(
                            value = impedanceText,
                            onValueChange = { impedanceText = it; errorText = null },
                            label = { Text(s.impedanceLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    selectedSource?.let {
                        Text(
                            s.sourceLabel(it),
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    errorText?.let {
                        InfoBanner("⚠", it, Palette.Red)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    // Для Bluetooth зберігаємо модельну стелю гучності з бази (або 100 дБ для невідомої моделі)
                    val sensitivity = if (isBluetooth) {
                        sensitivityText.replace(',', '.').toFloatOrNull() ?: 100f
                    } else {
                        sensitivityText.replace(',', '.').toFloatOrNull()
                    }
                    val impedance = if (isBluetooth) 32f
                    else impedanceText.replace(',', '.').toFloatOrNull()
                    errorText = when {
                        name.isBlank() -> s.errEnterName
                        sensitivity == null -> s.errSensitivityNumber
                        sensitivity < 70f || sensitivity > 140f -> s.errSensitivityRange
                        impedance == null || impedance <= 0f -> s.errImpedanceNumber
                        impedance > 1000f -> s.errImpedanceHigh
                        else -> null
                    }
                    if (errorText == null) {
                        val reference = if (isBluetooth) SensitivityReference.MAX_OUTPUT_SPL else sensitivityRef
                        val editId = editingProfileId
                        if (editId != null) {
                            onUpdate(
                                HeadphoneProfile(
                                    id = editId, name = name, connectionType = connectionType,
                                    sensitivityDb = sensitivity!!, sensitivityReference = reference,
                                    impedanceOhms = impedance!!
                                )
                            )
                        } else {
                            onAdd(
                                HeadphoneProfile(
                                    id = kotlin.random.Random.nextLong().toString(),
                                    name = name, connectionType = connectionType,
                                    sensitivityDb = sensitivity!!, sensitivityReference = reference,
                                    impedanceOhms = impedance!!
                                )
                            )
                        }
                        showAddDialog = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(s.cancel) }
            }
        )
    }

    pendingDeleteProfile?.let { profile ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProfile = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(s.deleteTitle) },
            text = { Text(s.deleteMessage(profile.name)) },
            confirmButton = {
                TextButton(onClick = { onDelete(profile.id); pendingDeleteProfile = null }) {
                    Text(s.delete, color = scheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProfile = null }) { Text(s.cancel) }
            }
        )
    }

    pendingMismatchProfile?.let { profile ->
        AlertDialog(
            onDismissRequest = { pendingMismatchProfile = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(s.mismatchTitle) },
            text = {
                Text(
                    s.mismatchMessage(
                        s.outputLabel(currentOutputType),
                        profile.name,
                        s.connectionLabel(profile.connectionType)
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = { applyProfile(profile); pendingMismatchProfile = null }) {
                    Text(s.applyAnyway)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingMismatchProfile = null }) { Text(s.cancel) }
            }
        )
    }
}