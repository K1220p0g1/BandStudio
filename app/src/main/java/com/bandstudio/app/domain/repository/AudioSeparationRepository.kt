package com.bandstudio.app.domain.repository
import com.bandstudio.app.domain.model.Stem
import kotlinx.coroutines.flow.Flow
interface AudioSeparationRepository { fun separate(sourcePath:String): Flow<Float>; suspend fun getStems(sourcePath:String):List<Stem> }
