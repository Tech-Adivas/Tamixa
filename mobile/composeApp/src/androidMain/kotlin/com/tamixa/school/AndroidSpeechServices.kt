package com.tamixa.school

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

private const val TAG = "SpeakAndComplete"

/** Narration must finish within this time (protects against an engine that never calls back). */
private const val SPEAK_TIMEOUT_MS = 15_000L
/** Longest single listening session (the recognizer normally ends on its own after silence). */
private const val LISTEN_TIMEOUT_MS = 12_000L
private const val TTS_INIT_TIMEOUT_MS = 5_000L

/**
 * Android [SpeechServices] for the current screen: TextToSpeech for narration (temporary until recorded narration
 * files exist) and SpeechRecognizer for the child's answer. Stops when the app goes to the background and releases
 * both engines when the screen leaves composition.
 */
@Composable
fun rememberAndroidSpeechServices(): SpeechServices {
    val context = LocalContext.current
    val services = remember(context) { AndroidSpeechServices(context.applicationContext) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        services.onPermissionResult(granted)
    }
    services.launchPermission = { launcher.launch(Manifest.permission.RECORD_AUDIO) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, services) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) services.onBackgrounded()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            services.release()
        }
    }
    return services
}

private class AndroidSpeechServices(private val context: Context) : SpeechServices {
    var launchPermission: (() -> Unit)? = null
    private var pendingPermission: ((Boolean) -> Unit)? = null
    private var interruptionListener: (() -> Unit)? = null
    private val main = Handler(Looper.getMainLooper())

    // ---------- TextToSpeech ----------

    private var tts: TextToSpeech? = null
    private var ttsReady: CompletableDeferred<Boolean>? = null
    private val pendingUtterances = ConcurrentHashMap<String, (Boolean) -> Unit>()
    private val utteranceIds = AtomicInteger()

    // ---------- SpeechRecognizer (main thread only) ----------

    private var recognizer: SpeechRecognizer? = null
    private var listening = false

    override val recognitionAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    override fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    override fun requestMicPermission(onResult: (Boolean) -> Unit) {
        if (hasMicPermission()) return onResult(true)
        pendingPermission = onResult
        launchPermission?.invoke() ?: onPermissionResult(false)
    }

    fun onPermissionResult(granted: Boolean) {
        if (!granted) TamixaLog.i(TAG, "Microphone permission denied")
        pendingPermission?.invoke(granted)
        pendingPermission = null
    }

