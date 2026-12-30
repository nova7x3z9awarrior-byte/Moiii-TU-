package io.github.aedev.flow.ui.components.shared.quickactions

import android.content.ClipData
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlaylistRemove
import androidx.compose.material.icons.outlined.QueuePlayNext
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aedev.flow.R
import io.github.aedev.flow.data.localmedia.LocalMediaIds
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.ui.components.layout.navigation.LocalMediaNavigator
import io.github.aedev.flow.ui.components.profiles.OtherProfilesPage
import io.github.aedev.flow.ui.components.profiles.sharedProfileSwitchViewModel
import io.github.aedev.flow.ui.components.shared.FlowNavRow
import io.github.aedev.flow.ui.components.shared.LocalYouTubeFramesOnly
import io.github.aedev.flow.ui.components.shared.SaveVideoSheet
import io.github.aedev.flow.ui.components.shared.card.isWatchedProgress
import io.github.aedev.flow.ui.components.shared.card.rememberCardTitle
import io.github.aedev.flow.ui.components.shared.card.rememberCollaboratorChannelDisplayName
import io.github.aedev.flow.ui.components.shared.card.rememberCollaboratorItems
import io.github.aedev.flow.ui.components.shared.card.rememberWatchProgress
import io.github.aedev.flow.ui.components.shared.collaboratorRows
import io.github.aedev.flow.ui.components.shared.rememberVideoShareAction
import io.github.aedev.flow.utils.youtubeShortsUrl
import io.github.aedev.flow.utils.youtubeWatchUrl
import kotlinx.coroutines.launch

private enum class VideoMenuPage { Actions, Details, Collaborators, BlockChannel, OtherProfiles, Save, ReportAi }

private val PopupCornerRadius = 16.dp
private val PopupElevation = 12.dp
private val PopupMinWidth = 248.dp
private val PopupMaxWidth = 304.dp
private val PopupRowMinHeight = 48.dp
private val PopupIconSize = 22.dp

/**
 * A video's menu rendered as a compact floating popup card on its main [VideoMenuPage.Actions] page,
 * while sub-pages (Details, Collaborators, BlockChannel, OtherProfiles, ReportAi) open cleanly in a sheet.
 */
