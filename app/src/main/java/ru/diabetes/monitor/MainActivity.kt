package ru.diabetes.monitor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import kotlinx.coroutines.launch
import ru.diabetes.monitor.data.local.AppDatabase
import ru.diabetes.monitor.data.local.entities.SurveyEntity
import ru.diabetes.monitor.data.remote.RetrofitClient
import ru.diabetes.monitor.data.remote.models.SurveyRequest
import ru.diabetes.monitor.repository.DiabetesRepository
import ru.diabetes.monitor.utils.ReminderScheduler
import ru.diabetes.monitor.ui.*

class MainActivity : ComponentActivity() {
    private lateinit var repository: DiabetesRepository
    private var currentScreen by mutableStateOf<Screen>(Screen.Survey)

    sealed class Screen {
        object Survey : Screen()
        object History : Screen()
        object MedicationList : Screen()
        object AddMedication : Screen()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = AppDatabase.getInstance(this)
        repository = DiabetesRepository(db, RetrofitClient.apiService)

        // Запрашиваем разрешение на уведомления (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }

        // При запуске перепланируем все уведомления
        ReminderScheduler(this).rescheduleAll()

        setContent {
            when (currentScreen) {
                Screen.Survey -> SurveyScreen(
                    repository = repository,
                    onNavigateToHistory = { currentScreen = Screen.History },
                    onNavigateToMedications = { currentScreen = Screen.MedicationList }
                )
                Screen.History -> HistoryScreen(
                    repository = repository,
                    onBack = { currentScreen = Screen.Survey }
                )
                Screen.MedicationList -> MedicationListScreen(
                    repository = repository,
                    onAddMedication = { currentScreen = Screen.AddMedication },
                    onBack = { currentScreen = Screen.Survey }
                )
                Screen.AddMedication -> AddMedicationScreen(
                    repository = repository,
                    onSave = { currentScreen = Screen.MedicationList }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurveyScreen(
    repository: DiabetesRepository,
    onNavigateToHistory: () -> Unit,
    onNavigateToMedications: () -> Unit
) {
    var sugar by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var calories by remember { mutableStateOf("") }
    var feeling by remember { mutableIntStateOf(3) }
    var isMorning by remember { mutableStateOf(true) }
    var resultText by remember { mutableStateOf("Заполните форму и нажмите Отправить") }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Новый опрос") },
                actions = {
                    Button(onClick = onNavigateToHistory) {
                        Text("История")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onNavigateToMedications) {
                        Text("Лекарства")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = sugar,
                onValueChange = { sugar = it },
                label = { Text("Уровень сахара (ммоль/л)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = carbs,
                onValueChange = { carbs = it },
                label = { Text("Углеводы (г)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = calories,
                onValueChange = { calories = it },
                label = { Text("Сожжённые калории") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("Самочувствие: $feeling")
            Slider(
                value = feeling.toFloat(),
                onValueChange = { feeling = it.toInt() },
                valueRange = 1f..5f,
                steps = 4
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row {
                Text("Время суток: ")
                RadioButton(selected = isMorning, onClick = { isMorning = true })
                Text("Утро")
                RadioButton(selected = !isMorning, onClick = { isMorning = false })
                Text("Вечер")
            }
            Spacer(modifier = Modifier.height(16.dp))

            Button(onClick = {
                val sugarValue = sugar.replace(',', '.').trim().toDoubleOrNull() ?: 0.0
                val carbsValue = carbs.toIntOrNull()
                val caloriesValue = calories.toIntOrNull()

                val entity = SurveyEntity(
                    patientId = "1",
                    timestamp = System.currentTimeMillis(),
                    sugarLevel = sugarValue,
                    carbsGrams = carbsValue,
                    caloriesBurned = caloriesValue,
                    feeling = feeling,
                    isMorning = isMorning,
                    synced = false
                )

                scope.launch {
                    val id = repository.insertSurvey(entity)
                    resultText = "Опрос сохранён локально"

                    try {
                        val response = RetrofitClient.apiService.submitSurvey(
                            SurveyRequest(
                                sugar_level = entity.sugarLevel,
                                carbs_grams = entity.carbsGrams,
                                calories_burned = entity.caloriesBurned,
                                feeling = entity.feeling,
                                is_morning = entity.isMorning
                            )
                        )
                        if (response.isSuccessful) {
                            val updatedEntity = entity.copy(id = id, synced = true)
                            repository.updateSurvey(updatedEntity)
                            resultText = "Опрос отправлен на сервер!"
                        } else {
                            resultText = "Сохранено локально, но сервер вернул ошибку ${response.code()}"
                        }
                    } catch (e: Exception) {
                        resultText = "Сохранено локально. Позже будет отправлено."
                    }
                }
            }) {
                Text("Отправить опрос")
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(resultText)
        }
    }
}