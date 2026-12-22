package com.bvmdebu.nodexa.app.platform

import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt
import kotlin.math.tanh

/** Lightweight pure-Kotlin capture-side DSP for desktop call audio.
 *
 * Pipeline per 20 ms mono 16 kHz frame:
 *  1. One-pole DC-blocking high-pass filter (~80 Hz).
 *  2. Single-delay echo suppressor: searches recently played far-end PCM
 *     (ring buffer, up to 350 ms) by normalized cross-correlation, estimates a
 *     scalar attenuation, and subtracts the delayed reference. This is a simple
 *     adaptive echo suppressor, not a full multi-tap/spectral AEC.
 *  3. Adaptive noise gate/downward expander using an RMS threshold and a slowly
 *     tracking noise floor.
 *  4. Smoothed AGC with a soft limiter/soft clip.
 *
 * Playback PCM is fed into the far-end reference ring buffer (resampled to
 * 16 kHz and downmixed to mono when needed) by [pushPlaybackReference].
 */
internal object DesktopCallDsp {
    const val SAMPLE_RATE = 16_000
    private const val FRAME_SAMPLES = 320
    private const val MAX_DELAY = 5_600
    private const val SEARCH_STEP = 4
    private const val REF_CAPACITY = 8_192
    private const val REF_MASK = REF_CAPACITY - 1
    private const val TARGET_RMS = 0.08f

    private val hpAlpha = exp(-2.0 * Math.PI * 80.0 / SAMPLE_RATE).toFloat()

    private var capHpIn = 0f
    private var capHpOut = 0f
    private var refHpIn = 0f
    private var refHpOut = 0f
    private val refRing = FloatArray(REF_CAPACITY)
    private var refWrite = 0L
    private val refLock = Any()
    private var refResamplePrev = 0f
    private var refResamplePhase = 0.0
    private var refHasPrev = false

    private var echoDelay = 0
    private var echoGain = 0f
    private var noiseFloor = 0.004f
    private var gateGain = 1f
    private var agcGain = 1f

    fun reset() {
        synchronized(refLock) {
            capHpIn = 0f
            capHpOut = 0f
            refHpIn = 0f
            refHpOut = 0f
            refRing.fill(0f)
            refWrite = 0L
            refResamplePrev = 0f
            refResamplePhase = 0.0
            refHasPrev = false
        }
        echoDelay = 0
        echoGain = 0f
        noiseFloor = 0.004f
        gateGain = 1f
        agcGain = 1f
    }

    /** Feeds far-end playback PCM (signed 16-bit LE, interleaved) into the echo reference. */
    fun pushPlaybackReference(pcm: ByteArray, sampleCount: Int, channels: Int, sampleRate: Int) {
        val ch = channels.coerceAtLeast(1)
        val rate = sampleRate.coerceAtLeast(8_000)
        val frames = minOf(sampleCount.coerceAtLeast(0), pcm.size / (2 * ch))
        if (frames <= 0) return
        synchronized(refLock) {
            if (rate == SAMPLE_RATE) {
                for (i in 0 until frames) {
                    pushRefSampleLocked(readMono(pcm, i, ch))
                }
                return
            }
            val step = rate.toDouble() / SAMPLE_RATE
            var phase = refResamplePhase
            var prev = refResamplePrev
            var start = 0
            if (!refHasPrev) {
                prev = readMono(pcm, 0, ch)
                refHasPrev = true
                start = 1
            }
            for (i in start until frames) {
                val cur = readMono(pcm, i, ch)
                while (phase < 1.0) {
                    pushRefSampleLocked(prev + (cur - prev) * phase.toFloat())
                    phase += step
                }
                phase -= 1.0
                prev = cur
            }
            refResamplePrev = prev
            refResamplePhase = phase
        }
    }

    private fun readMono(pcm: ByteArray, frame: Int, channels: Int): Float {
        var sum = 0f
        val base = frame * channels * 2
        for (c in 0 until channels) {
            val idx = base + c * 2
            val value = ((pcm[idx].toInt() and 0xFF) or (pcm[idx + 1].toInt() shl 8)).toShort().toInt()
            sum += value / 32768f
        }
        return sum / channels
    }

    private fun pushRefSampleLocked(x0: Float) {
        val hp = x0 - refHpIn + hpAlpha * refHpOut
        refHpIn = x0
        refHpOut = hp
        refRing[(refWrite and REF_MASK.toLong()).toInt()] = hp
        refWrite++
    }

