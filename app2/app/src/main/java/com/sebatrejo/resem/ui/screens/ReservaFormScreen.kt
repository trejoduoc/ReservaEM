package com.sebatrejo.resem.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.sebatrejo.resem.data.BLOQUES_HORARIO
import com.sebatrejo.resem.data.EstadoDisponibilidadDia
import com.sebatrejo.resem.data.ESTADO_DISPONIBLE
import com.sebatrejo.resem.data.ESTADO_NO_DISPONIBLE
import com.sebatrejo.resem.data.ReservaCupo
import com.sebatrejo.resem.data.mapearRecintoFirestore
import com.sebatrejo.resem.data.bloqueEsFuturo
import com.sebatrejo.resem.data.calcularDisponibilidadDia
import com.sebatrejo.resem.data.cuposDisponibles
import com.sebatrejo.resem.data.crearReservaConCupos
import com.sebatrejo.resem.data.esReservaActiva
import com.sebatrejo.resem.data.intervalosDeBloque
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReservaFormScreen(
    recintoNombre: String,
    recintoId: String,
    onReservationComplete: () -> Unit
) {
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()

    var fecha by remember { mutableStateOf<String?>(null) }
    var fechaStr by remember { mutableStateOf<String?>(null) }
    var bloqueSeleccionado by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var reservasFecha by remember { mutableStateOf<List<ReservaCupo>>(emptyList()) }
    var monthAvailability by remember { mutableStateOf<Map<String, EstadoDisponibilidadDia>>(emptyMap()) }
    var calendarLoading by remember { mutableStateOf(true) }
    var calendarError by remember { mutableStateOf(false) }
    var calendarRequestId by remember { mutableIntStateOf(0) }
    var calendarRefreshVersion by remember { mutableIntStateOf(0) }
    var visibleMonthMillis by remember { mutableStateOf(startOfMonthMillis()) }
    var reservaPendienteExistente by remember { mutableStateOf(false) }
    var estadoRecinto by remember { mutableStateOf(ESTADO_NO_DISPONIBLE) }
    var capacidadRecinto by remember { mutableIntStateOf(8) }

    val monthDateKeys = remember(visibleMonthMillis) { calendarDateKeys(visibleMonthMillis) }
    val visibleMonth = remember(visibleMonthMillis) {
        Calendar.getInstance().apply { timeInMillis = visibleMonthMillis }
    }

    DisposableEffect(db, recintoId) {
        val registration = db.collection("recintos").document(recintoId)
            .addSnapshotListener { document, error ->
                if (error != null) {
                    estadoRecinto = ESTADO_NO_DISPONIBLE
                    errorMessage = error.localizedMessage ?: "No se pudo consultar la condición del recinto."
                } else {
                    val recinto = document?.takeIf { it.exists() }
                        ?.let { mapearRecintoFirestore(it.id, it.data.orEmpty()) }
                    estadoRecinto = recinto?.estado ?: ESTADO_NO_DISPONIBLE
                    capacidadRecinto = recinto?.cuposTotales ?: 8
                }
            }
        onDispose { registration.remove() }
    }

    LaunchedEffect(recintoId, visibleMonthMillis, capacidadRecinto, estadoRecinto, calendarRefreshVersion) {
        val requestId = calendarRequestId + 1
        calendarRequestId = requestId
        calendarLoading = true
        calendarError = false
        monthAvailability = emptyMap()

        if (estadoRecinto != ESTADO_DISPONIBLE) {
            monthAvailability = monthDateKeys.associateWith { EstadoDisponibilidadDia.CERRADO }
            calendarLoading = false
            return@LaunchedEffect
        }

        val reservationsByDate = mutableMapOf<String, MutableList<ReservaCupo>>()
        var queryFailed = false
        val chunks = monthDateKeys.chunked(30)
        var remainingChunks = chunks.size

        chunks.forEach { dateChunk ->
            db.collection("reservas")
                .whereEqualTo("recintoId", recintoId)
                .whereIn("fecha", dateChunk)
                .get()
                .addOnSuccessListener { documents ->
                    if (requestId != calendarRequestId) return@addOnSuccessListener
                    documents.documents.forEach { document ->
                        val date = document.getString("fecha") ?: return@forEach
                        val hour = document.getString("hora") ?: return@forEach
                        reservationsByDate.getOrPut(date) { mutableListOf() }
                            .add(ReservaCupo(hour, document.getString("estado") ?: ""))
                    }
                    remainingChunks--
                    if (remainingChunks == 0) {
                        calendarLoading = false
                        if (queryFailed) {
                            calendarError = true
                        } else {
                            monthAvailability = monthDateKeys.associateWith { date ->
                                calcularDisponibilidadDia(
                                    fecha = date,
                                    capacidad = capacidadRecinto,
                                    reservas = reservationsByDate[date].orEmpty(),
                                    estadoRecinto = estadoRecinto
                                )
                            }
                        }
                    }
                }
                .addOnFailureListener {
                    if (requestId != calendarRequestId) return@addOnFailureListener
                    queryFailed = true
                    remainingChunks--
                    if (remainingChunks == 0) {
                        calendarLoading = false
                        calendarError = true
                    }
                }
        }
    }

    // Cargar solicitudes activas del día; los horarios superpuestos comparten los mismos cupos.
    LaunchedEffect(fecha) {
        reservasFecha = emptyList()
        if (fecha != null) {
            db.collection("reservas")
                .whereEqualTo("recintoId", recintoId)
                .whereEqualTo("fecha", fecha)
                .get()
                .addOnSuccessListener { documents ->
                    reservasFecha = documents.mapNotNull { document ->
                        val hora = document.getString("hora") ?: return@mapNotNull null
                        ReservaCupo(hora, document.getString("estado") ?: "")
                    }
                }
                .addOnFailureListener {
                    reservasFecha = emptyList()
                    errorMessage = "No se pudo consultar la disponibilidad. Revisa tu conexión."
                }
        }
    }

    // Verificar si el usuario ya tiene una reserva pendiente para este recinto y fecha
    LaunchedEffect(fecha, bloqueSeleccionado) {
        if (fecha != null && bloqueSeleccionado != null) {
            val userId = auth.currentUser?.uid ?: ""
            db.collection("reservas")
                .whereEqualTo("usuarioId", userId)
                .whereEqualTo("recintoId", recintoId)
                .whereEqualTo("fecha", fecha)
                .whereEqualTo("estado", "PENDIENTE")
                .get()
                .addOnSuccessListener { docs ->
                    val seleccion = bloqueSeleccionado.orEmpty()
                    reservaPendienteExistente = docs.documents.any { document ->
                        val horaExistente = document.getString("hora") ?: return@any false
                        val existentes = intervalosDeBloque(horaExistente)
                        val seleccionados = intervalosDeBloque(seleccion)
                        esReservaActiva(document.getString("estado") ?: "") && existentes.any { existente ->
                            seleccionados.any { elegido -> existente.first < elegido.second && elegido.first < existente.second }
                        }
                    }
                }
        }
    }

    fun changeMonth(amount: Int) {
        val newMonth = Calendar.getInstance().apply {
            timeInMillis = visibleMonthMillis
            add(Calendar.MONTH, amount)
        }
        visibleMonthMillis = startOfMonthMillis(newMonth)
        fecha = null
        fechaStr = null
        bloqueSeleccionado = null
        reservasFecha = emptyList()
        errorMessage = null
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Reservar Recinto", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onReservationComplete) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // Recinto seleccionado
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        CourtIllustration(
                            name = recintoNombre,
                            modifier = Modifier.fillMaxWidth().height(150.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Recinto seleccionado",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = recintoNombre,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (estadoRecinto) {
                                ESTADO_DISPONIBLE -> "Disponible · capacidad de $capacidadRecinto cupos por bloque"
                                "MANTENCION" -> "En mantención · no se aceptan solicitudes"
                                else -> "No disponible · no se aceptan solicitudes"
                            },
                            color = if (estadoRecinto == ESTADO_DISPONIBLE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }

            // Mensajes de error
            item {
                AnimatedVisibility(visible = errorMessage != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = errorMessage ?: "", color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 14.sp)
                        }
                    }
                }
            }

            // Mensajes de éxito
            item {
                AnimatedVisibility(visible = successMessage != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = successMessage ?: "", color = Color(0xFF2E7D32), fontSize = 14.sp)
                        }
                    }
                }
            }

            // Calendario mensual de disponibilidad
            item {
                Text(text = "Paso 1: Selecciona la fecha", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = { changeMonth(-1) },
                                enabled = visibleMonthMillis > startOfMonthMillis() && !isSubmitting
                            ) {
                                Text("‹", style = MaterialTheme.typography.headlineMedium)
                            }
                            Text(
                                text = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("es-CL"))
                                    .format(visibleMonth.time)
                                    .replaceFirstChar { it.uppercase(Locale.forLanguageTag("es-CL")) },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { changeMonth(1) }, enabled = !isSubmitting) {
                                Text("›", style = MaterialTheme.typography.headlineMedium)
                            }
                        }

                        Row {
                            listOf("L", "M", "X", "J", "V", "S", "D").forEach { weekday ->
                                Text(
                                    text = weekday,
                                    modifier = Modifier.weight(1f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val firstDayOffset = (visibleMonth.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
                        val daysInMonth = visibleMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
                        val calendarCellCount = ((firstDayOffset + daysInMonth + 6) / 7) * 7
                        repeat(calendarCellCount / 7) { week ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                repeat(7) { weekdayIndex ->
                                    val day = week * 7 + weekdayIndex - firstDayOffset + 1
                                    if (day !in 1..daysInMonth) {
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f).padding(2.dp))
                                    } else {
                                        val dayCalendar = Calendar.getInstance().apply {
                                            timeInMillis = visibleMonthMillis
                                            set(Calendar.DAY_OF_MONTH, day)
                                        }
                                        val dateKey = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(dayCalendar.time)
                                        val dayState = monthAvailability[dateKey]
                                        val today = Calendar.getInstance().apply {
                                            set(Calendar.HOUR_OF_DAY, 0)
                                            set(Calendar.MINUTE, 0)
                                            set(Calendar.SECOND, 0)
                                            set(Calendar.MILLISECOND, 0)
                                        }
                                        val dayStart = dayCalendar.clone() as Calendar
                                        dayStart.set(Calendar.HOUR_OF_DAY, 0)
                                        dayStart.set(Calendar.MINUTE, 0)
                                        dayStart.set(Calendar.SECOND, 0)
                                        dayStart.set(Calendar.MILLISECOND, 0)
                                        val isPast = dayStart.before(today)
                                        val isSelected = fecha == dateKey
                                        val dayEnabled = !isPast && !isSubmitting && !calendarLoading && !calendarError &&
                                            dayState in setOf(EstadoDisponibilidadDia.DISPONIBLE, EstadoDisponibilidadDia.PARCIAL)
                                        val cellColor = when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            dayState == EstadoDisponibilidadDia.DISPONIBLE -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                            dayState == EstadoDisponibilidadDia.PARCIAL -> MaterialTheme.colorScheme.tertiaryContainer
                                            dayState != null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            else -> MaterialTheme.colorScheme.surface
                                        }
                                        val dotColor = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            dayState == EstadoDisponibilidadDia.DISPONIBLE -> MaterialTheme.colorScheme.primary
                                            dayState == EstadoDisponibilidadDia.PARCIAL -> MaterialTheme.colorScheme.tertiary
                                            dayState != null -> MaterialTheme.colorScheme.error
                                            else -> Color.Transparent
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .padding(2.dp)
                                                .clip(CircleShape)
                                                .background(cellColor)
                                                .clickable(enabled = dayEnabled) {
                                                    fecha = dateKey
                                                    fechaStr = dateKey
                                                    bloqueSeleccionado = null
                                                    errorMessage = null
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = day.toString(),
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Box(modifier = Modifier.size(5.dp).background(dotColor, CircleShape))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CalendarLegendItem("Libre", MaterialTheme.colorScheme.primary)
                            CalendarLegendItem("Con reservas", MaterialTheme.colorScheme.tertiary)
                            CalendarLegendItem("No disponible", MaterialTheme.colorScheme.error)
                        }
                        TextButton(
                            onClick = { calendarRefreshVersion++ },
                            enabled = !calendarLoading && !isSubmitting,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Actualizar disponibilidad")
                        }

                        if (calendarLoading) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Consultando disponibilidad…", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (calendarError) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("No se pudo cargar el calendario.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { calendarRefreshVersion++ }) { Text("Reintentar") }
                            }
                        }
                    }
                }
                if (fechaStr != null) {
                    Text(
                        text = "Fecha seleccionada: $fechaStr",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                    )
                }
            }

            // Bloques de horario
            item {
                AnimatedVisibility(visible = fecha != null, enter = fadeIn() + expandVertically()) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Paso 2: Selecciona un bloque de horario", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(text = "Cada solicitud usa 1 cupo; las ventanas duran una hora y comienzan cada 30 minutos.", fontSize = 13.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            items(BLOQUES_HORARIO) { bloque ->
                val cuposRestantes = cuposDisponibles(bloque, capacidadRecinto, reservasFecha)
                val estaReservado = cuposRestantes == 0
                val recintoHabilitado = estadoRecinto == ESTADO_DISPONIBLE
                val horarioFuturo = bloqueEsFuturo(fecha, bloque)
                val horarioHabilitado = recintoHabilitado && !estaReservado && horarioFuturo
                val estaSeleccionado = bloqueSeleccionado == bloque

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            enabled = horarioHabilitado && !isSubmitting && fecha != null,
                            onClick = {
                                if (!recintoHabilitado) {
                                    errorMessage = "Este recinto no está disponible para reservas."
                                } else if (estaReservado) {
                                    errorMessage = "Este horario completó sus cupos. Selecciona otra ventana."
                                } else if (!horarioFuturo) {
                                    errorMessage = "No puedes reservar un horario que ya comenzó."
                                } else {
                                    errorMessage = null
                                    bloqueSeleccionado = bloque
                                }
                            }
                        ),
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            !recintoHabilitado -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                            estaReservado -> Color(0xFFFFEBEE)
                            estaSeleccionado -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surface
                        }
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (estaSeleccionado) 4.dp else 2.dp
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (!horarioHabilitado) Icons.Default.Close else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (!horarioHabilitado) Color.Red else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = bloque,
                                fontWeight = if (estaSeleccionado) FontWeight.Bold else FontWeight.Normal,
                                color = if (!horarioHabilitado) Color.Gray else Color.Unspecified
                            )
                        }
                        when {
                            !recintoHabilitado -> {
                                Badge(containerColor = MaterialTheme.colorScheme.error) {
                                    Text(if (estadoRecinto == "MANTENCION") "Mantención" else "No disponible", color = Color.White, fontSize = 11.sp)
                                }
                            }
                            !horarioFuturo -> {
                                Badge(containerColor = Color.LightGray) {
                                    Text("Horario pasado", color = Color.DarkGray, fontSize = 11.sp)
                                }
                            }
                            estaReservado -> {
                                Badge(containerColor = Color.Red) {
                                    Text("Sin cupos", color = Color.White, fontSize = 11.sp)
                                }
                            }
                            estaSeleccionado -> {
                                Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                    Text("Seleccionado", color = Color.White, fontSize = 11.sp)
                                }
                            }
                            else -> {
                                Badge(containerColor = Color(0xFF4CAF50)) {
                                    Text("$cuposRestantes/$capacidadRecinto cupos", color = Color.White, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Botón de enviar
            item {
                Spacer(modifier = Modifier.height(16.dp))
                AnimatedVisibility(visible = fecha != null && bloqueSeleccionado != null) {
                    Button(
                        onClick = {
                            if (fecha != null && bloqueSeleccionado != null && estadoRecinto == ESTADO_DISPONIBLE) {
                                errorMessage = null
                                isSubmitting = true

                                val fechaReserva = fecha.orEmpty()
                                val bloqueReserva = bloqueSeleccionado.orEmpty()
                                val userId = auth.currentUser?.uid ?: ""
                                val userDocRef = db.collection("users").document(userId)

                                userDocRef.get().addOnSuccessListener { doc ->
                                    val userNombre = doc.getString("nombre") ?: doc.getString("name") ?: "Usuario"
                                    val userCorreo = doc.getString("correo") ?: doc.getString("email") ?: auth.currentUser?.email ?: ""

                                    val reserva = mapOf(
                                        "recintoId" to recintoId,
                                        "recintoNombre" to recintoNombre,
                                        "fecha" to fechaReserva,
                                        "hora" to bloqueReserva,
                                        "estado" to "PENDIENTE",
                                        "usuarioId" to userId,
                                        "usuarioNombre" to userNombre,
                                        "usuarioCorreo" to userCorreo,
                                        "timestamp" to com.google.firebase.Timestamp.now()
                                    )

                                    crearReservaConCupos(
                                        db = db,
                                        datosReserva = reserva,
                                        recintoId = recintoId,
                                        fecha = fechaReserva,
                                        bloque = bloqueReserva,
                                        capacidad = capacidadRecinto,
                                        reservasExistentes = reservasFecha
                                    ) { error ->
                                        isSubmitting = false
                                        if (error == null) {
                                            successMessage = "¡Solicitud enviada! Tu reserva está pendiente de aprobación."
                                            bloqueSeleccionado = null
                                            fecha = null
                                            fechaStr = null
                                            onReservationComplete()
                                        } else {
                                            errorMessage = error
                                        }
                                    }
                                }.addOnFailureListener { error ->
                                    isSubmitting = false
                                    errorMessage = "No se pudo validar tu cuenta: ${error.message}"
                                }
                            } else if (estadoRecinto != ESTADO_DISPONIBLE) {
                                errorMessage = "Este recinto no está disponible para reservas."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = MaterialTheme.shapes.medium,
                        enabled = !isSubmitting && !reservaPendienteExistente && estadoRecinto == ESTADO_DISPONIBLE
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enviar Solicitud", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (reservaPendienteExistente) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1))
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFF57F17), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Ya tienes una solicitud pendiente para este horario.",
                                color = Color(0xFFE65100),
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun CalendarLegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

private fun startOfMonthMillis(base: Calendar = Calendar.getInstance()): Long =
    Calendar.getInstance().apply {
        timeInMillis = base.timeInMillis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun calendarDateKeys(monthMillis: Long): List<String> {
    val calendar = Calendar.getInstance().apply { timeInMillis = monthMillis }
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT)
    return (1..calendar.getActualMaximum(Calendar.DAY_OF_MONTH)).map { day ->
        calendar.set(Calendar.DAY_OF_MONTH, day)
        dateFormat.format(calendar.time)
    }
}
