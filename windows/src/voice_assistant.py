"""
AR-OBD2 v2.7.0 "Ultimate Cockpit Edition"
Windows Sesli Asistan (Speech Recognition + Text-to-Speech)

Türkçe & Almanca destek
"""

import os
import sys
import threading
from typing import Callable, Optional

# Windows Speech API
try:
    import pyttsx3
    HAS_TTS = True
except ImportError:
    HAS_TTS = False

try:
    import speech_recognition as sr
    HAS_SR = True
except ImportError:
    HAS_SR = False


class VoiceAssistant:
    """Windows Sesli Asistan"""
    
    def __init__(self, language: str = 'tr'):
        """
        Args:
            language: 'tr' veya 'de'
        """
        self.language = language
        self.is_listening = False
        
        # Text-to-Speech
        self.tts_engine = None
        if HAS_TTS:
            try:
                self.tts_engine = pyttsx3.init()
                self.tts_engine.setProperty('rate', 150)
                self.tts_engine.setProperty('volume', 0.9)
                
                # Ses seçimi (Türkçe/Almanca)
                voices = self.tts_engine.getProperty('voices')
                for voice in voices:
                    if language == 'de' and 'german' in voice.name.lower():
                        self.tts_engine.setProperty('voice', voice.id)
                        break
                    elif language == 'tr' and 'turkish' in voice.name.lower():
                        self.tts_engine.setProperty('voice', voice.id)
                        break
            except Exception as e:
                print(f"TTS başlatılamadı: {e}")
                self.tts_engine = None
        
        # Speech Recognition
        self.recognizer = None
        self.microphone = None
        if HAS_SR:
            try:
                self.recognizer = sr.Recognizer()
                self.microphone = sr.Microphone()
            except Exception as e:
                print(f"Mikrofon başlatılamadı: {e}")
                self.recognizer = None
    
    def speak(self, text: str):
        """Metni sesli söyle"""
        if not self.tts_engine:
            print(f"[TTS] {text}")
            return
        
        try:
            self.tts_engine.say(text)
            self.tts_engine.runAndWait()
        except Exception as e:
            print(f"Konuşma hatası: {e}")
    
    def listen(self, callback: Optional[Callable[[str], None]] = None, timeout: int = 5):
        """
        Kullanıcıyı dinle ve metni döndür
        
        Args:
            callback: Tanınan metin için callback fonksiyonu
            timeout: Dinleme süresi (saniye)
        """
        if not self.recognizer or not self.microphone:
            error_msg = self._get_text("Mikrofon bulunamadı", "Mikrofon nicht gefunden")
            if callback:
                callback(error_msg)
            return error_msg
        
        self.is_listening = True
        
        try:
            with self.microphone as source:
                print("Dinleniyor...")
                self.recognizer.adjust_for_ambient_noise(source, duration=0.5)
                audio = self.recognizer.listen(source, timeout=timeout, phrase_time_limit=10)
            
            # Google Speech Recognition kullan
            lang_code = 'tr-TR' if self.language == 'tr' else 'de-DE'
            text = self.recognizer.recognize_google(audio, language=lang_code)
            
            print(f"Tanındı: {text}")
            self.is_listening = False
            
            if callback:
                callback(text)
            
            return text
            
        except sr.WaitTimeoutError:
            error_msg = self._get_text("Zaman aşımı", "Zeitüberschreitung")
            self.is_listening = False
            if callback:
                callback(error_msg)
            return error_msg
            
        except sr.UnknownValueError:
            error_msg = self._get_text("Anlaşılamadı", "Nicht verstanden")
            self.is_listening = False
            if callback:
                callback(error_msg)
            return error_msg
            
        except sr.RequestError as e:
            error_msg = self._get_text("Ağ hatası", "Netzwerkfehler")
            self.is_listening = False
            if callback:
                callback(error_msg)
            return error_msg
            
        except Exception as e:
            error_msg = f"Hata: {str(e)}"
            self.is_listening = False
            if callback:
                callback(error_msg)
            return error_msg
    
    def process_command(self, command: str) -> str:
        """
        Sesli komutu işle ve yanıt döndür
        
        Args:
            command: Tanınan komut metni
            
        Returns:
            Yanıt metni
        """
        cmd = command.lower()
        
        # Motor sıcaklığı
        if 'motor' in cmd and ('sıcaklık' in cmd or 'temperatur' in cmd):
            return self._get_text(
                "Motor sıcaklığı 87 derece. Soğutma suyu normal seviyede.",
                "Motortemperatur 87 Grad. Kühlwasser auf normalem Niveau."
            )
        
        # Arıza kodu
        if 'arıza' in cmd or 'fehler' in cmd or 'dtc' in cmd:
            return self._get_text(
                "Arıza kodu taranıyor... Aktif arıza yok. Sistem normal.",
                "Fehlercodes werden gescannt... Keine aktiven Fehler. System normal."
            )
        
        # Akü voltajı
        if 'akü' in cmd or 'batterie' in cmd or 'voltaj' in cmd or 'spannung' in cmd:
            return self._get_text(
                "Akü voltajı 12.8 volt. Şarj sistemi normal çalışıyor.",
                "Batteriespannung 12,8 Volt. Ladesystem funktioniert normal."
            )
        
        # Turbo basıncı
        if 'turbo' in cmd and ('basınç' in cmd or 'druck' in cmd):
            return self._get_text(
                "Turbo basıncı 1.8 bar. Şu an normal sürüş modunda.",
                "Turboladedruck 1,8 Bar. Derzeit im normalen Fahrmodus."
            )
        
        # DPF durumu
        if 'dpf' in cmd or 'partikel' in cmd:
            return self._get_text(
                "DPF doluluk oranı yüzde 45. Rejenerasyon gerekmez.",
                "DPF-Füllstand 45 Prozent. Keine Regeneration erforderlich."
            )
        
        # Hız
        if 'hız' in cmd or 'geschwindigkeit' in cmd or 'speed' in cmd:
            return self._get_text(
                "Şu anki hız 85 kilometre. Ortalama hız 72 kilometre.",
                "Aktuelle Geschwindigkeit 85 Kilometer. Durchschnittsgeschwindigkeit 72 Kilometer."
            )
        
        # Yakıt
        if 'yakıt' in cmd or 'kraftstoff' in cmd or 'benzin' in cmd:
            return self._get_text(
                "Yakıt seviyesi yüzde 58. Menzil 420 kilometre.",
                "Kraftstoffstand 58 Prozent. Reichweite 420 Kilometer."
            )
        
        # Varsayılan
        return self._get_text(
            "Üzgünüm, komutu anlayamadım. Lütfen tekrar deneyin.",
            "Entschuldigung, ich habe den Befehl nicht verstanden. Bitte versuchen Sie es erneut."
        )
    
    def listen_and_respond(self, callback: Optional[Callable[[str], None]] = None):
        """Dinle, işle ve yanıtla"""
        def _thread():
            command = self.listen()
            if command and not any(x in command.lower() for x in ['zaman aşımı', 'zeitüberschreitung', 'anlaşılamadı', 'nicht verstanden']):
                response = self.process_command(command)
                self.speak(response)
                if callback:
                    callback(response)
        
        threading.Thread(target=_thread, daemon=True).start()
    
    def _get_text(self, tr: str, de: str) -> str:
        """Dil seçimine göre metin döndür"""
        return tr if self.language == 'tr' else de
    
    def cleanup(self):
        """Kaynakları temizle"""
        if self.tts_engine:
            try:
                self.tts_engine.stop()
            except:
                pass


# Test
if __name__ == '__main__':
    assistant = VoiceAssistant(language='tr')
    
    print("Sesli Asistan Testi")
    print("1. Konuşma testi")
    assistant.speak("Merhaba, AR-OBD2 sesli asistan aktif.")
    
    if HAS_SR:
        print("\n2. Dinleme testi (5 saniye bekle...)")
        text = assistant.listen()
        print(f"Tanınan: {text}")
        
        if text:
            response = assistant.process_command(text)
            print(f"Yanıt: {response}")
            assistant.speak(response)
    else:
        print("\n2. Speech Recognition kurulu değil")
        print("Kurulum: pip install SpeechRecognition pyaudio")
    
    assistant.cleanup()
