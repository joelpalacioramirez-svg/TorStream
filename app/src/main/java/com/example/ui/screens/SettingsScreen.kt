package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.ConversionProvider
import com.example.data.model.DebridAccountStatus
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.MonoFontFamily

@Composable
fun SettingsScreen(
    settings: AppSettings,
    isStremioInstalled: Boolean,
    verifyingProvider: ConversionProvider?,
    accountStatuses: Map<ConversionProvider, DebridAccountStatus>,
    historyCount: Int,
    onSaveSettings: (AppSettings) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onVerifyAccount: (ConversionProvider, String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeProvider by remember { mutableStateOf(settings.activeProvider) }
    var rdKey by remember { mutableStateOf(settings.realDebridKey) }
    var adKey by remember { mutableStateOf(settings.allDebridKey) }
    var tbKey by remember { mutableStateOf(settings.torBoxKey) }
    var autoCopy by remember { mutableStateOf(settings.autoCopyOnConvert) }
    var preferStremio by remember { mutableStateOf(settings.preferStremioApp) }
    var autoFilterVideo by remember { mutableStateOf(settings.autoFilterVideoOnly) }
    var showClearDialog by remember { mutableStateOf(false) }

    LaunchedEffect(settings) {
        activeProvider = settings.activeProvider
        rdKey = settings.realDebridKey
        adKey = settings.allDebridKey
        tbKey = settings.torBoxKey
        autoCopy = settings.autoCopyOnConvert
        preferStremio = settings.preferStremioApp
        autoFilterVideo = settings.autoFilterVideoOnly
    }

    fun currentDraft(): AppSettings = AppSettings(
        activeProvider = activeProvider,
        realDebridKey = rdKey.trim(),
        allDebridKey = adKey.trim(),
        torBoxKey = tbKey.trim(),
        autoCopyOnConvert = autoCopy,
        preferStremioApp = preferStremio,
        autoFilterVideoOnly = autoFilterVideo,
        darkTheme = settings.darkTheme
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Stremio Detection Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (isStremioInstalled) EmeraldContainer.copy(alpha = 0.85f)
                else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (isStremioInstalled) EmeraldReady.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (isStremioInstalled) Icons.Rounded.CheckCircle else Icons.Rounded.Tv,
                        contentDescription = null,
                        tint = if (isStremioInstalled) EmeraldReady else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = if (isStremioInstalled) {
                                stringResource(R.string.settings_stremio_status_installed)
                            } else {
                                stringResource(R.string.settings_stremio_status_missing)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Paquete objetivo: com.stremio.one",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Privacy Callout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.settings_privacy_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            // Active Provider Selector & API Keys
            Text(
                text = stringResource(R.string.settings_active_provider),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            ConversionProvider.entries.forEach { provider ->
                val isSelected = activeProvider == provider
                val keyValue = when (provider) {
                    ConversionProvider.STREMIO_DIRECT -> ""
                    ConversionProvider.REAL_DEBRID -> rdKey
                    ConversionProvider.ALL_DEBRID -> adKey
                    ConversionProvider.TORBOX -> tbKey
                }
                val status = accountStatuses[provider]
                ProviderConfigCard(
                    provider = provider,
                    selected = isSelected,
                    apiKey = keyValue,
                    isVerifying = verifyingProvider == provider,
                    accountStatus = status,
                    onSelect = { activeProvider = provider },
                    onKeyChange = { newVal ->
                        when (provider) {
                            ConversionProvider.REAL_DEBRID -> rdKey = newVal
                            ConversionProvider.ALL_DEBRID -> adKey = newVal
                            ConversionProvider.TORBOX -> tbKey = newVal
                            ConversionProvider.STREMIO_DIRECT -> {}
                        }
                    },
                    onVerify = {
                        onSaveSettings(currentDraft())
                        onVerifyAccount(provider, keyValue)
                    }
                )
            }

            Button(
                onClick = { onSaveSettings(currentDraft()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_settings_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_save_settings),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            // Playback Preferences Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.settings_preferences_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    PreferenceToggleRow(
                        title = stringResource(R.string.settings_prefer_stremio),
                        subtitle = "Abre los enlaces directos directamente en Stremio cuando está instalado.",
                        checked = preferStremio,
                        onCheckedChange = {
                            preferStremio = it
                            onSaveSettings(currentDraft().copy(preferStremioApp = it))
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PreferenceToggleRow(
                        title = stringResource(R.string.settings_auto_copy),
                        subtitle = "Copia el enlace generado al portapapeles al completar la conversión.",
                        checked = autoCopy,
                        onCheckedChange = {
                            autoCopy = it
                            onSaveSettings(currentDraft().copy(autoCopyOnConvert = it))
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PreferenceToggleRow(
                        title = stringResource(R.string.settings_auto_filter_video),
                        subtitle = "En Debrid, selecciona automáticamente solo archivos .mkv, .mp4 y video.",
                        checked = autoFilterVideo,
                        onCheckedChange = {
                            autoFilterVideo = it
                            onSaveSettings(currentDraft().copy(autoFilterVideoOnly = it))
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PreferenceToggleRow(
                        title = stringResource(R.string.settings_theme_dark),
                        subtitle = "Cambia entre el tema Obsidiana oscuro y el tema Día claro.",
                        checked = settings.darkTheme,
                        onCheckedChange = onToggleDarkTheme
                    )
                }
            }

            // Clear History Action
            if (historyCount > 0) {
                OutlinedButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("clear_history_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${stringResource(R.string.action_clear_history)} ($historyCount)",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("¿Vaciar biblioteca?") },
            text = { Text("Se eliminarán los $historyCount enlaces guardados localmente en este dispositivo.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    }
                ) {
                    Text("Eliminar todo", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ProviderConfigCard(
    provider: ConversionProvider,
    selected: Boolean,
    apiKey: String,
    isVerifying: Boolean,
    accountStatus: DebridAccountStatus?,
    onSelect: () -> Unit,
    onKeyChange: (String) -> Unit,
    onVerify: () -> Unit
) {
    var showKey by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSelect)
            .testTag("settings_provider_card_${provider.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.surfaceContainer
            else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = provider.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = provider.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!provider.requiresApiKey) {
                    Surface(
                        shape = CircleShape,
                        color = EmeraldContainer
                    ) {
                        Text(
                            text = "Sin clave",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldReady,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else if (apiKey.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(EmeraldReady)
                    )
                }
            }

            if (provider.requiresApiKey) {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = onKeyChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_key_input_${provider.id}"),
                    label = { Text(stringResource(R.string.settings_api_key_label)) },
                    placeholder = { Text(stringResource(R.string.settings_api_key_hint)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_password),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = provider.tokenHelpUrl.removePrefix("https://"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = onVerify,
                        enabled = !isVerifying && apiKey.isNotBlank(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("verify_button_${provider.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isVerifying) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_test_connection))
                    }
                }

                AnimatedVisibility(visible = accountStatus != null) {
                    accountStatus?.let { st ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (st.isConnected) EmeraldContainer.copy(alpha = 0.75f)
                                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (st.isConnected) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (st.isConnected) EmeraldReady else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (st.isConnected) {
                                    buildString {
                                        append("${st.username} · ${st.plan}")
                                        if (st.expirationText.isNotBlank()) append(" (hasta ${st.expirationText})")
                                    }
                                } else {
                                    st.errorMessage ?: "Error al verificar"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (st.isConnected) EmeraldReady else MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
