package com.bandstudio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bandstudio.app.presentation.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFB8F36B),
                    background = Color(0xFF101310),
                    surface = Color(0xFF1B201B)
                )
            ) {
                StudioApp()
            }
        }
    }
}

@Composable
fun StudioApp(vm: StudioViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    var mixer by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { vm.setSourceUri(it) }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "BAND STUDIO",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        "RECORD • SEPARATE • MIX",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                TextButton(onClick = { mixer = !mixer }) {
                    Text(if (mixer) "RECORD" else "MIXER")
                }
            }

            Spacer(Modifier.height(18.dp))

            if (!mixer) {
                RecordingView(
                    state = state,
                    vm = vm,
                    onImport = { picker.launch(arrayOf("audio/*")) }
                )
            } else {
                MixerView(state = state, vm = vm)
            }
        }
    }
}

@Composable
private fun RecordingView(
    state: com.bandstudio.app.presentation.StudioState,
    vm: StudioViewModel,
    onImport: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(
                    "SESSION",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    state.source?.substringAfterLast('/') ?: "No audio selected",
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))
                Waveform()
                Spacer(Modifier.height(12.dp))

                Text(state.message, color = MaterialTheme.colorScheme.secondary)
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onImport) {
                Text("Import track")
            }

            Button(
                onClick = {
                    if (state.recording) vm.stopRecording()
                    else vm.startRecording()
                }
            ) {
                Text(if (state.recording) "Stop recording" else "Record")
            }
        }

        Spacer(Modifier.height(12.dp))

        Button(
            enabled = state.source != null && !state.busy,
            onClick = vm::separate,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (state.busy)
                    "Separating ${(state.progress * 100).toInt()}%"
                else
                    "Separate into stems"
            )
        }

        if (state.busy) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "STEM OUTPUT",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Vocals • Drums • Bass • Other",
            color = MaterialTheme.colorScheme.secondary
        )

        if (state.stems.isNotEmpty()) {
            Text(
                "${state.stems.size} tracks generated. Open MIXER to control tracks.",
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

@Composable
private fun MixerView(
    state: com.bandstudio.app.presentation.StudioState,
    vm: StudioViewModel
) {
    Column(Modifier.fillMaxSize()) {
        Text(
            "MULTI-TRACK MIXER",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            "${state.stems.size} tracks • shared source timeline",
            color = MaterialTheme.colorScheme.secondary
        )

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(state.stems) { index, stem ->
                Card {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stem.type.name,
                                Modifier.weight(1f),
                                fontWeight = FontWeight.Bold
                            )

                            TextButton(
                                onClick = {
                                    vm.setStem(index) {
                                        it.copy(muted = !it.muted)
                                    }
                                }
                            ) {
                                Text(if (stem.muted) "UNMUTE" else "MUTE")
                            }

                            TextButton(
                                onClick = {
                                    vm.setStem(index) {
                                        it.copy(solo = !it.solo)
                                    }
                                }
                            ) {
                                Text(if (stem.solo) "SOLO ✓" else "SOLO")
                            }
                        }

                        Waveform()

                        Slider(
                            value = stem.volume,
                            onValueChange = { volume ->
                                vm.setStem(index) {
                                    it.copy(volume = volume)
                                }
                            },
                            valueRange = 0f..1f
                        )

                        Text(
                            "Volume ${(stem.volume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Button(onClick = vm::togglePlay) {
                Text(if (state.playing) "Pause" else "Play")
            }

            OutlinedButton(onClick = {}) {
                Text("Master")
            }
        }
    }
}

@Composable
private fun Waveform() {
    val waveColor = MaterialTheme.colorScheme.primary

    Canvas(Modifier.fillMaxWidth().height(68.dp)) {
        val n = 64
        val gap = size.width / (n * 1.5f)

        for (i in 0 until n) {
            val h = (0.15f + ((i * 37 % 83) / 100f)) * size.height

            drawLine(
                waveColor,
                androidx.compose.ui.geometry.Offset(
                    i * gap + gap / 2,
                    size.height / 2 - h / 2
                ),
                androidx.compose.ui.geometry.Offset(
                    i * gap + gap / 2,
                    size.height / 2 + h / 2
                ),
                strokeWidth = gap * 0.55f,
                cap = StrokeCap.Round
            )
        }
    }
}
