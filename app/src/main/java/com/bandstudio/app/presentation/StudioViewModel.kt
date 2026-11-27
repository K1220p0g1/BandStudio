package com.bandstudio.app.presentation

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bandstudio.app.data.recording.AndroidAudioRecorder
import com.bandstudio.app.data.repository.AudioSeparationRepositoryImpl
import com.bandstudio.app.domain.model.Stem
import com.bandstudio.app.domain.usecase.SeparateAudioUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class StudioState(
    val source: String? = null,
    val recording: Boolean = false,
    val progress: Float = 0f,
    val busy: Boolean = false,
    val stems: List<Stem> = emptyList(),
    val message: String = "Import an audio track or record a new one.",
    val playing: Boolean = false
)

class StudioViewModel(app: Application) : AndroidViewModel(app) {

    private val recorder = AndroidAudioRecorder()
    private val useCase = SeparateAudioUseCase(AudioSeparationRepositoryImpl())

    private val _state = MutableStateFlow(StudioState())
    val state = _state.asStateFlow()

    private var recordingFile: File? = null

    fun setSource(path: String) {
        _state.value = _state.value.copy(
            source = path,
            message = "Audio selected"
        )
    }

    fun setSourceUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val target = File(
                    getApplication<Application>().cacheDir,
                    "import_${System.currentTimeMillis()}.audio"
                )

                getApplication<Application>().contentResolver
                    .openInputStream(uri)?.use { input ->
                        target.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }

                setSource(target.absolutePath)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    message = "Import failed: ${e.message}"
                )
            }
        }
    }

    fun startRecording() {
        val file = File(
            getApplication<Application>().cacheDir,
            "take_${System.currentTimeMillis()}.wav"
        )

        val success = recorder.start(file)

        if (success) {
            recordingFile = file
            _state.value = _state.value.copy(
                recording = true,
                message = "Recording…"
            )
        } else {
            _state.value = _state.value.copy(
                message = "Unable to initialize microphone"
            )
        }
    }

    fun stopRecording() {
        recorder.stop()

        recordingFile?.let { file ->
            _state.value = _state.value.copy(
                source = file.absolutePath,
                recording = false,
                message = "Recording saved"
            )
        }
    }

    fun separate() {
        val path = _state.value.source ?: return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                busy = true,
                progress = 0f,
                message = "Processing audio"
            )

            try {
                useCase.progress(path).collect { progressValue ->
                    _state.value = _state.value.copy(
                        progress = progressValue
                    )
                }

                val stems = useCase.stems(path)

                _state.value = _state.value.copy(
                    busy = false,
                    stems = stems,
                    message = "Separation finished (demo stems)"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    busy = false,
                    message = e.message ?: "Processing failed"
                )
            }
        }
    }

    fun setStem(index: Int, transform: (Stem) -> Stem) {
        _state.value = _state.value.copy(
            stems = _state.value.stems.mapIndexed { i, stem ->
                if (i == index) transform(stem) else stem
            }
        )
    }

    fun togglePlay() {
        _state.value = _state.value.copy(
            playing = !_state.value.playing
        )
    }
}
