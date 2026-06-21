package ru.diabetes.monitor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.diabetes.monitor.data.local.entities.SurveyEntity
import ru.diabetes.monitor.repository.DiabetesRepository
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(repository: DiabetesRepository, onBack: () -> Unit) {
    var surveys by remember { mutableStateOf<List<SurveyEntity>>(emptyList()) }
    var refreshTrigger by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(refreshTrigger) {
        scope.launch {
            surveys = repository.getAllSurveys()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("История опросов") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("Назад")
                    }
                },
                actions = {
                    Button(onClick = { refreshTrigger = !refreshTrigger }) {
                        Text("Обновить")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            items(surveys) { survey ->
                Card(modifier = Modifier.padding(8.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        val date = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                            .format(Date(survey.timestamp))
                        Text(text = date, style = MaterialTheme.typography.titleMedium)
                        Text("Сахар: ${survey.sugarLevel} ммоль/л")
                        survey.carbsGrams?.let { Text("Углеводы: $it г") }
                        survey.caloriesBurned?.let { Text("Калории: $it") }
                        Text("Самочувствие: ${survey.feeling}/5")
                        Text("Время: ${if (survey.isMorning) "Утро" else "Вечер"}")
                        if (!survey.synced) {
                            Text("⚠️ Не отправлено на сервер", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}