    /** Runs the capture DSP over one signed 16-bit LE mono frame and returns the processed frame. */
    fun processCapture(pcm: ByteArray, sampleCount: Int): ByteArray {
        val samples = minOf(sampleCount.coerceIn(0, FRAME_SAMPLES), pcm.size / 2)
        if (samples <= 0) return ByteArray(0)

        val cap = FloatArray(samples)
        for (i in 0 until samples) {
            val idx = i * 2
            val raw = ((pcm[idx].toInt() and 0xFF) or (pcm[idx + 1].toInt() shl 8)).toShort().toInt() / 32768f
            val hp = raw - capHpIn + hpAlpha * capHpOut
            capHpIn = raw
            capHpOut = hp
            cap[i] = hp
        }

        val hist = FloatArray(MAX_DELAY + FRAME_SAMPLES)
        synchronized(refLock) {
            val base = refWrite - hist.size
            for (i in hist.indices) {
                val index = base + i
                hist[i] = if (index >= 0) refRing[(index and REF_MASK.toLong()).toInt()] else 0f
            }
        }

        suppressEcho(cap, hist)

        var sumSq = 0f
        for (x in cap) sumSq += x * x
        val rms = sqrt(sumSq / samples)
        if (rms < noiseFloor) {
            noiseFloor = noiseFloor * 0.9f + rms * 0.1f
        } else {
            noiseFloor = noiseFloor * 0.9995f + rms * 0.0005f
        }
        noiseFloor = noiseFloor.coerceIn(0.0005f, 0.05f)
        val gateThresh = maxOf(0.0035f, noiseFloor * 2.2f)
        val targetGate = when {
            rms <= gateThresh -> 0.18f
            rms >= gateThresh * 3f -> 1f
            else -> 0.18f + 0.82f * ((rms - gateThresh) / (gateThresh * 2f))
        }
        gateGain += (targetGate - gateGain) * (if (targetGate > gateGain) 0.6f else 0.08f)

        var gatedSq = 0f
        for (i in 0 until samples) {
            val g = cap[i] * gateGain
            cap[i] = g
            gatedSq += g * g
        }
        val gatedRms = sqrt(gatedSq / samples)
        if (gatedRms > gateThresh) {
            val desired = (TARGET_RMS / gatedRms).coerceIn(0.5f, 4f)
            agcGain += (desired - agcGain) * (if (desired < agcGain) 0.25f else 0.04f)
        } else {
            agcGain += (1f - agcGain) * 0.02f
        }
        agcGain = agcGain.coerceIn(0.25f, 4.5f)

        val out = ByteArray(samples * 2)
        for (i in 0 until samples) {
            val y = softClip(cap[i] * agcGain)
            val v = (y * 32767f).toInt().coerceIn(-32768, 32767)
            out[i * 2] = (v and 0xFF).toByte()
            out[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
        }
        return out
    }

    private fun suppressEcho(cap: FloatArray, hist: FloatArray) {
        val samples = cap.size
        val offset = MAX_DELAY + FRAME_SAMPLES - samples
        var ec = 0f
        var n = 0
        while (n < samples) {
            val c = cap[n]
            ec += c * c
            n += SEARCH_STEP
        }
        if (ec < 1e-6f) {
            echoGain *= 0.85f
            if (echoGain < 0.01f) echoGain = 0f
            return
        }

        var bestNcc = 0f
        var bestDelay = 0
        var bestEr = 0f
        var d = 0
        while (d < MAX_DELAY) {
            var corr = 0f
            var er = 0f
            n = 0
            while (n < samples) {
                val r = hist[offset + n - d]
                corr += cap[n] * r
                er += r * r
                n += SEARCH_STEP
            }
            if (er > 1e-7f) {
                val ncc = corr / sqrt(er * ec)
                if (ncc > bestNcc) {
                    bestNcc = ncc
                    bestDelay = d
                    bestEr = er
                }
            }
            d += SEARCH_STEP
        }
        if (bestNcc < 0.3f || bestEr < 1e-5f) {
            echoGain *= 0.85f
            if (echoGain < 0.01f) echoGain = 0f
            return
        }

        var refinedDelay = bestDelay
        var refinedNcc = -1f
        var refinedDot = 0f
        var refinedEr = 0f
        val from = (bestDelay - SEARCH_STEP).coerceAtLeast(0)
        val to = (bestDelay + SEARCH_STEP).coerceAtMost(MAX_DELAY - 1)
        for (dd in from..to) {
            var dot = 0f
            var er = 0f
            var ecFull = 0f
            for (i in 0 until samples) {
                val c = cap[i]
                val r = hist[offset + i - dd]
                dot += c * r
                er += r * r
                ecFull += c * c
            }
            if (er > 1e-6f) {
                val ncc = dot / sqrt(er * ecFull)
                if (ncc > refinedNcc) {
                    refinedNcc = ncc
                    refinedDelay = dd
                    refinedDot = dot
                    refinedEr = er
                }
            }
        }
        if (refinedNcc < 0.3f) {
            echoGain *= 0.85f
            if (echoGain < 0.01f) echoGain = 0f
            return
        }
        val rawGain = (refinedDot / refinedEr).coerceIn(0f, 0.85f)
        echoGain += (rawGain - echoGain) * 0.5f
        echoDelay = refinedDelay
        if (echoGain > 0.01f) {
            for (i in 0 until samples) {
                cap[i] -= echoGain * hist[offset + i - echoDelay]
            }
        }
    }

    private fun softClip(x: Float): Float {
        val ax = abs(x)
        if (ax <= 0.7f) return x
        val sign = if (x < 0f) -1f else 1f
        return sign * (0.7f + 0.25f * tanh((ax - 0.7f) / 0.25f))
    }
}

/** Desktop webcam capture via an external `ffmpeg` process.
 *
 * Plain JDK has no camera API and the desktop bundle has no camera library, so
 * this spawns `ffmpeg` to read a device as raw yuv420p, scales it to 160x120,
 * and delivers I420 frames at up to 5 fps.
 *
 * Input selection:
 *  - Linux: `-f v4l2 -i <device>`; device defaults to `/dev/video0`.
 *  - macOS: `-f avfoundation -framerate 15 -i <device>`; device defaults to `0:none`.
 *  - Windows: `-f dshow -i video=<name>`; device comes from NODEXA_CAMERA_DEVICE
 *    or the first video device reported by `ffmpeg -list_devices true`.
 * `NODEXA_CAMERA_DEVICE` overrides the device string/path on any OS and
 * `NODEXA_FFMPEG` overrides the ffmpeg binary path.
 *
 * Returns false if ffmpeg cannot start, the Linux device node does not exist,
 * or ffmpeg exits/fails before producing a frame during the short warm-up.
 */
internal object DesktopCallCamera {
    private const val WIDTH = 160
    private const val HEIGHT = 120
    private const val Y_SIZE = WIDTH * HEIGHT
    private const val UV_SIZE = (WIDTH / 2) * (HEIGHT / 2)
    private const val FRAME_BYTES = Y_SIZE + UV_SIZE * 2
    private const val FRAME_INTERVAL_MS = 200L
    private const val START_WARMUP_MS = 600L

