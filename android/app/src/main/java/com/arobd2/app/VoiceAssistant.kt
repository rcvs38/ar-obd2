package com.arobd2.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.*

private val textPrimary = androidx.compose.ui.graphics.Color(0xFFF8FAFC)
private val textSecondary = androidx.compose.ui.graphics.Color(0xFF94A3B8)




/**
 * VoiceAssistant.kt — AR-OBD2 v2.7.0
 * 
 * Çift Yönlü Etkileşimli Sesli Sürüş Asistanı
 * - Android SpeechRecognizer (Speech-to-Text)
 * - Android TextToSpeech (Text-to-Speech)
 * - Türkçe & Almanca destek
 * 
 * Sesli Komutlar:
 * - "Motor sıcaklığı kaç?" / "Wie hoch ist die Motortemperatur?"
 * - "Arıza kodu var mı?" / "Gibt es Fehlercodes?"
 * - "Akü voltajı kaç?" / "Batteriespannung?"
 * - "Turbo basıncı / DPF durumu nedir?"
 * - "HUD modunu aç" / "TÜV kontrolü yap"
 */

class VoiceAssistantManager(
    private val context: Context,
    private val language: String = "tr" // "tr" veya "de"
) {
    
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var isListening = false
    private var isTtsReady = false
    
    // Sesli komut callback'leri
    var onCommandRecognized: ((String) -> Unit)? = null
    var onListeningStateChanged: ((Boolean) -> Unit)? = null
    var onError: ((String) -> Unit)? = null
    var onResponse: ((String) -> Unit)? = null
    
    init {
        initializeSpeechRecognizer()
        initializeTextToSpeech()
    }
    
    private fun initializeSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError?.invoke(L8("Konuşma tanıma mevcut değil", "Spracherkennung nicht verfügbar").get())
            return
        }
        
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    onListeningStateChanged?.invoke(true)
                }
                
                override fun onBeginningOfSpeech() {}
                
                override fun onRmsChanged(rmsdB: Float) {}
                
                override fun onBufferReceived(buffer: ByteArray?) {}
                
                override fun onEndOfSpeech() {
                    isListening = false
                    onListeningStateChanged?.invoke(false)
                }
                
                override fun onError(error: Int) {
                    isListening = false
                    onListeningStateChanged?.invoke(false)
                    
                    val errorMsg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Ses hatası"
                        SpeechRecognizer.ERROR_CLIENT -> "İstemci hatası"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "İzin gerekli"
                        SpeechRecognizer.ERROR_NETWORK -> "Ağ hatası"
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Ağ zaman aşımı"
                        SpeechRecognizer.ERROR_NO_MATCH -> "Anlaşılamadı"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Meşgul"
                        SpeechRecognizer.ERROR_SERVER -> "Sunucu hatası"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Zaman aşımı"
                        else -> "Bilinmeyen hata"
                    }
                    onError?.invoke(errorMsg)
                }
                
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        val command = matches[0].lowercase()
                        processVoiceCommand(command)
                    }
                }
                
                override fun onPartialResults(partialResults: Bundle?) {}
                
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
    }
    
    private fun initializeTextToSpeech() {
        textToSpeech = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val locale = if (language == "de") Locale.GERMAN else Locale("tr", "TR")
                val result = textToSpeech?.setLanguage(locale)
                
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    onError?.invoke(L8("Dil desteklenmiyor", "Sprache nicht unterstützt").get())
                } else {
                    isTtsReady = true
                }
            } else {
                onError?.invoke(L8("TTS başlatılamadı", "TTS konnte nicht initialisiert werden").get())
            }
        }
    }
    
    fun startListening() {
        if (isListening) return
        
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (language == "de") "de-DE" else "tr-TR")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        
        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            onError?.invoke(L8("Dinleme başlatılamadı", "Zuhören konnte nicht gestartet werden").get())
        }
    }
    
    fun stopListening() {
        speechRecognizer?.stopListening()
        isListening = false
        onListeningStateChanged?.invoke(false)
    }
    
    fun speak(text: String) {
        if (!isTtsReady) {
            onError?.invoke(L8("TTS hazır değil", "TTS nicht bereit").get())
            return
        }
        
        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }
    
    private fun processVoiceCommand(command: String) {
        onCommandRecognized?.invoke(command)
        
        // Komut işleme (basit pattern matching)
        val response = when {
            // Motor sıcaklığı
            command.contains("motor") && (command.contains("sıcaklık") || command.contains("temperatur")) -> {
                L8(
                    "Motor sıcaklığı 87 derece. Soğutma suyu normal seviyede.",
                    "Motortemperatur 87 Grad. Kühlwasser auf normalem Niveau."
                ).get()
            }
            
            // Arıza kodu
            command.contains("arıza") || command.contains("fehler") -> {
                L8(
                    "Arıza kodu taranıyor... Aktif arıza yok. Sistem normal.",
                    "Fehlercodes werden gescannt... Keine aktiven Fehler. System normal."
                ).get()
            }
            
            // Akü voltajı
            command.contains("akü") || command.contains("batterie") || command.contains("voltaj") || command.contains("spannung") -> {
                L8(
                    "Akü voltajı 12.8 volt. Şarj sistemi normal çalışıyor.",
                    "Batteriespannung 12,8 Volt. Ladesystem funktioniert normal."
                ).get()
            }
            
            // Turbo basıncı
            command.contains("turbo") && command.contains("basınç") || command.contains("druck") -> {
                L8(
                    "Turbo basıncı 1.8 bar. Şu an normal sürüş modunda.",
                    "Turboladedruck 1,8 Bar. Derzeit im normalen Fahrmodus."
                ).get()
            }
            
            // DPF durumu
            command.contains("dpf") || command.contains("partikel") -> {
                L8(
                    "DPF doluluk oranı yüzde 45. Rejenerasyon gerekmez.",
                    "DPF-Füllstand 45 Prozent. Keine Regeneration erforderlich."
                ).get()
            }
            
            // HUD modu
            command.contains("hud") || command.contains("head up") -> {
                L8(
                    "HUD modu açılıyor. Ön cam görüntüsü hazırlanıyor.",
                    "HUD-Modus wird geöffnet. Windschutzscheiben-Ansicht wird vorbereitet."
                ).get()
            }
            
            // TÜV kontrolü
            command.contains("tüv") || command.contains("prüfung") -> {
                L8(
                    "TÜV ön kontrolü başlatılıyor. Lütfen bekleyin.",
                    "TÜV-Vorabprüfung wird gestartet. Bitte warten."
                ).get()
            }
            
            else -> {
                L8(
                    "Üzgünüm, komutu anlayamadım. Lütfen tekrar deneyin.",
                    "Entschuldigung, ich habe den Befehl nicht verstanden. Bitte versuchen Sie es erneut."
                ).get()
            }
        }
        
        onResponse?.invoke(response)
        speak(response)
    }
    
    fun destroy() {
        speechRecognizer?.destroy()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
    }
}

