package com.bandstudio.app.domain.usecase
import com.bandstudio.app.domain.repository.AudioSeparationRepository
import kotlinx.coroutines.flow.Flow
class SeparateAudioUseCase(private val repository:AudioSeparationRepository) {
 fun progress(source:String):Flow<Float> = repository.separate(source)
 suspend fun stems(source:String)=repository.getStems(source)
}
