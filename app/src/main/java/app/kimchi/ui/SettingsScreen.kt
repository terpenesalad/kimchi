package app.kimchi.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.kimchi.BuildConfig
import app.kimchi.data.AppData
import app.kimchi.data.Store
import app.kimchi.reminders.Reminders
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(data: AppData, onDone: () -> Unit) {
    val context = LocalContext.current
    val s = data.settings
    var pickingTime by remember { mutableStateOf(false) }
    var confirmWipe by remember { mutableStateOf(false) }
    var confirmImport by remember { mutableStateOf<android.net.Uri?>(null) }

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    fun setReminder(on: Boolean) {
        Store.updateSettings { it.copy(reminderOn = on) }
        Reminders.schedule(context, Store.data.value.settings)
    }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        setReminder(granted)
        if (!granted) toast("Notifications are off for Kimchi in system settings.")
    }

    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)!!.use { it.write(Store.exportJson().toByteArray()) }
        }.onSuccess { toast("Backup saved") }.onFailure { toast("Couldn't save the backup") }
    }
    val exportJournal = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)!!.use { it.write(Store.exportJournalText().toByteArray()) }
        }.onSuccess { toast("Journal exported") }.onFailure { toast("Couldn't export the journal") }
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) confirmImport = uri
    }

    Column(Modifier.fillMaxSize()) {
        EditorBar(left = "Done", onLeft = onDone, title = "Settings")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).then(PagePadding).padding(bottom = 40.dp)) {
            SectionLabel("Reminder")
            ToggleRow("Daily check-in reminder", "Skipped on days you've already checked in.", s.reminderOn) { on ->
                if (on && !Reminders.canNotify(context) && Build.VERSION.SDK_INT >= 33) {
                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else setReminder(on)
            }
            if (s.reminderOn) {
                SettingRow("Time", "%02d:%02d".format(s.reminderHour, s.reminderMinute)) { pickingTime = true }
            }

            SectionLabel("Display")
            ToggleRow("Week starts on Monday", null, s.weekStartsMonday) { on ->
                Store.updateSettings { it.copy(weekStartsMonday = on) }
            }

            SectionLabel("Your data")
            Text(
                "Everything is stored on this device only. There is no account, no analytics and no ads. Back up regularly if your entries matter to you.",
                style = Type.small,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            SettingRow("Export backup", "JSON") { exportBackup.launch("kimchi-backup-${LocalDate.now()}.json") }
            Hairline()
            SettingRow("Restore from backup", null) { importBackup.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
            Hairline()
            SettingRow("Export journal", "Markdown") { exportJournal.launch("kimchi-journal-${LocalDate.now()}.md") }
            Hairline()
            SettingRow("Delete all data", null, danger = true) { confirmWipe = true }

            SectionLabel("About")
            Text("Kimchi ${BuildConfig.VERSION_NAME}", style = Type.body)
            Text(
                "A quiet place to check in, keep small goals, write, and breathe. It is not a substitute for professional care. If you are in crisis, contact local emergency services or a crisis line.",
                style = Type.small,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }

    if (pickingTime) {
        val state = rememberTimePickerState(initialHour = s.reminderHour, initialMinute = s.reminderMinute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            containerColor = K.raised,
            shape = RoundedCornerShape(12.dp),
            confirmButton = {
                TextAction("Set", onClick = {
                    Store.updateSettings { it.copy(reminderHour = state.hour, reminderMinute = state.minute) }
                    Reminders.schedule(context, Store.data.value.settings)
                    pickingTime = false
                })
            },
            dismissButton = { TextAction("Cancel", color = K.muted, onClick = { pickingTime = false }) },
            text = {
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = K.surface,
                        selectorColor = K.accent,
                        containerColor = K.raised,
                        clockDialSelectedContentColor = K.bg,
                        clockDialUnselectedContentColor = K.muted,
                        timeSelectorSelectedContainerColor = K.line,
                        timeSelectorUnselectedContainerColor = K.surface,
                        timeSelectorSelectedContentColor = K.text,
                        timeSelectorUnselectedContentColor = K.muted,
                    ),
                )
            },
        )
    }

    if (confirmWipe) {
        ConfirmDialog(
            "Delete all data?",
            "Every check-in, goal and journal entry will be erased from this device. Export a backup first if you might want it later.",
            "Delete everything",
            onConfirm = {
                Store.deleteEverything()
                Reminders.schedule(context, Store.data.value.settings)
                toast("All data deleted")
            },
            onDismiss = { confirmWipe = false },
        )
    }

    confirmImport?.let { uri ->
        ConfirmDialog(
            "Restore backup?",
            "This replaces everything currently in the app with the contents of the backup.",
            "Restore",
            onConfirm = {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
                    Store.importJson(text)
                    Reminders.schedule(context, Store.data.value.settings)
                }.onSuccess { toast("Backup restored") }.onFailure { toast("That file isn't a Kimchi backup") }
            },
            onDismiss = { confirmImport = null },
        )
    }
}

@Composable
private fun SettingRow(title: String, value: String?, danger: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = Type.body.copy(color = if (danger) K.danger else K.text), modifier = Modifier.weight(1f))
        if (value != null) Text(value, style = Type.small)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.body)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = Type.small)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = K.bg,
                checkedTrackColor = K.accent,
                checkedBorderColor = K.accent,
                uncheckedThumbColor = K.muted,
                uncheckedTrackColor = K.surface,
                uncheckedBorderColor = K.line,
            ),
        )
    }
}
