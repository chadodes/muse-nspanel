package dev.cameronpak.muser1.transport

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class PayloadDiagnosticsTest {
    @Test fun textOnlyPayloadReportsNoMediaOrAudioAndLeaksNoContent() {
        val json = JSONObject("""{"type":"event","seq":7,"event":"message.assistant","payload":{
            "id":"secret-id-value","display_text":"Private reply words here","display_text_ready":true,
            "transcript":{"messages":[{"role":"assistant","content":[{"type":"text","text":"Private reply"}]}]}}}""")
        val summary = PayloadDiagnostics.summarize("message.assistant", json)
        assertFalse(summary.mediaFound)
        assertFalse(summary.audioFound)
        assertTrue(summary.text.contains("display_text:str(24)"))
        assertTrue(summary.text.contains("type:str(4)=text"))
        assertFalse(summary.text.contains("Private"))
        assertFalse(summary.text.contains("secret-id-value"))
    }

    @Test fun imageAndAudioFieldsAreFlaggedByKeyAndTypeOnly() {
        val json = JSONObject("""{"payload":{"id":"x","attachments":[{"type":"image","url":"https://example.invalid/a?token=SECRET"}],
            "audio":{"mime_type":"audio/mpeg","stream_url":"https://example.invalid/b?token=SECRET"}}}""")
        val summary = PayloadDiagnostics.summarize("message.assistant", json)
        assertTrue(summary.mediaFound)
        assertTrue(summary.audioFound)
        assertTrue(summary.audioPaths.any { it.contains("audio") })
        assertFalse(summary.text.contains("SECRET"))
        assertFalse(summary.text.contains("example.invalid"))
    }

    @Test fun userVoiceNoteEventDoesNotCountAsServerAudio() {
        val json = JSONObject("""{"payload":{"display_text":"[Voice note]","audio_file":"voice_note.wav"}}""")
        val summary = PayloadDiagnostics.summarize("message.user", json)
        assertFalse(summary.mediaFound)
        assertFalse(summary.audioFound)
        assertTrue(summary.audioPaths.isEmpty())
    }

    @Test fun streamSummaryFlagsAudioContentTypeWithoutHeaderValues() {
        val summary = PayloadDiagnostics.streamSummary(
            "/chat/audio?token=SECRET", 200,
            listOf("content-type" to "audio/mpeg", "x-secret" to "SECRET"), 12345)
        assertTrue(summary.audioFound)
        assertTrue(summary.text.contains("content-type=audio/mpeg"))
        assertFalse(summary.text.contains("SECRET"))
    }
}
