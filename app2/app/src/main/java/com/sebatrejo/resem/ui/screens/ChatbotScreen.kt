package com.sebatrejo.resem.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.google.firebase.firestore.FirebaseFirestore
import com.sebatrejo.resem.data.RECINTOS_EJEMPLO
import com.sebatrejo.resem.data.Recinto
import com.sebatrejo.resem.data.ReservaCupo
import com.sebatrejo.resem.data.responderConsultaReservas
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatbotScreen(onBack: () -> Unit) {
    val db = remember { FirebaseFirestore.getInstance() }
    var recintos by remember { mutableStateOf(RECINTOS_EJEMPLO) }
    var fechaConsulta by remember { mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Calendar.getInstance().time)) }
    var isLoading by remember { mutableStateOf(false) }
    var answer by remember {
        mutableStateOf("¡Hola! Elige una pregunta frecuente para consultar disponibilidad, cupos cerca del mediodía o cómo agendar.")
    }

    val dateParts = fechaConsulta.split("/").mapNotNull { it.toIntOrNull() }
    val context = LocalContext.current
    val datePicker = remember(fechaConsulta) {
        val selected = Calendar.getInstance()
        if (dateParts.size == 3) selected.set(dateParts[2], dateParts[1] - 1, dateParts[0])
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val calendar = Calendar.getInstance().apply { set(year, month, day) }
                fechaConsulta = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(calendar.time)
            },
            selected.get(Calendar.YEAR),
            selected.get(Calendar.MONTH),
            selected.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
    }

    fun ask(question: String) {
        val text = question.trim()
        if (text.isEmpty() || isLoading) return
        val selectedDate = fechaConsulta
        isLoading = true
        answer = ""
        db.collection("recintos").get().addOnSuccessListener { courtsSnapshot ->
            val stored = courtsSnapshot.documents.associateBy { it.id }
            val currentCourts = recintos.map { sample ->
                val document = stored[sample.id] ?: return@map sample
                sample.copy(
                    estado = document.getString("estado") ?: sample.estado,
                    cuposTotales = (document.getLong("cuposTotales")?.toInt() ?: sample.cuposTotales).coerceAtLeast(1)
                )
            }
            recintos = currentCourts
            db.collection("reservas")
                .whereEqualTo("fecha", selectedDate)
                .get()
                .addOnSuccessListener { snapshot ->
                    val reservations = snapshot.documents.mapNotNull { document ->
                        val courtId = document.getString("recintoId") ?: return@mapNotNull null
                        val time = document.getString("hora") ?: return@mapNotNull null
                        courtId to ReservaCupo(time, document.getString("estado") ?: "")
                    }.groupBy({ it.first }, { it.second })
                    answer = responderConsultaReservas(text, currentCourts, reservations, selectedDate)
                    isLoading = false
                }
                .addOnFailureListener {
                    answer = "No pude consultar Firestore. Revisa tu conexión e inténtalo de nuevo."
                    isLoading = false
                }
        }.addOnFailureListener {
            db.collection("reservas")
                .whereEqualTo("fecha", selectedDate)
                .get()
                .addOnSuccessListener { snapshot ->
                    val reservations = snapshot.documents.mapNotNull { document ->
                        val courtId = document.getString("recintoId") ?: return@mapNotNull null
                        val time = document.getString("hora") ?: return@mapNotNull null
                        courtId to ReservaCupo(time, document.getString("estado") ?: "")
                    }.groupBy({ it.first }, { it.second })
                    answer = responderConsultaReservas(text, recintos, reservations, selectedDate)
                    isLoading = false
                }
                .addOnFailureListener {
                    answer = "No pude consultar la disponibilidad. Revisa tu conexión e inténtalo de nuevo."
                    isLoading = false
                }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Asistente de reservas", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OutlinedButton(onClick = { datePicker.show() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.DateRange, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Consultar fecha: $fechaConsulta")
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(answer, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Preguntas frecuentes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        listOf("¿Qué canchas están disponibles?", "¿Qué cupos hay cerca de las 12?", "¿Cómo puedo agendar?").forEach { example ->
                            OutlinedButton(onClick = { ask(example) }, modifier = Modifier.fillMaxWidth(), enabled = !isLoading) {
                                Text(example)
                            }
                        }
                    }
                }
                if (isLoading) item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}