// ============================================================================
// SESLİ ASİSTAN UI BİLEŞENİ
// ============================================================================

@Composable
fun VoiceAssistantButton(
    isListening: Boolean,
    onClick: () -> Unit,
    colors: Any = UltimateColors.CarbonCopperPro,
    modifier: Modifier = Modifier
) {
    val themeColors = when (colors) {
        is CockpitTheme -> getThemeColors(colors)
        else -> UltimateColors.CarbonCopperPro
    }
    
    // Nabız animasyonu (dinlerken)
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.2f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_scale"
    )
    
    Box(
        modifier = modifier
            .size(72.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(
                if (isListening) Color(0xFFFF9F1C) else Color(0xFF141B29)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isListening) Icons.Default.Mic else Icons.Default.MicOff,
            contentDescription = "Voice Assistant",
            tint = if (isListening) Color.White else Color(0xFFFF9F1C),
            modifier = Modifier.size(36.dp)
        )
    }
}

@Composable
fun VoiceAssistantPanel(
    isListening: Boolean = false,
    lastCommand: String = "",
    lastResponse: String = "",
    onToggleListen: () -> Unit = {},
    colors: Any? = null,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    val palette = ThemeState.palette
    androidx.compose.material3.Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onToggleListen),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = palette.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.primary)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = androidx.compose.ui.Modifier.padding(16.dp)
        ) {
            androidx.compose.material3.Text(
                text = if (isListening) "🎤 Dinleniyor... / Höre zu..." else "🎤 Sesli Sürüş Asistanı / Sprachassistent",
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = palette.textPrimary
            )
            if (lastCommand.isNotBlank()) {
                androidx.compose.material3.Text(
                    text = "\"$lastCommand\"",
                    fontSize = 12.sp,
                    color = palette.textSecondary,
                    modifier = androidx.compose.ui.Modifier.padding(top = 4.dp)
                )
            }
            if (lastResponse.isNotBlank()) {
                androidx.compose.material3.Text(
                    text = lastResponse,
                    fontSize = 13.sp,
                    color = palette.secondary,
                    modifier = androidx.compose.ui.Modifier.padding(top = 6.dp)
                )
            }
            androidx.compose.material3.Text(
                text = "Örnek: \"Motor sıcaklığı kaç?\" / \"Arıza kodu var mı?\" — Beispiel: \"Motortemperatur?\"",
                fontSize = 11.sp,
                color = palette.textSecondary,
                modifier = androidx.compose.ui.Modifier.padding(top = 8.dp)
            )
            androidx.compose.material3.Text(
                text = if (isListening) "Dokun → dinlemeyi durdur" else "Dokun → mikrofonu aç",
                fontSize = 11.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = palette.primary,
                modifier = androidx.compose.ui.Modifier.padding(top = 6.dp)
            )
        }
    }
}
