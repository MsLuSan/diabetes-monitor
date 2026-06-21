package ru.diabetes.monitor.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.diabetes.monitor.data.local.entities.MedicationEntity
import ru.diabetes.monitor.repository.DiabetesRepository
import ru.diabetes.monitor.utils.ReminderScheduler

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMedicationScreen(
    repository: DiabetesRepository,
    onSave: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var dosage by remember { mutableStateOf("") }
    var hour by remember { mutableStateOf("08") }
    var minute by remember { mutableStateOf("00") }
    var resultText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Добавить лекарство") },
                navigationIcon = {
                    IconButton(onClick = onSave) {
                        Text("Отмена")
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
                value = name,
                onValueChange = { name = it },
                label = { Text("Название") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = dosage,
                onValueChange = { dosage = it },
                label = { Text("Дозировка (например, 500 мг)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row {
                OutlinedTextField(
                    value = hour,
                    onValueChange = { if (it.length <= 2) hour = it },
                    label = { Text("Час (0-23)") },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedTextField(
                    value = minute,
                    onValueChange = { if (it.length <= 2) minute = it },
                    label = { Text("Минуты (0-59)") },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val h = hour.toIntOrNull()
                    val m = minute.toIntOrNull()
                    if (name.isNotBlank() && dosage.isNotBlank() && h != null && m != null && h in 0..23 && m in 0..59) {
                        val time = "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
                        val medication = MedicationEntity(
                            name = name,
                            dosage = dosage,
                            time = time,
                            enabled = true
                        )
                        scope.launch {
                            val id = repository.insertMedication(medication)
                            val scheduler = ReminderScheduler(context)
                            scheduler.scheduleReminder(medication.copy(id = id))
                            resultText = "Лекарство добавлено и уведомление запланировано!"
                            onSave()
                        }
                    } else {
                        resultText = "Проверьте корректность данных"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Сохранить")
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(resultText)
        }
    }
}