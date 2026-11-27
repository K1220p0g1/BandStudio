package com.bandstudio.app.domain.model
import java.util.UUID

enum class StemType { VOCALS, DRUMS, BASS, OTHER }
data class Stem(val id:String=UUID.randomUUID().toString(), val type:StemType, val filePath:String, val durationMs:Long=0, val volume:Float=1f, val muted:Boolean=false, val solo:Boolean=false)
data class AudioProject(val id:String=UUID.randomUUID().toString(), val name:String, val sourcePath:String, val stems:List<Stem> = emptyList())
