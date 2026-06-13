package ru.diabetes.monitor

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.diabetes.monitor.data.remote.RetrofitClient
import ru.diabetes.monitor.data.remote.models.SurveyRequest

class MainActivity : AppCompatActivity() {
    private lateinit var statusTextView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        statusTextView = TextView(this).apply {
            text = "Отправка опроса\nНажми на экран"
            textSize = 24f
            setTextColor(android.graphics.Color.BLACK)
            setBackgroundColor(android.graphics.Color.WHITE)
            setOnClickListener {
                sendTestSurvey()
            }
        }
        setContentView(statusTextView)
    }

    private fun sendTestSurvey() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val response = RetrofitClient.apiService.submitSurvey(
                    SurveyRequest(
                        sugar_level = 5.6,
                        carbs_grams = 200,
                        calories_burned = 300,
                        feeling = 4,
                        is_morning = true
                    )
                )
                withContext(Dispatchers.Main) {
                    statusTextView.text = "Опрос отправлен!\nКод: ${response.code()}"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    statusTextView.text = "Ошибка: ${e.message}"
                }
            }
        }
    }
}