    private val lock = Any()
    private var process: Process? = null
    private var thread: Thread? = null
    @Volatile private var generation = 0

    fun start(onFrame: (Int, Int, ByteArray, ByteArray, ByteArray) -> Unit): Boolean {
        val firstFrame = CountDownLatch(1)
        val gotFrame = AtomicBoolean(false)
        val proc: Process
        val gen: Int
        synchronized(lock) {
            stopLocked()
            val args = buildCommand() ?: return false
            val started = runCatching {
                ProcessBuilder(args)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start()
            }.getOrNull() ?: return false
            runCatching { started.outputStream.close() }
            proc = started
            gen = ++generation
            process = started
            val reader = Thread({
                runReader(started, gen, firstFrame, gotFrame, onFrame)
            }, "nodexa-camera").apply { isDaemon = true }
            thread = reader
            reader.start()
        }
        val started = firstFrame.await(START_WARMUP_MS, TimeUnit.MILLISECONDS)
        val ok = if (started) gotFrame.get() else proc.isAlive
        if (!ok) {
            synchronized(lock) {
                if (generation == gen) stopLocked() else runCatching { proc.destroy() }
            }
        }
        return ok
    }

    fun stop() {
        synchronized(lock) { stopLocked() }
    }

    private fun stopLocked() {
        generation++
        val activeProc = process
        val activeThread = thread
        process = null
        thread = null
        if (activeProc != null) {
            runCatching { activeProc.destroy() }
            val exited = runCatching { activeProc.waitFor(250, TimeUnit.MILLISECONDS) }.getOrDefault(false)
            if (!exited) runCatching { activeProc.destroyForcibly() }
            runCatching { activeProc.inputStream.close() }
            runCatching { activeProc.errorStream.close() }
        }
        if (activeThread != null && activeThread !== Thread.currentThread()) {
            runCatching { activeThread.interrupt() }
            runCatching { activeThread.join(250) }
        }
    }

