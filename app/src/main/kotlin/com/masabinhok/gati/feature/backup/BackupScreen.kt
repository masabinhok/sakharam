package com.masabinhok.gati.feature.backup

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.masabinhok.gati.R
import com.masabinhok.gati.core.data.backup.BackupManager
import com.masabinhok.gati.core.data.backup.BackupWorker
import com.masabinhok.gati.core.data.backup.DriveBackup
import com.masabinhok.gati.core.data.backup.NotABackupException
import com.masabinhok.gati.core.data.backup.SecretStore
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.RowDivider
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class BackupViewModel @Inject constructor(
    @ApplicationContext private val context: android.content.Context,
    private val backups: BackupManager,
    private val drive: DriveBackup,
    private val secrets: SecretStore,
) : ViewModel() {
    /** Result codes shown as messages. */
    enum class Msg { EXPORTED, RESTORED, WRONG_PASS, NOT_BACKUP, DRIVE_OK, DRIVE_NOT_CONFIGURED, DRIVE_FAILED, NO_DRIVE_BACKUP, PASS_SAVED }

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val _msg = MutableStateFlow<Msg?>(null)
    val message: StateFlow<Msg?> = _msg.asStateFlow()
    private val _auto = MutableStateFlow(secrets.hasPassphrase())
    val auto: StateFlow<Boolean> = _auto.asStateFlow()
    val hasPassphrase get() = secrets.hasPassphrase()

    /** A pending Google sign-in screen to show, if Drive needs your consent. */
    val consent = MutableStateFlow<android.app.PendingIntent?>(null)

    private fun run(block: suspend () -> Msg?) = viewModelScope.launch {
        _busy.value = true
        _msg.value = runCatching { block() }.getOrElse { e -> if (e is NotABackupException) Msg.NOT_BACKUP else Msg.WRONG_PASS }
        _busy.value = false
    }

    fun savePassphrase(pass: String) { secrets.savePassphrase(pass.toCharArray()); _msg.value = Msg.PASS_SAVED }

    fun export(uri: Uri, pass: String) = run {
        context.contentResolver.openOutputStream(uri)?.use { backups.export(it, pass.toCharArray()) }
        Msg.EXPORTED
    }

    fun restore(uri: Uri, pass: String) = run {
        context.contentResolver.openInputStream(uri)?.use { backups.restore(it, pass.toCharArray()) }
        backups.restartApp()
        Msg.RESTORED
    }

    fun connectDrive() = run {
        when (val a = drive.access()) {
            DriveBackup.Access.NotConfigured -> Msg.DRIVE_NOT_CONFIGURED
            is DriveBackup.Access.NeedsConsent -> { consent.value = a.intent; null }
            DriveBackup.Access.Ready -> Msg.DRIVE_OK
        }
    }

    fun driveNow() = run {
        val pass = secrets.passphrase() ?: return@run Msg.WRONG_PASS
        when (drive.upload(pass)) { null -> Msg.DRIVE_OK; "not_configured" -> Msg.DRIVE_NOT_CONFIGURED; "needs_signin" -> { connectDrive(); null }; else -> Msg.DRIVE_FAILED }
    }

    fun restoreFromDrive() = run {
        val pass = secrets.passphrase() ?: return@run Msg.WRONG_PASS
        val file = drive.downloadLatest() ?: return@run Msg.NO_DRIVE_BACKUP
        file.inputStream().use { backups.restore(it, pass) }
        file.delete()
        backups.restartApp()
        Msg.RESTORED
    }

    fun setAuto(on: Boolean) {
        _auto.value = on
        if (on) BackupWorker.schedule(context) else BackupWorker.cancel(context)
    }
}

