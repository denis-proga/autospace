package com.autospace.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import autospace.app.shared.generated.resources.Res
import autospace.app.shared.generated.resources.autospace_logo
import org.jetbrains.compose.resources.painterResource

internal enum class StartupStatus { Connecting, Unavailable, Ready }

private data class StartupQuestion(val text: String, val options: List<String>, val correct: Int, val explanation: String)

private data class StartupCopy(
    val connecting: String,
    val unavailable: String,
    val ready: String,
    val retry: String,
    val open: String,
    val practice: String,
    val correct: String,
    val incorrect: String,
    val next: String,
    val restart: String,
    val questions: List<StartupQuestion>
)

@Composable
internal fun StartupScreen(
    language: Language,
    status: StartupStatus,
    onQuizStarted: () -> Unit,
    onRetry: () -> Unit,
    onContinue: () -> Unit
) {
    val copy = remember(language) { startupCopy(language) }
    var index by remember { mutableStateOf(0) }
    var answer by remember { mutableStateOf<Int?>(null) }
    val question = copy.questions[index]
    val bodyColor = Color(0xFFDCE2FA)

    Box(modifier = Modifier.fillMaxSize()) {
        SceneBackground(dim = 0.58f)
        Column(
            modifier = Modifier.align(Alignment.TopCenter).widthIn(max = 540.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(painterResource(Res.drawable.autospace_logo), contentDescription = null, modifier = Modifier.size(52.dp))
                Text("AutoSpace", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 26.sp)
            }
            DashPanel(padding = 16.dp) {
                val message = when (status) {
                    StartupStatus.Connecting -> copy.connecting
                    StartupStatus.Unavailable -> copy.unavailable
                    StartupStatus.Ready -> copy.ready
                }
                Text(
                    message,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
                when (status) {
                    StartupStatus.Connecting -> LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        color = Brand.Yellow,
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )
                    StartupStatus.Unavailable -> TextButton(onClick = onRetry) {
                        Text(copy.retry, color = Brand.Yellow)
                    }
                    StartupStatus.Ready -> Button(
                        onClick = onContinue,
                        modifier = Modifier.padding(top = 12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Brand.Yellow, contentColor = Color(0xFF171632))
                    ) { Text(copy.open) }
                }
            }
            DashPanel(padding = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${copy.practice} · ${index + 1}/${copy.questions.size}", color = Brand.Yellow, fontSize = 13.sp)
                    Text(question.text, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    question.options.forEachIndexed { optionIndex, text ->
                        val color = when {
                            answer == null -> Color.White
                            optionIndex == question.correct -> Color(0xFF91F1BA)
                            optionIndex == answer -> Color(0xFFFFB8BF)
                            else -> bodyColor
                        }
                        OutlinedButton(
                            enabled = answer == null,
                            onClick = {
                                answer = optionIndex
                                onQuizStarted()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text, color = color, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    if (answer != null) {
                        Text(
                            "${if (answer == question.correct) copy.correct else copy.incorrect} ${question.explanation}",
                            color = bodyColor,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        TextButton(onClick = {
                            index = (index + 1) % copy.questions.size
                            answer = null
                        }) { Text(if (index + 1 < copy.questions.size) copy.next else copy.restart, color = Brand.Yellow) }
                    }
                }
            }
        }
    }
}

private fun startupCopy(language: Language): StartupCopy = when (language) {
    Language.RUSSIAN -> StartupCopy(
        "Подключаемся к AutoSpace", "Сервер пока не отвечает. Повторяем подключение.", "AutoSpace готов",
        "Повторить сейчас", "Открыть AutoSpace", "Тренировка без сети", "Верно.", "Почти.", "Следующий вопрос", "Начать заново",
        listOf(
            StartupQuestion("Когда нужно пристегнуться в машине?", listOf("Перед началом движения", "После выезда со двора"), 0,
                "Пристегнитесь до того, как автомобиль тронется."),
            StartupQuestion("Во время движения пришло сообщение. Как поступить?", listOf("Быстро прочитать", "Прочитать после безопасной парковки"), 1,
                "Телефон отвлекает от дороги. Сообщение может подождать.")
        )
    )
    Language.ENGLISH -> StartupCopy(
        "Connecting to AutoSpace", "The server is taking a while. We’re retrying.", "AutoSpace is ready",
        "Retry now", "Open AutoSpace", "Offline practice", "Correct.", "Almost.", "Next question", "Start over",
        listOf(
            StartupQuestion("When should you buckle your seat belt?", listOf("Before moving off", "After leaving the car park"), 0,
                "Buckle up before the vehicle starts moving."),
            StartupQuestion("You receive a message while driving. What should you do?", listOf("Read it quickly", "Read it after parking safely"), 1,
                "A phone takes your attention off the road. The message can wait.")
        )
    )
    Language.SPANISH -> StartupCopy(
        "Conectando con AutoSpace", "El servidor tarda en responder. Estamos reintentando.", "AutoSpace está listo",
        "Reintentar ahora", "Abrir AutoSpace", "Práctica sin conexión", "Correcto.", "Casi.", "Siguiente pregunta", "Volver a empezar",
        listOf(
            StartupQuestion("¿Cuándo debes abrocharte el cinturón?", listOf("Antes de iniciar la marcha", "Después de salir del aparcamiento"), 0,
                "Abróchate el cinturón antes de que el coche se ponga en movimiento."),
            StartupQuestion("Recibes un mensaje mientras conduces. ¿Qué debes hacer?", listOf("Leerlo rápidamente", "Leerlo tras aparcar en un lugar seguro"), 1,
                "El móvil distrae de la carretera. El mensaje puede esperar.")
        )
    )
    Language.GERMAN -> StartupCopy(
        "Verbindung zu AutoSpace wird hergestellt", "Der Server antwortet noch nicht. Wir versuchen es erneut.", "AutoSpace ist bereit",
        "Jetzt erneut versuchen", "AutoSpace öffnen", "Offline-Übung", "Richtig.", "Fast.", "Nächste Frage", "Nochmal beginnen",
        listOf(
            StartupQuestion("Wann solltest du dich anschnallen?", listOf("Vor dem Anfahren", "Nach dem Verlassen des Parkplatzes"), 0,
                "Lege den Gurt an, bevor sich das Fahrzeug bewegt."),
            StartupQuestion("Während der Fahrt kommt eine Nachricht. Was solltest du tun?", listOf("Die Nachricht schnell lesen", "Erst nach sicherem Parken lesen"), 1,
                "Das Handy lenkt vom Verkehr ab. Die Nachricht kann warten.")
        )
    )
    Language.UKRAINIAN -> StartupCopy(
        "Підключаємося до AutoSpace", "Сервер поки не відповідає. Повторюємо підключення.", "AutoSpace готовий",
        "Повторити зараз", "Відкрити AutoSpace", "Тренування без мережі", "Правильно.", "Майже.", "Наступне питання", "Почати спочатку",
        listOf(
            StartupQuestion("Коли потрібно пристебнути пасок безпеки?", listOf("Перед початком руху", "Після виїзду з паркінгу"), 0,
                "Пристебніться до того, як авто рушить."),
            StartupQuestion("Під час руху надійшло повідомлення. Що робити?", listOf("Швидко прочитати", "Прочитати після безпечного паркування"), 1,
                "Телефон відволікає від дороги. Повідомлення може зачекати.")
        )
    )
}
