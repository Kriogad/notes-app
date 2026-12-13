package ru.notes.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import java.util.Locale

/**
 * Голос с рабочего стола и главного экрана: распознавание, проверка и сохранение.
 * EXTRA_VOICE_TO — id заметки, куда добавить пункты; без него создаётся новая заметка.
 */
class VoiceActivity : ComponentActivity() {
    private var transcript: String? = null
    private val voice = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val text = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (text.isNullOrBlank()) finish() else review(NumberWords.convert(text))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.getString("transcript")?.let { review(it); return }
        if (savedInstanceState != null) return
        val to = intent.getLongExtra(EXTRA_VOICE_TO, -1)
        val prompt = Notes.get(to)?.let { "Добавить в «${it.displayTitle}»" } ?: "Новая заметка"
        try {
            voice.launch(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                    .putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            )
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Голосовой ввод недоступен на этом устройстве", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("transcript", transcript)
    }

    private fun review(text: String) {
        transcript = text
        val target = intent.getLongExtra(EXTRA_VOICE_TO, -1)
        setContent {
            NotesTheme {
                Surface(Modifier.fillMaxSize()) {
                    val draft = remember(text) {
                        (if (target == -1L) listOf(text) else splitItems(text)).map(DateParser::item)
                    }
                    VoiceReview(draft, onDismiss = ::finish) { confirmed ->
                        if (target == -1L) {
                            val item = confirmed.single()
                            Notes.upsert(Note(
                                System.currentTimeMillis(), text = item.text.replaceFirstChar { it.uppercase() },
                                urgent = item.urgent, remindAt = item.remindAt, repeat = item.repeat,
                            ))
                        } else {
                            val note = Notes.get(target)
                            if (note != null) {
                                val (urgent, rest) = confirmed.partition { it.urgent }
                                Notes.upsert(note.copy(
                                    items = urgent + note.items.filter { it.text.isNotBlank() } + rest,
                                    updated = System.currentTimeMillis(),
                                ))
                            } else {
                                Toast.makeText(this, "Заметка больше недоступна", Toast.LENGTH_LONG).show()
                            }
                        }
                        finish()
                    }
                }
            }
        }
    }
}