/** Me → Backup: encrypted backup to a file or Google Drive, and restore. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(onBack: () -> Unit, viewModel: BackupViewModel = hiltViewModel()) {
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val msg by viewModel.message.collectAsStateWithLifecycle()
    val auto by viewModel.auto.collectAsStateWithLifecycle()
    val consent by viewModel.consent.collectAsStateWithLifecycle()
    // What to do after asking for the passphrase: "export", "restore" or "save".
    var ask by rememberSaveable { mutableStateOf<String?>(null) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    val createFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) { pickedUri = uri; ask = "export" }
    }
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { pickedUri = uri; ask = "restore" }
    }
    val consentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        viewModel.consent.value = null
        if (r.resultCode == Activity.RESULT_OK) viewModel.driveNow()
    }
    consent?.let { pi -> androidx.compose.runtime.LaunchedEffect(pi) { consentLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build()) } }

    GatiScaffold(title = stringResource(R.string.backup_title), subtitle = stringResource(R.string.backup_subtitle), onBack = onBack) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GatiCard(color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(stringResource(R.string.backup_explain), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            if (busy) item { CircularProgressIndicator() }
            msg?.let { m ->
                item {
                    Text(
                        stringResource(m.text()),
                        color = if (m in setOf(BackupViewModel.Msg.EXPORTED, BackupViewModel.Msg.DRIVE_OK, BackupViewModel.Msg.PASS_SAVED, BackupViewModel.Msg.RESTORED)) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            item {
                SectionHeader(stringResource(R.string.backup_file))
                RowGroup {
                    ListRow(stringResource(R.string.backup_export), value = stringResource(R.string.backup_export_hint), icon = Icons.Rounded.FileDownload, onClick = { createFile.launch("gati-${LocalDate.now()}.gatibk") })
                    RowDivider()
                    ListRow(stringResource(R.string.backup_restore_file), value = stringResource(R.string.backup_restore_hint), icon = Icons.Rounded.FileUpload, onClick = { openFile.launch(arrayOf("*/*")) })
                }
            }
            item {
                SectionHeader(stringResource(R.string.backup_drive))
                RowGroup {
                    ListRow(stringResource(R.string.backup_passphrase), value = stringResource(if (viewModel.hasPassphrase) R.string.backup_passphrase_set else R.string.backup_passphrase_unset), icon = Icons.Rounded.Key, onClick = { ask = "save" })
                    RowDivider()
                    ListRow(stringResource(R.string.backup_drive_now), value = stringResource(R.string.backup_drive_hint), icon = Icons.Rounded.CloudUpload, onClick = viewModel::driveNow)
                    RowDivider()
                    ListRow(
                        stringResource(R.string.backup_auto), value = stringResource(R.string.backup_auto_hint), icon = Icons.Rounded.Lock,
                        onClick = { if (viewModel.hasPassphrase) viewModel.setAuto(!auto) else ask = "save" },
                        trailing = { Switch(checked = auto, onCheckedChange = null) },
                    )
                    RowDivider()
                    ListRow(stringResource(R.string.backup_restore_drive), icon = Icons.Rounded.CloudDownload, onClick = viewModel::restoreFromDrive)
                }
            }
        }
    }

    ask?.let { action ->
        var pass by rememberSaveable { mutableStateOf("") }
        var repeat by rememberSaveable { mutableStateOf("") }
        val needsRepeat = action != "restore"
        ModalBottomSheet(onDismissRequest = { ask = null }) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp).navigationBarsPadding().imePadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.backup_passphrase), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.backup_passphrase_warn), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(pass, { pass = it }, label = { Text(stringResource(R.string.backup_passphrase)) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                if (needsRepeat) OutlinedTextField(repeat, { repeat = it }, label = { Text(stringResource(R.string.backup_passphrase_repeat)) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                PrimaryButton(
                    stringResource(R.string.action_ok),
                    enabled = pass.length >= 8 && (!needsRepeat || pass == repeat),
                    onClick = {
                        when (action) {
                            "export" -> pickedUri?.let { viewModel.export(it, pass) }
                            "restore" -> pickedUri?.let { viewModel.restore(it, pass) }
                            "save" -> { viewModel.savePassphrase(pass); viewModel.setAuto(true) }
                        }
                        ask = null
                    },
                )
                Text(stringResource(R.string.backup_passphrase_rule), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun BackupViewModel.Msg.text(): Int = when (this) {
    BackupViewModel.Msg.EXPORTED -> R.string.backup_msg_exported
    BackupViewModel.Msg.RESTORED -> R.string.backup_msg_restored
    BackupViewModel.Msg.WRONG_PASS -> R.string.backup_msg_wrong_pass
    BackupViewModel.Msg.NOT_BACKUP -> R.string.backup_msg_not_backup
    BackupViewModel.Msg.DRIVE_OK -> R.string.backup_msg_drive_ok
    BackupViewModel.Msg.DRIVE_NOT_CONFIGURED -> R.string.backup_msg_drive_setup
    BackupViewModel.Msg.DRIVE_FAILED -> R.string.backup_msg_drive_failed
    BackupViewModel.Msg.NO_DRIVE_BACKUP -> R.string.backup_msg_no_drive
    BackupViewModel.Msg.PASS_SAVED -> R.string.backup_msg_pass_saved
}
