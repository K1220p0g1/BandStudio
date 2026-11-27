package com.bandstudio.app.data.recording
import android.media.AudioRecord
import android.media.AudioFormat
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
class AndroidAudioRecorder {
 @Volatile private var recording=false
 private var recorder:AudioRecord?=null
 private var worker:Thread?=null
 fun start(output:File):Boolean {
  val rate=48000; val bufferSize=AudioRecord.getMinBufferSize(rate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(rate)
  val r=AudioRecord(MediaRecorder.AudioSource.MIC,rate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,bufferSize)
  if(r.state!=AudioRecord.STATE_INITIALIZED) return false
  recorder=r; recording=true; r.startRecording()
  worker=Thread { writeWav(r,output,rate) }.also { it.start() }; return true
 }
 fun stop(){ recording=false; recorder?.stopSafely(); worker?.join(1500); recorder?.release(); recorder=null }
 private fun writeWav(r:AudioRecord,file:File,rate:Int){ file.parentFile?.mkdirs(); RandomAccessFile(file,"rw").use { raf ->
  raf.setLength(0); raf.write(ByteArray(44)); val buffer=ByteArray(4096); var bytes=0L
  while(recording){ val n=r.read(buffer,0,buffer.size); if(n>0){raf.write(buffer,0,n);bytes+=n} }
  raf.seek(0); raf.write(wavHeader(bytes,rate,1,16))
 } }
 private fun wavHeader(dataSize:Long,sampleRate:Int,channels:Int,bits:Int):ByteArray { val b=ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
 b.put("RIFF".toByteArray());b.putInt((36+dataSize).toInt());b.put("WAVEfmt ".toByteArray());b.putInt(16);b.putShort(1);b.putShort(channels.toShort());b.putInt(sampleRate);b.putInt(sampleRate*channels*bits/8);b.putShort((channels*bits/8).toShort());b.putShort(bits.toShort());b.put("data".toByteArray());b.putInt(dataSize.toInt());return b.array() }
 private fun AudioRecord.stopSafely(){ try{ if(recordingState==AudioRecord.RECORDSTATE_RECORDING) stop() }catch(_:Exception){} }
}
