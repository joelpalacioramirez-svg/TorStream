package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ConvertedLinkEntity
import com.example.data.model.StreamFileItem
import com.example.domain.StremioLauncher
import com.example.domain.TorrentParser
import com.example.ui.components.MonoUrlBox
import com.example.ui.components.QualityBadgeRow
import com.example.ui.components.QuickExportActionRow
import com.example.ui.components.StatusPill
import com.example.ui.components.StremioLaunchButton
import com.example.ui.components.languageBadges
import com.example.ui.components.qualityBadges
import com.example.ui.components.trackers
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamDetailSheet(
    entity: ConvertedLinkEntity,
    files: List<StreamFileItem>,
    preferStremio: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showJson by remember { mutableStateOf(false) }

    val qualityList = entity.qualityBadges()
    val langList = entity.languageBadges()
    val trackerList = entity.trackers()

    val stremioJson = remember(entity, files) {
        StremioLauncher.buildStremioStreamJson(
            title = entity.title,
            providerLabel = entity.providerLabel,
            infoHash = entity.infoHash,
            directUrl = entity.directUrl,
            qualityBadges = qualityList,
            files = files
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(label = entity.status, isHttpsDirect = entity.isHttpsDirect)
                Row {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (entity.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = if (entity.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (entity.originalName != entity.title) {
                    Text(
                        text = entity.originalName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            QualityBadgeRow(
                qualityBadges = qualityList,
                languageBadges = langList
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
                    if (!ok) onShowMessage(context.getString(R.string.msg_no_player))
                }
            )

            MonoUrlBox(
                label = if (entity.isHttpsDirect) "ENLACE DIRECTO HTTPS" else "ENLACE REPRODUCIBLE",
                value = entity.directUrl,
                onCopy = {
                    StremioLauncher.copyToClipboard(context, entity.title, entity.directUrl)
                    onShowMessage(context.getString(R.string.msg_copied))
                }
            )

            if (entity.infoHash.isNotBlank()) {
                MonoUrlBox(
                    label = "INFOHASH SHA-1",
                    value = entity.infoHash,
                    onCopy = {
                        StremioLauncher.copyToClipboard(context, "InfoHash", entity.infoHash)
                        onShowMessage("InfoHash copiado")
                    }
                )
            }

            if (entity.stremioDeepLink.isNotBlank() && entity.stremioDeepLink != entity.directUrl) {
                MonoUrlBox(
                    label = "DEEP LINK STREMIO",
                    value = entity.stremioDeepLink,
                    onCopy = {
                        StremioLauncher.copyToClipboard(context, "Stremio Link", entity.stremioDeepLink)
                        onShowMessage("Deep link Stremio copiado")
                    }
                )
            }

            QuickExportActionRow(
                onCopyUrl = {
                    StremioLauncher.copyToClipboard(context, entity.title, entity.directUrl)
                    onShowMessage(context.getString(R.string.msg_copied))
                },
                onCopyJson = {
                    StremioLauncher.copyToClipboard(context, "${entity.title} JSON", stremioJson)
                    onShowMessage(context.getString(R.string.msg_json_copied))
                },
                onCopyM3u = {
                    val m3u = StremioLauncher.buildM3uPlaylist(entity.title, entity.directUrl, files)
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
                    if (!ok) onShowMessage(context.getString(R.string.msg_no_player))
                }
            )

            // Expandable Stremio JSON Preview
            OutlinedButton(
                onClick = { showJson = !showJson },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (showJson) "Ocultar JSON de addon Stremio" else "Ver JSON de addon Stremio")
            }

            if (showJson) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = stremioJson,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Files List
            if (files.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Archivos incluidos (${files.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                files.forEach { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.name.substringAfterLast('/'),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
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
                                    StremioLauncher.copyToClipboard(context, file.name, file.directUrl)
                                    onShowMessage(context.getString(R.string.msg_copied))
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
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
                        }
                    }
                }
            }

            if (trackerList.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Trackers (${trackerList.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = trackerList.joinToString("\n"),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Cerrar")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
