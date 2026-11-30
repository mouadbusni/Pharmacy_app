package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.model.LiveAppConfig
import com.example.data.update.AppUpdateInfo
import com.example.data.update.AppUpdateState
import com.example.data.update.GitHubReleaseChecker
import com.example.data.update.UpdatePreferencesStore
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MintSoft
import com.example.ui.theme.MintTeal
import com.example.ui.theme.NeutralBackground
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDutyAmber
import com.example.ui.theme.StatusDutyBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun AppUpdatesDialog(
    configuredRepo: String,
    repoInput: String,
    repoValidationError: Boolean,
    updateState: AppUpdateState,
    liveAppConfig: LiveAppConfig? = null,
    isSyncingCatalog: Boolean = false,
    lastSyncTimestampMillis: Long? = null,
    onSyncLiveCatalog: () -> Unit = {},
    onRepoInputChange: (String) -> Unit,
    onSetRepoValidationError: (Boolean) -> Unit,
    onSaveRepoAndCheck: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (AppUpdateInfo) -> Unit,
    onOpenInstallSettings: () -> Unit = {},
    onRetryInstall: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var showDevFallback by rememberSaveable {
        mutableStateOf(
            updateState is AppUpdateState.NoReleasesYet ||
                updateState is AppUpdateState.Checking
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = PureWhite,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.appUpdatesDialogTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .testTag("app_updates_dialog"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                // Tier 1: Instant Live Firestore Catalog & Stock Sync (no APK download needed)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MintSoft,
                    border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudSync,
                                    contentDescription = null,
                                    tint = ForestGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = strings.liveSyncTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ForestGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PureWhite
                            ) {
                                Text(
                                    text = "${strings.catalogVersionLabel} v${liveAppConfig?.catalogVersion ?: 1L}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ForestGreen,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        val syncStatusText = if (lastSyncTimestampMillis != null) {
                            val formattedTime = SimpleDateFormat("HH:mm:ss", Locale.US)
                                .format(Date(lastSyncTimestampMillis))
                            "${strings.liveSyncSuccessMessage} ($formattedTime)"
                        } else {
                            strings.liveSyncIdleSummary
                        }
                        Text(
                            text = syncStatusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Button(
                            onClick = onSyncLiveCatalog,
                            enabled = !isSyncingCatalog,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("updates_live_sync_button")
                        ) {
                            if (isSyncingCatalog) {
                                CircularProgressIndicator(
                                    color = PureWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.CloudSync,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.liveSyncNowAction,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Tier 2: App Version & Direct One-Tap In-App APK Update
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NeutralBackground,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    imageVector = Icons.Filled.SystemUpdate,
                                    contentDescription = null,
                                    tint = ForestGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.currentVersionLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelLarge,
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        UpdateStatusSection(
                            updateState = updateState,
                            onDownloadUpdate = onDownloadUpdate,
                            onOpenInstallSettings = onOpenInstallSettings,
                            onRetryInstall = onRetryInstall
                        )
                    }
                }

                // Collapsible Developer Diagnostics (GitHub Release Slug & CI Workflow Fallback)
                Surface(
                    onClick = { showDevFallback = !showDevFallback },
                    shape = RoundedCornerShape(50),
                    color = NeutralBackground,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("updates_dev_diagnostics_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.developerDiagnosticsTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = if (showDevFallback) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = strings.developerDiagnosticsTitle,
                            tint = ForestGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (showDevFallback) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.githubRepoHelper,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        OutlinedTextField(
                            value = repoInput,
                            onValueChange = {
                                onRepoInputChange(it)
                                onSetRepoValidationError(false)
                            },
                            label = { Text(strings.githubRepoLabel) },
                            placeholder = { Text(strings.githubRepoPlaceholder) },
                            isError = repoValidationError,
                            supportingText = if (repoValidationError) {
                                { Text(strings.invalidRepoFormat) }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ForestGreen,
                                unfocusedBorderColor = BorderSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("updates_repo_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (UpdatePreferencesStore.isValidRepoSlug(repoInput)) {
                                        onSetRepoValidationError(false)
                                        onSaveRepoAndCheck(repoInput)
                                    } else {
                                        onSetRepoValidationError(true)
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("updates_save_check_button")
                            ) {
                                Text(strings.saveAndCheck, color = PureWhite)
                            }
                            if (configuredRepo.isNotBlank()) {
                                OutlinedButton(
                                    onClick = onCheckUpdates,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, ForestGreen),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("updates_check_now_button")
                                ) {
                                    Text(strings.checkNow, color = ForestGreen)
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(
                                    ClipData.newPlainText(
                                        "GitHub Release APK Workflow",
                                        GitHubReleaseChecker.GITHUB_WORKFLOW_TEMPLATE
                                    )
                                )
                                Toast.makeText(context, strings.workflowCopiedToast, Toast.LENGTH_LONG).show()
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("updates_copy_workflow_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.copyWorkflowYaml, color = ForestGreen)
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NeutralBackground,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = strings.signingNoteTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.signingNoteBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.close, color = ForestGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateStatusSection(
    updateState: AppUpdateState,
    onDownloadUpdate: (AppUpdateInfo) -> Unit,
    onOpenInstallSettings: () -> Unit,
    onRetryInstall: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    when (updateState) {
        AppUpdateState.Checking -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = ForestGreen,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.checkingUpdates,
                    style = MaterialTheme.typography.bodySmall,
                    color = ForestGreen
                )
            }
        }
        is AppUpdateState.UpToDate -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = ForestGreen,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${strings.upToDateMessage} (${updateState.currentVersion})",
                    style = MaterialTheme.typography.bodySmall,
                    color = ForestGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        is AppUpdateState.Downloading -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${strings.downloadingApkLabel} (${updateState.progressPercent}%)",
                    style = MaterialTheme.typography.labelLarge,
                    color = ForestGreen,
                    fontWeight = FontWeight.Bold
                )
                LinearProgressIndicator(
                    progress = { (updateState.progressPercent / 100f).coerceIn(0f, 1f) },
                    color = MintTeal,
                    trackColor = MintSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }
        }
        is AppUpdateState.ReadyToInstall -> {
            Button(
                onClick = onRetryInstall,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("updates_install_ready_btn")
            ) {
                Text(
                    text = strings.installUpdateAction,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        is AppUpdateState.InstallPermissionRequired -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = StatusDutyBg,
                border = BorderStroke(1.dp, StatusDutyAmber.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.unknownSourcesHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenInstallSettings,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, ForestGreen),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.allowUnknownSourcesAction, color = ForestGreen)
                        }
                        Button(
                            onClick = onRetryInstall,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.installUpdateAction, color = PureWhite)
                        }
                    }
                }
            }
        }
        is AppUpdateState.NoReleasesYet -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MintSoft,
                border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("updates_no_releases_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.noReleasesYetTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = ForestGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.noReleasesYetBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Button(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText(
                                    "GitHub Release APK Workflow",
                                    GitHubReleaseChecker.GITHUB_WORKFLOW_TEMPLATE
                                )
                            )
                            Toast.makeText(context, strings.workflowCopiedToast, Toast.LENGTH_LONG).show()
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(GitHubReleaseChecker.newWorkflowUrl(updateState.repoSlug))
                            )
                            runCatching { context.startActivity(intent) }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("updates_create_workflow_button")
                    ) {
                        Text(
                            text = strings.copyAndOpenWorkflow,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(GitHubReleaseChecker.pullRequestsUrl(updateState.repoSlug))
                            )
                            runCatching { context.startActivity(intent) }
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, ForestGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("updates_open_prs_button")
                    ) {
                        Text(
                            text = strings.openPullRequests,
                            color = ForestGreen
                        )
                    }
                }
            }
        }
        is AppUpdateState.UpdateAvailable -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MintSoft,
                border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${strings.updateFoundMessage} ${updateState.info.tagName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = ForestGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = { onDownloadUpdate(updateState.info) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("updates_dialog_download_btn")
                    ) {
                        Text(
                            text = strings.updateNowAction,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        is AppUpdateState.Error -> {
            Text(
                text = updateState.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        AppUpdateState.Idle -> Unit
    }
}
