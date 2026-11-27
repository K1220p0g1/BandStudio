package com.bandstudio.app.data.repository
import com.bandstudio.app.domain.model.*
import com.bandstudio.app.domain.repository.AudioSeparationRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File
/** Demo engine: creates four playable copies. Replace with a real ONNX/API engine for actual stem separation. */
class AudioSeparationRepositoryImpl:AudioSeparationRepository {
 override fun separate(sourcePath:String):Flow<Float> = flow { for (i in 0..100 step 5) { emit(i/100f); delay(100) } }
 override suspend fun getStems(sourcePath:String):List<Stem> {
  require(File(sourcePath).exists()) { "Audio file does not exist" }
  return StemType.entries.map { type -> Stem(type=type,filePath=sourcePath) }
 }
}