    override suspend fun speak(text: String): Boolean {
        val started = System.currentTimeMillis()
        val engine = ensureTts() ?: return false
        val ready = System.currentTimeMillis()
        val id = "speak_${utteranceIds.incrementAndGet()}"
        val done = withTimeoutOrNull(SPEAK_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                pendingUtterances[id] = { ok -> if (cont.isActive) cont.resume(ok) }
                cont.invokeOnCancellation {
                    pendingUtterances.remove(id)
                    engine.stop()
                }
                val params = Bundle()
                if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, id) != TextToSpeech.SUCCESS) {
                    pendingUtterances.remove(id)
                    if (cont.isActive) cont.resume(false)
                }
            }
        }
        if (done == null) {
            TamixaLog.w(TAG, "Narration timed out")
            engine.stop()
        }
        TamixaLog.d(TAG, "Narration chars=${text.length} ok=$done engineWaitMs=${ready - started} totalMs=${System.currentTimeMillis() - started}")
        return done == true
    }

    private suspend fun ensureTts(): TextToSpeech? {
        val ready = ttsReady ?: CompletableDeferred<Boolean>().also { deferred ->
            ttsReady = deferred
            tts = TextToSpeech(context) { status -> deferred.complete(status == TextToSpeech.SUCCESS) }
        }
        val ok = withTimeoutOrNull(TTS_INIT_TIMEOUT_MS) { ready.await() } == true
        val engine = tts
        if (!ok || engine == null) {
            TamixaLog.w(TAG, "TextToSpeech not available")
            return null
        }
        if (!configured) configure(engine)
        return engine
    }

    private var configured = false

    private fun configure(engine: TextToSpeech) {
        configured = true
        val preferred = listOf(Locale.forLanguageTag(SpeakingLessons.LANGUAGE_TAG), Locale.UK, Locale.US)
        val chosen = preferred.firstOrNull { engine.isLanguageAvailable(it) >= TextToSpeech.LANG_AVAILABLE }
        if (chosen != null) engine.setLanguage(chosen)
        engine.setSpeechRate(0.9f)
        engine.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) { utteranceId?.let { pendingUtterances.remove(it)?.invoke(true) } }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { utteranceId?.let { pendingUtterances.remove(it)?.invoke(false) } }
            override fun onError(utteranceId: String?, errorCode: Int) { utteranceId?.let { pendingUtterances.remove(it)?.invoke(false) } }
            override fun onStop(utteranceId: String?, interrupted: Boolean) { utteranceId?.let { pendingUtterances.remove(it)?.invoke(false) } }
        })
        TamixaLog.i(TAG, "Narration voice language=${chosen?.toLanguageTag() ?: "default"}")
    }

    override suspend fun listen(languageTag: String, onLevel: (Float) -> Unit, onEndOfSpeech: () -> Unit): ListenResult =
        withContext(Dispatchers.Main) {
            if (listening) cancelRecognizer()
            val result = withTimeoutOrNull(LISTEN_TIMEOUT_MS) {
                suspendCancellableCoroutine { cont ->
                    val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also { recognizer = it }
                    fun finish(res: ListenResult) {
                        listening = false
                        if (cont.isActive) cont.resume(res)
                    }
                    r.setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) = Unit
                        override fun onBeginningOfSpeech() = Unit
                        override fun onRmsChanged(rmsdB: Float) = onLevel(((rmsdB + 2f) / 12f).coerceIn(0f, 1f))
                        override fun onBufferReceived(buffer: ByteArray?) = Unit
                        override fun onEndOfSpeech() = onEndOfSpeech()
                        override fun onPartialResults(partialResults: Bundle?) = Unit
                        override fun onEvent(eventType: Int, params: Bundle?) = Unit
                        override fun onError(error: Int) {
                            if (error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                                // The recognizer can be left in a bad state; make a fresh one next time.
                                destroyRecognizer()
                            }
                            finish(mapError(error))
                        }
                        override fun onResults(results: Bundle?) {
                            val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty().filter { it.isNotBlank() }
                            finish(if (heard.isEmpty()) ListenResult.NoMatch else ListenResult.Heard(heard))
                        }
                    })
                    cont.invokeOnCancellation { main.post { cancelRecognizer() } }
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                    }
                    listening = true
                    try {
                        r.startListening(intent)
                    } catch (e: Exception) {
                        TamixaLog.w(TAG, "Could not start listening: ${e::class.simpleName}")
                        destroyRecognizer()
                        finish(ListenResult.Failed("start"))
                    }
                }
            }
            if (result == null) {
                cancelRecognizer()
                ListenResult.Silence
            } else {
                result
            }
        }

    private fun mapError(error: Int): ListenResult = when (error) {
        SpeechRecognizer.ERROR_NO_MATCH -> ListenResult.NoMatch
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> ListenResult.Silence
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> ListenResult.PermissionDenied
        // API 31+: ERROR_LANGUAGE_NOT_SUPPORTED (12), ERROR_LANGUAGE_UNAVAILABLE (13).
        12, 13 -> ListenResult.Unavailable
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER -> ListenResult.Failed("network")
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> ListenResult.Failed("busy")
        SpeechRecognizer.ERROR_AUDIO -> ListenResult.Failed("audio")
        else -> ListenResult.Failed("error_$error")
    }

    private fun cancelRecognizer() {
        if (listening) runCatching { recognizer?.cancel() }
        listening = false
    }

    private fun destroyRecognizer() {
        runCatching { recognizer?.destroy() }
        recognizer = null
        listening = false
    }

    override fun stopAll() {
        runCatching { tts?.stop() }
        pendingUtterances.values.toList().forEach { it(false) }
        pendingUtterances.clear()
        if (Looper.myLooper() == Looper.getMainLooper()) cancelRecognizer() else main.post { cancelRecognizer() }
    }

    override fun setInterruptionListener(listener: (() -> Unit)?) {
        interruptionListener = listener
    }

    fun onBackgrounded() {
        stopAll()
        interruptionListener?.invoke()
    }

    fun release() {
        stopAll()
        main.post { destroyRecognizer() }
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = null
        configured = false
        interruptionListener = null
    }
}
