package co.adityarajput.notifilter.crash

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import co.adityarajput.notifilter.R
import co.adityarajput.notifilter.utils.withAppLanguage
import co.adityarajput.notifilter.views.Theme
import co.adityarajput.notifilter.views.components.AppBar
import java.text.DateFormat
import java.util.Date

/**
 * Runs in a separate process which does not open Room or initialize the listener.
 * A database/startup crash must not prevent reading its own report.
 */
class CrashReportActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withAppLanguage())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Theme { ReportScreen() }
        }
    }

    @Composable
    private fun ReportScreen() {
        val reports = remember { CrashReports.list(this@CrashReportActivity) }
        var selectedName by rememberSaveable {
            mutableStateOf(intent.getStringExtra(CrashReports.EXTRA_REPORT) ?: reports.firstOrNull()?.name)
        }
        var pendingExport by rememberSaveable { mutableStateOf<String?>(null) }
        var menuOpen by remember { mutableStateOf(false) }
        val report = reports.firstOrNull { it.name == selectedName } ?: reports.firstOrNull()
        val text = remember(report) { report?.let { runCatching { it.readText() }.getOrNull() } }

        val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            val file = CrashReports.find(this@CrashReportActivity, pendingExport)
            pendingExport = null
            if (uri != null && file != null) {
                val success = runCatching {
                    val output = contentResolver.openOutputStream(uri) ?: error("No export stream")
                    output.use { stream -> file.inputStream().use { it.copyTo(stream) } }
                }.isSuccess
                Toast.makeText(
                    this@CrashReportActivity,
                    if (success) R.string.crash_report_exported else R.string.crash_report_export_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }

        Scaffold(topBar = {
            AppBar(stringResource(R.string.crash_reports_title), true, ::finish)
        }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (report == null) {
                    Text(stringResource(R.string.crash_report_empty))
                } else {
                    Box {
                        OutlinedButton(onClick = { menuOpen = true }) {
                            Text(DateFormat.getDateTimeInstance().format(Date(report.lastModified())))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            reports.forEach { file ->
                                DropdownMenuItem(
                                    text = { Text(DateFormat.getDateTimeInstance().format(Date(file.lastModified()))) },
                                    onClick = { selectedName = file.name; menuOpen = false },
                                )
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            enabled = text != null,
                            onClick = {
                                getSystemService(ClipboardManager::class.java)?.setPrimaryClip(
                                    ClipData.newPlainText("NotiFlow crash report", text.orEmpty()),
                                )
                                if (android.os.Build.VERSION.SDK_INT < 33) Toast.makeText(
                                    this@CrashReportActivity, R.string.crash_report_copied, Toast.LENGTH_SHORT,
                                ).show()
                            },
                        ) { Text(stringResource(R.string.crash_report_copy)) }
                        Button(
                            modifier = Modifier.weight(1f),
                            enabled = text != null,
                            onClick = {
                                pendingExport = report.name
                                exporter.launch(report.name)
                            },
                        ) { Text(stringResource(R.string.crash_report_export)) }
                    }
                    Text(
                        stringResource(R.string.crash_report_privacy),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    key(report.name) {
                        Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                            SelectionContainer {
                                Text(
                                    text ?: stringResource(R.string.crash_report_read_failed),
                                    Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
