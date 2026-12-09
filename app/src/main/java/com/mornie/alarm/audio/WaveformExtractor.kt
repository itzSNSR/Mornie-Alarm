package com.mornie.alarm.audio

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.math.abs

data class WaveformData(
    val peaks: FloatArray,
    val durationMs: Long,
)

/**
 * Decodes real PCM samples to build a waveform envelope. It is not a drawing:
 * the bars come from the selected audio file. Decoding runs on Dispatchers.IO and
 * is limited to the first two minutes so a long song cannot stall the UI.
 */
object WaveformExtractor {

    suspend fun load(context: Context, uri: Uri, buckets: Int = 140): WaveformData? =
        withContext(Dispatchers.IO) {
            runCatching { decode(context, uri, buckets) }.getOrNull()
        }

    private suspend fun decode(context: Context, uri: Uri, buckets: Int): WaveformData? {
        val extractor = MediaExtractor()
        var afd: AssetFileDescriptor? = null
        var codec: MediaCodec? = null
        try {
            afd = context.contentResolver.openAssetFileDescriptor(uri, "r")
            if (afd != null) {
                extractor.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            } else {
                extractor.setDataSource(context, uri, null)
            }
            var trackIndex = -1
            var format: MediaFormat? = null
            for (index in 0 until extractor.trackCount) {
                val candidate = extractor.getTrackFormat(index)
                val mime = candidate.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    trackIndex = index
                    format = candidate
                    break
                }
            }
            if (trackIndex < 0 || format == null) return null
            extractor.selectTrack(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val durationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                (format.getLong(MediaFormat.KEY_DURATION) / 1000L).coerceAtLeast(0L)
            } else 0L
            if (durationMs <= 0L) return null
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44_100
            val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else 2
            val audibleMs = minOf(durationMs, 120_000L)
            val expectedSamples = (audibleMs * sampleRate * channels / 1000L).coerceAtLeast(1L)
            val peaks = FloatArray(buckets)
            val decoder = MediaCodec.createDecoderByType(mime)
            codec = decoder
            decoder.configure(format, null, null, 0)
            decoder.start()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var decodedSamples = 0L
            while (!outputDone) {
                coroutineContext.ensureActive()
                if (!inputDone) {
                    val inputIndex = decoder.dequeueInputBuffer(10_000)
                    if (inputIndex >= 0) {
                        val buffer = decoder.getInputBuffer(inputIndex)
                        if (buffer == null) {
                            inputDone = true
                        } else {
                            val size = extractor.readSampleData(buffer, 0)
                            if (size < 0) {
                                decoder.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    0,
                                    0,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                                )
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    size,
                                    extractor.sampleTime.coerceAtLeast(0L),
                                    0,
                                )
                                extractor.advance()
                            }
                        }
                    }
                }
                val outputIndex = decoder.dequeueOutputBuffer(info, 10_000)
                if (outputIndex >= 0) {
                    if (info.size > 0 && decodedSamples < expectedSamples) {
                        val output = decoder.getOutputBuffer(outputIndex)
                        if (output != null) {
                            output.position(info.offset)
                            output.limit(info.offset + info.size)
                            val shorts = output.asShortBuffer()
                            val count = shorts.remaining()
                            for (i in 0 until count) {
                                val value = abs(shorts.get(i).toFloat() / 32768f)
                                val sampleIndex = decodedSamples + i
                                val bucket = ((sampleIndex * buckets) / expectedSamples)
                                    .toInt()
                                    .coerceIn(0, buckets - 1)
                                if (value > peaks[bucket]) peaks[bucket] = value
                            }
                            decodedSamples += count
                        }
                    }
                    decoder.releaseOutputBuffer(outputIndex, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        outputDone = true
                    }
                } else if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    // The decoder may switch from a container format to raw PCM.
                    // The existing sample-rate estimate is good enough for an envelope.
                } else if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone && decodedSamples > 0) {
                    outputDone = true
                }
                if (info.size == 0 && inputDone && decodedSamples > 0 && outputIndex < 0) {
                    outputDone = true
                }
            }
            val max = peaks.maxOrNull() ?: 0f
            if (max <= 0.0001f) return null
            for (i in peaks.indices) peaks[i] = (peaks[i] / max).coerceIn(0.02f, 1f)
            return WaveformData(peaks, durationMs)
        } finally {
            runCatching {
                codec?.stop()
                codec?.release()
            }
            runCatching { extractor.release() }
            runCatching { afd?.close() }
        }
    }
}