@Composable
fun VideoQuickActionsBottomSheet(
    video: Video,
    onDismiss: () -> Unit,
    title: String = rememberCardTitle(video),
    thumbnailUrl: String = video.thumbnailUrl,
    youTubeFrames: Boolean = LocalYouTubeFramesOnly.current && !video.isShort,
    showChannel: Boolean = true,
    whyShown: String? = null,
    onRemoveFromCollection: (() -> Unit)? = null,
    removeFromCollectionLabel: String? = null,
    removeFromCollectionIcon: ImageVector = Icons.Outlined.PlaylistRemove,
    onPlayNow: (() -> Unit)? = null,
    onMoveToTop: (() -> Unit)? = null,
    onMoveToBottom: (() -> Unit)? = null,
    viewModel: QuickActionsViewModel = sharedQuickActionsViewModel(),
) {
    var page by rememberSaveable(video.id) { mutableStateOf(VideoMenuPage.Actions) }
    val collaborators = rememberCollaboratorItems(video)
    val profileSwitch = sharedProfileSwitchViewModel()
    val profileState by profileSwitch.state.collectAsStateWithLifecycle()
    val otherProfiles = profileState?.profiles.orEmpty().filterNot { it.id == profileSwitch.runningId }
    val toActions = { page = VideoMenuPage.Actions }

    if (page == VideoMenuPage.Save) {
        SaveVideoSheet(video = video, onDismiss = onDismiss)
        return
    }

    if (page == VideoMenuPage.Actions) {
        VideoQuickActionsPopupDialog(
            video = video,
            title = title,
            collaborators = collaborators,
            showChannel = showChannel,
            otherProfilesAvailable = otherProfiles.isNotEmpty() && !LocalMediaIds.isLocal(video.id),
            onRemoveFromCollection = onRemoveFromCollection,
            removeFromCollectionLabel = removeFromCollectionLabel,
            removeFromCollectionIcon = removeFromCollectionIcon,
            onPlayNow = onPlayNow,
            onMoveToTop = onMoveToTop,
            onMoveToBottom = onMoveToBottom,
            onSave = { page = VideoMenuPage.Save },
            onOpenCollaborators = { page = VideoMenuPage.Collaborators },
            onPickChannelToBlock =
                { page = VideoMenuPage.BlockChannel }.takeIf { collaborators.count { it.channelId.isNotBlank() } > 1 },
            onReportAi = { page = VideoMenuPage.ReportAi },
            onOpenOtherProfiles = { page = VideoMenuPage.OtherProfiles },
            onOpenDetails = { page = VideoMenuPage.Details },
            onDismiss = onDismiss,
            viewModel = viewModel,
        )
        return
    }

    QuickActionsSheet(
        onDismiss = onDismiss,
        page = page,
        onBack = toActions,
    ) { sheet ->
        val close = sheet::close
        when (page) {
            VideoMenuPage.Details -> {
                QuickActionsPageHeader(title = stringResource(R.string.details_metadata), onBack = toActions, onClose = close)
                MediaDetailsPage(subject = video.toDetailsSubject(rememberCardTitle(video), whyShown))
            }

            VideoMenuPage.ReportAi -> {
                AiReportPage(video = video, viewModel = viewModel, onBack = toActions, onClose = close)
            }

            VideoMenuPage.Collaborators -> {
                QuickActionsPageHeader(title = stringResource(R.string.collaborators), onBack = toActions, onClose = close)
                QuickActionsGroup(title = null, rows = collaboratorRows(collaborators, onOpened = close, viewModel = viewModel))
            }

            VideoMenuPage.BlockChannel -> {
                QuickActionsPageHeader(title = stringResource(R.string.dont_show_which_channel), onBack = toActions, onClose = close)
                QuickActionsGroup(title = null, rows = blockChannelRows(video, collaborators, viewModel, close))
            }

            VideoMenuPage.OtherProfiles -> {
                val savedIn by profileSwitch.savedIn.collectAsStateWithLifecycle()
                LaunchedEffect(video.id) { profileSwitch.loadSavedIn(video.id) }
                OtherProfilesPage(
                    profiles = otherProfiles,
                    savedIn = savedIn,
                    onToggleWatchLater = { profile -> profileSwitch.toggleWatchLater(profile.id, video) },
                    onPlay = { profile ->
                        close()
                        profileSwitch.switchTo(profile.id, if (video.isShort) youtubeShortsUrl(video.id) else youtubeWatchUrl(video.id))
                    },
                    onBack = toActions,
                    onClose = close,
                )
            }

            else -> Unit
        }
    }
}