    private fun runReader(
        proc: Process,
        gen: Int,
        firstFrame: CountDownLatch,
        gotFrame: AtomicBoolean,
        onFrame: (Int, Int, ByteArray, ByteArray, ByteArray) -> Unit,
    ) {
        var lastFrameAt = 0L
        try {
            val input = proc.inputStream
            val frame = ByteArray(FRAME_BYTES)
            while (generation == gen) {
                var offset = 0
                while (offset < FRAME_BYTES && generation == gen) {
                    val read = runCatching { input.read(frame, offset, FRAME_BYTES - offset) }.getOrDefault(-1)
                    if (read <= 0) {
                        offset = -1
                        break
                    }
                    offset += read
                }
                if (offset < FRAME_BYTES) break
                val now = System.nanoTime()
                if (lastFrameAt != 0L) {
                    val elapsedMs = (now - lastFrameAt) / 1_000_000L
                    if (elapsedMs < FRAME_INTERVAL_MS) {
                        try {
                            Thread.sleep(FRAME_INTERVAL_MS - elapsedMs)
                        } catch (_: InterruptedException) {
                            break
                        }
                        if (generation != gen) break
                    }
                }
                lastFrameAt = System.nanoTime()
                val y = frame.copyOfRange(0, Y_SIZE)
                val u = frame.copyOfRange(Y_SIZE, Y_SIZE + UV_SIZE)
                val v = frame.copyOfRange(Y_SIZE + UV_SIZE, FRAME_BYTES)
                if (gotFrame.compareAndSet(false, true)) firstFrame.countDown()
                runCatching { onFrame(WIDTH, HEIGHT, y, u, v) }
            }
        } finally {
            firstFrame.countDown()
            runCatching { proc.inputStream.close() }
            runCatching { proc.errorStream.close() }
            if (proc.isAlive) runCatching { proc.destroy() }
            synchronized(lock) {
                if (generation == gen) {
                    if (process === proc) process = null
                    if (thread === Thread.currentThread()) thread = null
                }
            }
        }
    }

    private fun buildCommand(): List<String>? {
        val ffmpeg = System.getenv("NODEXA_FFMPEG")?.trim()?.takeIf { it.isNotEmpty() } ?: "ffmpeg"
        val os = (System.getProperty("os.name") ?: "").lowercase()
        val configured = System.getenv("NODEXA_CAMERA_DEVICE")?.trim()?.takeIf { it.isNotEmpty() }
        val inputArgs = when {
            os.contains("win") -> {
                val device = configured?.removeSurrounding("\"") ?: discoverDshowDevice(ffmpeg) ?: return null
                val spec = if (device.startsWith("video=", ignoreCase = true)) {
                    "video=" + device.substring(6).trim().removeSurrounding("\"")
                } else {
                    "video=" + device
                }
                listOf("-f", "dshow", "-i", spec)
            }
            os.contains("mac") || os.contains("darwin") -> {
                val raw = configured?.removeSurrounding("\"") ?: "0"
                val spec = if (raw.contains(':')) raw else "$raw:none"
                listOf("-f", "avfoundation", "-framerate", "15", "-i", spec)
            }
            else -> {
                val device = configured?.removeSurrounding("\"") ?: "/dev/video0"
                if (!File(device).exists()) return null
                listOf("-f", "v4l2", "-i", device)
            }
        }
        return buildList {
            add(ffmpeg)
            add("-nostdin")
            add("-hide_banner")
            add("-loglevel")
            add("error")
            addAll(inputArgs)
            add("-an")
            add("-vf")
            add("scale=$WIDTH:$HEIGHT:flags=fast_bilinear,format=yuv420p,fps=5")
            add("-f")
            add("rawvideo")
            add("-pix_fmt")
            add("yuv420p")
            add("pipe:1")
        }
    }

    private fun discoverDshowDevice(ffmpeg: String): String? = runCatching {
        val proc = ProcessBuilder(ffmpeg, "-hide_banner", "-list_devices", "true", "-f", "dshow", "-i", "dummy")
            .redirectErrorStream(true)
            .start()
        val output = proc.inputStream.bufferedReader().use { it.readText() }
        proc.waitFor(2, TimeUnit.SECONDS)
        if (proc.isAlive) proc.destroy()
        Regex("\"([^\"]+)\"\\s*\\(video\\)").find(output)?.groupValues?.getOrNull(1)
    }.getOrNull()
}
