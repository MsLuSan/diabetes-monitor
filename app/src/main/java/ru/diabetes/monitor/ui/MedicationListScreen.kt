package ru.diabetes.monitor.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.diabetes.monitor.data.local.entities.MedicationEntity
import ru.diabetes.monitor.data.local.entities.MedicationIntakeEntity
import ru.diabetes.monitor.repository.DiabetesRepository
import ru.diabetes.monitor.utils.ReminderScheduler

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationListScreen(
    repository: DiabetesRepository,
    onAddMedication: () -> Unit,
    onBack: () -> Unit
) {
    var medications by remember { mutableStateOf<List<MedicationEntity>>(emptyList()) }
    var refreshTrigger by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(refreshTrigger) {
        scope.launch {
            medications = repository.getAllMedications()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Мои лекарства") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("Назад")
                    }
                },
                actions = {
                    Button(onClick = { refreshTrigger = !refreshTrigger }) {
                        Text("Обновить")
                    }
                    Button(onClick = onAddMedication) {
                        Text("Добавить")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (medications.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                Text("Нет добавленных лекарств", modifier = Modifier.padding(16.dp))
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(8.dp)
            ) {
                items(medications) { med ->
                    Card(modifier = Modifier.padding(vertical = 4.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(text = med.name, style = MaterialTheme.typography.titleMedium)
                                    Text("Дозировка: ${med.dosage}")
                                    Text("Время: ${med.time}")
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val updated = med.copy(enabled = !med.enabled)
                                            repository.updateMedication(updated)
                                            val scheduler = ReminderScheduler(context)
                                            if (updated.enabled) {
                                                scheduler.scheduleReminder(updated)
                                            } else {
                                                scheduler.cancelReminders(updated.id)
                                            }
                                            refreshTrigger = !refreshTrigger
                                        }
                                    }
                                ) {
                                    Text(if (med.enabled) "Отключить" else "Включить")
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    scope.launch {
                                        val intake = MedicationIntakeEntity(
                                            medicationId = med.id,
                                            scheduledTime = System.currentTimeMillis(),
                                            takenTime = System.currentTimeMillis(),
                                            status = "taken",
                                            synced = false
                                        )
                                        repository.insertIntake(intake)
                                        repository.syncUnsyncedIntakes()
                                        Toast.makeText(context, "Приём отмечен", Toast.LENGTH_SHORT).show()
                                        refreshTrigger = !refreshTrigger
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Принял сейчас", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}