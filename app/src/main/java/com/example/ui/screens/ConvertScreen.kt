package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ConvertedLinkEntity
import com.example.data.model.AppSettings
import com.example.data.model.ConversionProvider
import com.example.data.model.ConversionState
import com.example.data.model.ParsedTorrent
import com.example.data.model.SourceKind
import com.example.data.model.StreamFileItem
import com.example.domain.StremioLauncher
import com.example.domain.TorrentParser
import com.example.ui.components.MonoUrlBox
import com.example.ui.components.QualityBadgeRow
import com.example.ui.components.QuickExportActionRow
import com.example.ui.components.SpecBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.StremioLaunchButton
import com.example.ui.components.languageBadges
import com.example.ui.components.qualityBadges
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.VioletStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConvertScreen(
    rawInput: String,
    parsedTorrent: ParsedTorrent?,
    conversionState: ConversionState,
    latestResult: ConvertedLinkEntity?,
    settings: AppSettings,
    isStremioInstalled: Boolean,
    decodeFiles: (ConvertedLinkEntity) -> List<StreamFileItem>,
    onInputChanged: (String) -> Unit,
    onClearInput: () -> Unit,
    onPickTorrentFile: () -> Unit,
    onApplySample: (String) -> Unit,
    onSelectProvider: (ConversionProvider) -> Unit,
    onConvert: () -> Unit,
    onToggleFavorite: (ConvertedLinkEntity) -> Unit,
    onOpenDetail: (ConvertedLinkEntity) -> Unit,
    onGoToSettings: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val isConverting = conversionState is ConversionState.InProgress

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner
            HeroBannerCard(isStremioInstalled = isStremioInstalled)

            // Source Input Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.input_card_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (rawInput.isNotEmpty()) {
                            IconButton(
                                onClick = onClearInput,
                                modifier = Modifier.testTag("clear_input_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = stringResource(R.string.cd_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = rawInput,
                        onValueChange = onInputChanged,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 104.dp, max = 160.dp)
                            .testTag("torrent_input_field"),
                        placeholder = {
                            Text(
                                text = stringResource(R.string.input_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = MonoFontFamily
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        maxLines = 5
                    )

                    // Action Buttons: Paste & Pick .torrent file
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val text = StremioLauncher.readFromClipboard(context)
                                if (text != null) {
                                    onInputChanged(text)
                                } else {
                                    onShowMessage(context.getString(R.string.msg_clipboard_empty))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("paste_clipboard_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_paste), maxLines = 1)
                        }

                        FilledTonalButton(
                            onClick = onPickTorrentFile,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pick_torrent_file_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_pick_torrent), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    // Legal Creative Commons quick-test chips
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Prueba rápida con enlaces libres (Creative Commons):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TorrentParser.LEGAL_SAMPLES.forEachIndexed { idx, sample ->
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onApplySample(sample.value) }
                                        .testTag("sample_chip_$idx"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = sample.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Parsed Preview
            AnimatedVisibility(
                visible = parsedTorrent != null && parsedTorrent.isValid,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                parsedTorrent?.let { parsed ->
                    ParsedPreviewCard(parsed = parsed)
                }
            }

            // Provider Mode Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Motor de conversión",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = onGoToSettings,
                        modifier = Modifier.testTag("configure_providers_button")
                    ) {
                        Text("Configurar claves")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConversionProvider.entries.forEach { provider ->
                        val selected = settings.activeProvider == provider
                        val hasKey = !provider.requiresApiKey || settings.apiKeyFor(provider).isNotBlank()
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectProvider(provider) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("provider_chip_${provider.id}"),
                            label = {
                                Text(
                                    text = provider.shortName,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                hasKey && selected -> EmeraldReady
                                                hasKey -> EmeraldReady.copy(alpha = 0.7f)
                                                else -> MaterialTheme.colorScheme.outline
                                            }
                                        )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            // Convert CTA Button
            Button(
                onClick = onConvert,
                enabled = !isConverting && rawInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("convert_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                if (isConverting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.action_converting),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_convert),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            // Progress Indicator Card
            AnimatedVisibility(visible = conversionState is ConversionState.InProgress) {
                val state = conversionState as? ConversionState.InProgress
                if (state != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = state.stepLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                state.progressPercent?.let {
                                    Text(
                                        text = "$it%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (state.progressPercent != null) {
                                LinearProgressIndicator(
                                    progress = { state.progressPercent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }
                }
            }

            // Error Card
            AnimatedVisibility(visible = conversionState is ConversionState.Error) {
                val err = conversionState as? ConversionState.Error
                if (err != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = err.message,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                if (!err.hint.isNullOrBlank()) {
                                    Text(
                                        text = err.hint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Converted Result Card
            AnimatedVisibility(
                visible = latestResult != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                latestResult?.let { result ->
                    val files = decodeFiles(result)
                    ConvertedResultCard(
                        entity = result,
                        files = files,
                        preferStremio = settings.preferStremioApp,
                        onToggleFavorite = { onToggleFavorite(result) },
                        onOpenDetail = { onOpenDetail(result) },
                        onShowMessage = onShowMessage
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HeroBannerCard(isStremioInstalled: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_converter_hero),
            contentDescription = stringResource(R.string.cd_hero_art),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xEC0A0D14),
                        0.58f to Color(0xCC0A0D14),
                        1f to Color(0x280A0D14)
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = CyanPulse.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = stringResource(R.string.hero_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyanPulse,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (isStremioInstalled) {
                    Surface(
                        shape = CircleShape,
                        color = EmeraldReady.copy(alpha = 0.18f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldReady,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Stremio OK",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldReady
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(0.76f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.hero_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFF3F7FE),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.hero_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC0CCE3),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ParsedPreviewCard(parsed: ParsedTorrent) {
    val kindLabel = when (parsed.kind) {
        SourceKind.MAGNET -> "MAGNET"
        SourceKind.TORRENT_FILE -> ".TORRENT"
        SourceKind.INFO_HASH -> "INFOHASH"
        SourceKind.DIRECT_URL -> "URL DIRECTA"
        SourceKind.TORRENT_URL -> "URL .TORRENT"
        SourceKind.UNKNOWN -> "FUENTE"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Movie,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Análisis instantáneo",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                SpecBadge(text = kindLabel, accent = VioletStream)
            }

            Text(
                text = parsed.metadata.cleanTitle.ifBlank { parsed.displayName },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            QualityBadgeRow(
                qualityBadges = parsed.metadata.qualityBadges,
                languageBadges = parsed.metadata.languages
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (parsed.infoHash.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = parsed.infoHash.take(12) + "…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (parsed.totalSizeBytes > 0L) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = TorrentParser.formatBytes(parsed.totalSizeBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (parsed.trackers.isNotEmpty()) {
                    Text(
                        text = "${parsed.trackers.size} trackers",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (parsed.files.isNotEmpty()) {
                    Text(
                        text = "${parsed.videoFilesCount} video(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun ConvertedResultCard(
    entity: ConvertedLinkEntity,
    files: List<StreamFileItem>,
    preferStremio: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenDetail: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val qualityList = entity.qualityBadges()
    val langList = entity.languageBadges()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("converted_result_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            width = 1.25.dp,
            color = if (entity.isHttpsDirect) EmeraldReady.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = entity.status,
                    isHttpsDirect = entity.isHttpsDirect
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("result_favorite_button")
                ) {
                    Icon(
                        imageVector = if (entity.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_favorite),
                        tint = if (entity.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (entity.totalSizeBytes > 0L || entity.fileCount > 0) {
                    Text(
                        text = buildString {
                            append(entity.providerLabel)
                            if (entity.totalSizeBytes > 0L) {
                                append(" · ")
                                append(TorrentParser.formatBytes(entity.totalSizeBytes))
                            }
                            if (entity.fileCount > 1) {
                                append(" · ${entity.fileCount} archivos")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            QualityBadgeRow(
                qualityBadges = qualityList,
                languageBadges = langList
            )

            MonoUrlBox(
                label = if (entity.isHttpsDirect) "ENLACE DIRECTO HTTPS" else "ENLACE MAGNET / STREMIO",
                value = entity.directUrl,
                onCopy = {
                    StremioLauncher.copyToClipboard(context, entity.title, entity.directUrl)
                    onShowMessage(context.getString(R.string.msg_copied))
                }
            )

            StremioLaunchButton(
                onClick = {
                    val ok = StremioLauncher.openInStremio(
                        context = context,
                        streamUrl = entity.directUrl,
                        title = entity.title,
                        preferStremio = preferStremio,
                        isDirectHttp = entity.isHttpsDirect
                    )
                    if (!ok) {
                        onShowMessage(context.getString(R.string.msg_no_player))
                    }
                }
            )

            QuickExportActionRow(
                onCopyUrl = {
                    StremioLauncher.copyToClipboard(context, entity.title, entity.directUrl)
                    onShowMessage(context.getString(R.string.msg_copied))
                },
                onCopyJson = {
                    val json = StremioLauncher.buildStremioStreamJson(
                        title = entity.title,
                        providerLabel = entity.providerLabel,
                        infoHash = entity.infoHash,
                        directUrl = entity.directUrl,
                        qualityBadges = qualityList,
                        files = files
                    )
                    StremioLauncher.copyToClipboard(context, "${entity.title} JSON", json)
                    onShowMessage(context.getString(R.string.msg_json_copied))
                },
                onCopyM3u = {
                    val m3u = StremioLauncher.buildM3uPlaylist(
                        title = entity.title,
                        directUrl = entity.directUrl,
                        files = files
                    )
                    StremioLauncher.copyToClipboard(context, "${entity.title} M3U", m3u)
                    onShowMessage(context.getString(R.string.msg_m3u_copied))
                },
                onShare = {
                    StremioLauncher.shareText(context, entity.title, entity.directUrl)
                },
                onExternalPlayer = {
                    val ok = StremioLauncher.openInExternalPlayer(
                        context = context,
                        streamUrl = entity.directUrl,
                        title = entity.title,
                        isDirectHttp = entity.isHttpsDirect
                    )
                    if (!ok) {
                        onShowMessage(context.getString(R.string.msg_no_player))
                    }
                }
            )

            if (files.size > 1) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Archivos detectados (${files.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                files.take(3).forEach { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (file.directUrl.isNotBlank()) Icons.Rounded.CloudDone else Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = if (file.directUrl.isNotBlank()) EmeraldReady else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.name.substringAfterLast('/'),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = TorrentParser.formatBytes(file.sizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (file.directUrl.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    StremioLauncher.openInStremio(
                                        context,
                                        file.directUrl,
                                        file.name,
                                        preferStremio,
                                        true
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.action_open_stremio),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    StremioLauncher.copyToClipboard(context, file.name, file.name)
                                    onShowMessage("Nombre de archivo copiado")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                if (files.size > 3) {
                    TextButton(
                        onClick = onOpenDetail,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Ver todos (${files.size}) y JSON")
                    }
                }
            }
        }
    }
}
