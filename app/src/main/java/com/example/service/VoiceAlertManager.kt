package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import com.example.data.model.Order
import com.example.data.model.VoiceLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class VoiceAlertManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var tts: TextToSpeech? = null

    private val _ttsReady = MutableStateFlow(false)
    val ttsReady: StateFlow<Boolean> = _ttsReady.asStateFlow()

    private val _bengaliAvailable = MutableStateFlow(false)
    val bengaliAvailable: StateFlow<Boolean> = _bengaliAvailable.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                _ttsReady.value = true
                checkBengaliAvailability()
                tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }
                })
            } else {
                _ttsReady.value = false
            }
        }
    }

    private fun checkBengaliAvailability() {
        val engine = tts ?: return
        val inRes = engine.isLanguageAvailable(Locale.forLanguageTag("bn-IN"))
        val bdRes = engine.isLanguageAvailable(Locale.forLanguageTag("bn-BD"))
        val genericRes = engine.isLanguageAvailable(Locale.forLanguageTag("bn"))
        _bengaliAvailable.value = listOf(inRes, bdRes, genericRes).any {
            it == TextToSpeech.LANG_AVAILABLE ||
                it == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                it == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
        }
    }

    fun buildAnnouncementText(order: Order, language: VoiceLanguage): String {
        val itemsSummary = order.items.joinToString(", ") { item ->
            "${item.quantity} ${item.name}"
        }
        return if (language == VoiceLanguage.BENGALI && _bengaliAvailable.value) {
            "${order.tableDisplayName}-এ নতুন অর্ডার এসেছে। $itemsSummary।"
        } else {
            val formattedItems = when (order.items.size) {
                0 -> "items"
                1 -> "${order.items[0].quantity} ${order.items[0].name}"
                else -> {
                    val last = order.items.last()
                    val head = order.items.dropLast(1).joinToString(", ") { "${it.quantity} ${it.name}" }
                    "$head and ${last.quantity} ${last.name}"
                }
            }
            "New order on ${order.tableDisplayName}. $formattedItems."
        }
    }

    fun announceOrder(
        order: Order,
        language: VoiceLanguage,
        speed: Float
    ) {
        val message = buildAnnouncementText(order, language)
        playChimeThenSpeak(message, language, speed)
    }

    fun testVoice(
        restaurantName: String,
        language: VoiceLanguage,
        speed: Float
    ) {
        val message = if (language == VoiceLanguage.BENGALI && _bengaliAvailable.value) {
            "$restaurantName ভয়েস অ্যালার্ট সক্রিয় আছে। টেবিল ৩-এ ২ টি চিকেন বিরিয়ানি এবং ১ টি কোল্ড কফি।"
        } else {
            "Voice alerts active for $restaurantName. New order on Table 3. 2 Chicken Biryani and 1 Cold Coffee."
        }
        playChimeThenSpeak(message, language, speed)
    }

    fun playChimeThenSpeak(
        message: String,
        language: VoiceLanguage,
        speed: Float
    ) {
        scope.launch {
            playPleasantChime()
            delay(180)
            speak(message, language, speed)
        }
    }

    private fun speak(message: String, language: VoiceLanguage, speed: Float) {
        val engine = tts ?: return
        if (!_ttsReady.value) return

        val targetLocale = when {
            language == VoiceLanguage.BENGALI && _bengaliAvailable.value -> {
                val bnIn = Locale.forLanguageTag("bn-IN")
                if (engine.isLanguageAvailable(bnIn) >= TextToSpeech.LANG_AVAILABLE) bnIn
                else Locale.forLanguageTag("bn-BD")
            }
            else -> {
                val enIn = Locale.forLanguageTag("en-IN")
                if (engine.isLanguageAvailable(enIn) >= TextToSpeech.LANG_AVAILABLE) enIn
                else Locale.US
            }
        }
        engine.language = targetLocale
        engine.setSpeechRate(speed.coerceIn(0.6f, 1.8f))
        engine.setPitch(1.02f)

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        engine.setAudioAttributes(audioAttrs)

        val utteranceId = "bistro_${System.currentTimeMillis()}"
        engine.speak(message, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    /**
     * Synthesizes a pleasant warm two-tone bell chime (E5 -> G#5 -> B5) using PCM AudioTrack
     * with exponential decay so no external audio file is required.
     */
    private fun playPleasantChime() {
        runCatching {
            val sampleRate = 22050
            val notes = listOf(
                Triple(659.25, 0.0, 0.34),  // E5
                Triple(830.61, 0.14, 0.36), // G#5
                Triple(987.77, 0.28, 0.48)  // B5
            )
            val totalDurationSec = 0.85
            val numSamples = (sampleRate * totalDurationSec).toInt()
            val samples = ShortArray(numSamples)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                var value = 0.0
                for ((freq, start, dur) in notes) {
                    val localT = t - start
                    if (localT >= 0.0 && localT <= dur) {
                        val envelope = (1.0 - exp(-localT * 60.0)) * exp(-localT * 7.2)
                        val wave = sin(2.0 * PI * freq * localT) + 0.22 * sin(2.0 * PI * freq * 2.0 * localT)
                        value += wave * envelope * 0.38
                    }
                }
                samples[i] = (value.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(720)
            track.stop()
            track.release()
        }
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
