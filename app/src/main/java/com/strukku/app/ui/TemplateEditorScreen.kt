package com.strukku.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.strukku.app.template.JENIS_GARIS
import com.strukku.app.template.JENIS_TEKS
import com.strukku.app.template.RATA_KANAN
import com.strukku.app.template.RATA_KIRI
import com.strukku.app.template.RATA_TENGAH
import com.strukku.app.template.TemplateLine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateEditorScreen(
    viewModel: ReceiptViewModel,
    templateId: Long,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val template = state.templates.firstOrNull { it.id == templateId }

    LaunchedEffect(state.message) {
        val msg = state.message
        if (msg != null) {
            snackbar.showSnackbar(msg)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(template?.nama ?: "Template") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Kembali") }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        if (template == null) {
            Text(
                "Template tidak ditemukan.",
                modifier = Modifier.padding(padding).padding(16.dp)
            )
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Perubahan langsung tersimpan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            template.lines.forEachIndexed { index, line ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (line.jenis == JENIS_GARIS) {
                            Text(
                                text = "-".repeat(32),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "Garis pemisah",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            OutlinedTextField(
                                value = line.teks,
                                onValueChange = { value ->
                                    viewModel.updateTemplateLine(templateId, line.id) {
                                        it.copy(teks = value)
                                    }
                                },
                                label = { Text("Teks (boleh multi-baris)") },
                                minLines = 1,
                                maxLines = 6,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                AlignButton("Kiri", line.rata == RATA_KIRI) {
                                    viewModel.updateTemplateLine(templateId, line.id) {
                                        it.copy(rata = RATA_KIRI)
                                    }
                                }
                                AlignButton("Tengah", line.rata == RATA_TENGAH) {
                                    viewModel.updateTemplateLine(templateId, line.id) {
                                        it.copy(rata = RATA_TENGAH)
                                    }
                                }
                                AlignButton("Kanan", line.rata == RATA_KANAN) {
                                    viewModel.updateTemplateLine(templateId, line.id) {
                                        it.copy(rata = RATA_KANAN)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                AlignButton(if (line.tebal) "Tebal: Ya" else "Tebal: Tidak", line.tebal) {
                                    viewModel.updateTemplateLine(templateId, line.id) {
                                        it.copy(tebal = !it.tebal)
                                    }
                                }
                                AlignButton(
                                    if (line.garisBawah) "Garis bawah: Ya" else "Garis bawah: Tidak",
                                    line.garisBawah
                                ) {
                                    viewModel.updateTemplateLine(templateId, line.id) {
                                        it.copy(garisBawah = !it.garisBawah)
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = { viewModel.moveTemplateLine(templateId, line.id, up = true) },
                                enabled = index > 0
                            ) { Text("Naik") }
                            TextButton(
                                onClick = { viewModel.moveTemplateLine(templateId, line.id, up = false) },
                                enabled = index < template.lines.lastIndex
                            ) { Text("Turun") }
                            TextButton(
                                onClick = { viewModel.deleteTemplateLine(templateId, line.id) }
                            ) { Text("Hapus") }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { viewModel.addTemplateLine(templateId, JENIS_TEKS) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Tambah baris teks") }
            OutlinedButton(
                onClick = { viewModel.addTemplateLine(templateId, JENIS_GARIS) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Tambah garis pemisah") }
            Text(
                "",
                modifier = Modifier.padding(bottom = 24.dp)
            )
        }
    }
}

@Composable
private fun AlignButton(label: String, selected: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(if (selected) "✓ $label" else label)
    }
}