@Composable
private fun VideoQuickActionsPopupDialog(
    video: Video,
    title: String,
    collaborators: List<io.github.aedev.flow.data.model.VideoCollaborator>,
    showChannel: Boolean,
    otherProfilesAvailable: Boolean,
    onRemoveFromCollection: (() -> Unit)?,
    removeFromCollectionLabel: String?,
    removeFromCollectionIcon: ImageVector,
    onPlayNow: (() -> Unit)?,
    onMoveToTop: (() -> Unit)?,
    onMoveToBottom: (() -> Unit)?,
    onSave: () -> Unit,
    onOpenCollaborators: () -> Unit,
    onPickChannelToBlock: (() -> Unit)?,
    onReportAi: () -> Unit,
    onOpenOtherProfiles: () -> Unit,
    onOpenDetails: () -> Unit,
    onDismiss: () -> Unit,
    viewModel: QuickActionsViewModel,
) {
    val watchLaterIds by viewModel.watchLaterIds.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedVideoIds.collectAsStateWithLifecycle()
    val reportAi by viewModel.aiReportEnabled.collectAsStateWithLifecycle()
    val isInWatchLater = video.id in watchLaterIds
    val isDownloaded = video.id in downloadedIds
    val isWatched = isWatchedProgress(rememberWatchProgress(video.id))
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val share = rememberVideoShareAction()
    val navigator = LocalMediaNavigator.current
    val channelLabel = rememberCollaboratorChannelDisplayName(video.channelName, collaborators)
    val isCollaboration = collaborators.size > 1
    val scrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(PopupCornerRadius),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = PopupElevation,
            modifier =
                Modifier
                    .padding(horizontal = 24.dp, vertical = 32.dp)
                    .widthIn(min = PopupMinWidth, max = PopupMaxWidth)
                    .testTag("video_quick_actions_popup"),
        ) {
            Column(
                modifier =
                    Modifier
                        .verticalScroll(scrollState)
                        .padding(vertical = 8.dp),
            ) {
                if (onPlayNow != null) {
                    CompactPopupRow(
                        icon = Icons.Outlined.PlayArrow,
                        label = stringResource(R.string.shared_link_play_now),
                        testTag = "popup_play_now",
                        onClick = {
                            onPlayNow()
                            onDismiss()
                        },
                    )
                }
                if (!video.isShort) {
                    CompactPopupRow(
                        icon = Icons.Outlined.QueuePlayNext,
                        label = stringResource(R.string.play_next_video),
                        testTag = "popup_play_next",
                        onClick = {
                            viewModel.playVideoNext(video)
                            onDismiss()
                        },
                    )
                    CompactPopupRow(
                        icon = Icons.AutoMirrored.Outlined.PlaylistPlay,
                        label = stringResource(R.string.add_video_to_queue),
                        testTag = "popup_add_to_queue",
                        onClick = {
                            viewModel.addVideoToQueue(video)
                            onDismiss()
                        },
                    )
                }
                CompactPopupRow(
                    icon = if (isInWatchLater) Icons.Filled.WatchLater else Icons.Outlined.WatchLater,
                    label = stringResource(if (isInWatchLater) R.string.remove_from_watch_later else R.string.watch_later),
                    testTag = "popup_watch_later",
                    onClick = {
                        viewModel.toggleWatchLater(video)
                        onDismiss()
                    },
                )
                CompactPopupRow(
                    icon = Icons.AutoMirrored.Outlined.PlaylistAdd,
                    label = stringResource(R.string.save),
                    testTag = "popup_save_playlist",
                    onClick = onSave,
                )
                CompactPopupRow(
                    icon = if (isDownloaded) Icons.Filled.DownloadDone else Icons.Outlined.Download,
                    label = stringResource(if (isDownloaded) R.string.downloaded else R.string.download),
                    testTag = "popup_download",
                    onClick = {
                        if (!isDownloaded) {
                            viewModel.requestDownload(video)
                        }
                        onDismiss()
                    },
                )
                CompactPopupRow(
                    icon = Icons.Outlined.Share,
                    label = stringResource(R.string.share),
                    testTag = "popup_share",
                    onClick = {
                        share(video.id, title, video.isShort)
                        onDismiss()
                    },
                )
                CompactPopupRow(
                    icon = Icons.Outlined.ContentCopy,
                    label = stringResource(R.string.copy_video_link),
                    testTag = "popup_copy_link",
                    onClick = {
                        scope.launch {
                            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(title, youtubeWatchUrl(video.id))))
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) viewModel.announce(R.string.link_copied)
                            onDismiss()
                        }
                    },
                )
                CompactPopupRow(
                    icon = if (isWatched) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    label = stringResource(if (isWatched) R.string.mark_as_unwatched else R.string.mark_as_watched),
                    testTag = "popup_mark_watched",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.ToggleOn)
                        if (isWatched) viewModel.markAsUnwatched(video) else viewModel.markAsWatched(video)
                        onDismiss()
                    },
                )
                if (showChannel && video.channelId.isNotBlank()) {
                    CompactPopupRow(
                        icon = Icons.Outlined.AccountCircle,
                        label = channelLabel.ifBlank { stringResource(R.string.section_channel) },
                        testTag = "popup_channel",
                        onClick = {
                            if (isCollaboration) {
                                onOpenCollaborators()
                            } else {
                                navigator.openChannel(video.channelId)
                                onDismiss()
                            }
                        },
                    )
                }
                CompactPopupRow(
                    icon = Icons.Outlined.ThumbUp,
                    label = stringResource(R.string.i_like_this),
                    testTag = "popup_interested",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        viewModel.markAsInteresting(video)
                        onDismiss()
                    },
                )
                CompactPopupRow(
                    icon = Icons.Outlined.ThumbDown,
                    label = stringResource(R.string.not_interested),
                    testTag = "popup_not_interested",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.Reject)
                        viewModel.markNotInterested(video)
                        onDismiss()
                    },
                )
                CompactPopupRow(
                    icon = Icons.Outlined.Timelapse,
                    label = stringResource(R.string.mark_as_repetitive),
                    testTag = "popup_repetitive",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        viewModel.markRepetitive(video)
                        onDismiss()
                    },
                )
                CompactPopupRow(
                    icon = Icons.Outlined.Block,
                    label = stringResource(R.string.dont_show_channel),
                    destructive = true,
                    testTag = "popup_block_channel",
                    onClick = {
                        if (onPickChannelToBlock != null) {
                            onPickChannelToBlock()
                        } else {
                            viewModel.blockChannel(video)
                            onDismiss()
                        }
                    },
                )
                if (reportAi && video.channelId.isNotBlank()) {
                    CompactPopupRow(
                        icon = Icons.Outlined.Flag,
                        label = stringResource(R.string.ai_report_action),
                        testTag = "popup_report_ai",
                        onClick = onReportAi,
                    )
                }
                if (otherProfilesAvailable) {
                    CompactPopupRow(
                        icon = Icons.Outlined.SwitchAccount,
                        label = stringResource(R.string.profiles_open_in_another),
                        testTag = "popup_other_profiles",
                        onClick = onOpenOtherProfiles,
                    )
                }
                CompactPopupRow(
                    icon = Icons.Outlined.Info,
                    label = stringResource(R.string.details_metadata),
                    testTag = "popup_details",
                    onClick = onOpenDetails,
                )
                if (onMoveToTop != null) {
                    CompactPopupRow(
                        icon = Icons.Outlined.VerticalAlignTop,
                        label = stringResource(R.string.playlist_move_to_top),
                        testTag = "popup_move_top",
                        onClick = {
                            onMoveToTop()
                            onDismiss()
                        },
                    )
                }
                if (onMoveToBottom != null) {
                    CompactPopupRow(
                        icon = Icons.Outlined.VerticalAlignBottom,
                        label = stringResource(R.string.playlist_move_to_bottom),
                        testTag = "popup_move_bottom",
                        onClick = {
                            onMoveToBottom()
                            onDismiss()
                        },
                    )
                }
                if (onRemoveFromCollection != null && removeFromCollectionLabel != null) {
                    CompactPopupRow(
                        icon = removeFromCollectionIcon,
                        label = removeFromCollectionLabel,
                        destructive = true,
                        testTag = "popup_remove_collection",
                        onClick = {
                            onRemoveFromCollection()
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPopupRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    destructive: Boolean = false,
) {
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = PopupRowMinHeight)
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(PopupIconSize),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A row that runs an action and closes the menu, so it carries no chevron. */
internal fun actionRow(
    key: String,
    icon: ImageVector,
    title: String,
    supporting: String? = null,
    destructive: Boolean = false,
    onClick: () -> Unit,
): QuickActionRow =
    QuickActionRow(key) { shape ->
        FlowNavRow(
            title = title,
            supportingText = supporting,
            leadingIcon = icon,
            onClick = onClick,
            showChevron = false,
            destructive = destructive,
            shape = shape,
        )
    }

private fun Video.toDetailsSubject(
    displayTitle: String,
    whyShown: String?,
) = MediaDetailsSubject(
    videoId = id,
    title = displayTitle,
    author = channelName,
    channelId = channelId,
    viewCount = viewCount,
    likeCount = likeCount,
    uploadDate = uploadDate,
    timestamp = timestamp,
    timestampIsExact = timestampIsExact,
    durationSeconds = duration,
    whyShown = whyShown,
    showDataUse = true,
)
