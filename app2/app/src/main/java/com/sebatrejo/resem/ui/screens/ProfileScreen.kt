package com.sebatrejo.resem.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val MAX_PROFILE_IMAGE_BYTES = 5 * 1024 * 1024

@Composable
fun ProfileScreen(authViewModel: AuthViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val user = authViewModel.currentUser.value
    var nombre by remember(user?.uid) { mutableStateOf(user?.nombre.orEmpty()) }
    var avatarPath by remember(user?.uid) {
        mutableStateOf(user?.uid?.let { storedPhotoPath(context, it) })
    }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isCopyingPhoto by remember { mutableStateOf(false) }

    LaunchedEffect(user?.uid) {
        if (user != null) authViewModel.refreshProfile { }
    }

    LaunchedEffect(user?.uid, user?.nombre) {
        nombre = user?.nombre.orEmpty()
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val userId = user?.uid ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            isCopyingPhoto = true
            statusMessage = null
            scope.launch {
                try {
                    avatarPath = withContext(Dispatchers.IO) { copyProfileImage(context, uri, userId) }
                    statusMessage = "Foto guardada en este dispositivo."
                } catch (error: Exception) {
                    statusMessage = error.localizedMessage ?: "No se pudo guardar la foto seleccionada."
                } finally {
                    isCopyingPhoto = false
                }
            }
        }
    }

    val avatarBitmap by produceState<ImageBitmap?>(initialValue = null, avatarPath) {
        value = withContext(Dispatchers.IO) {
            avatarPath?.let { path -> decodeAvatar(path)?.asImageBitmap() }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Mi perfil", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Surface(
            modifier = Modifier.size(112.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap!!,
                    contentDescription = "Foto de perfil seleccionada",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        TextButton(
            enabled = !isCopyingPhoto,
            onClick = { photoPicker.launch(arrayOf("image/*")) }
        ) {
            Text(if (isCopyingPhoto) "Guardando foto…" else "Seleccionar foto desde galería")
        }
        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it.take(100) },
            label = { Text("Nombre") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        authViewModel.authError.value?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        OutlinedTextField(
            value = user?.correo.orEmpty(),
            onValueChange = {},
            label = { Text("Correo") },
            readOnly = true,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = user?.rol.orEmpty(),
            onValueChange = {},
            label = { Text("Rol") },
            readOnly = true,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                statusMessage = null
                authViewModel.updateProfile(nombre) { success ->
                    statusMessage = if (success) "Perfil actualizado." else authViewModel.authError.value
                }
            },
            enabled = !authViewModel.isLoading.value && nombre.isNotBlank() && nombre != user?.nombre,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (authViewModel.isLoading.value) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text("Guardar cambios")
            }
        }
        statusMessage?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "La foto se guarda solo en este dispositivo y no se envía al servidor.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun storedPhotoPath(context: Context, userId: String): String? =
    context.getSharedPreferences("resem_profile", Context.MODE_PRIVATE)
        .getString("photo_$userId", null)
        ?.takeIf { File(it).isFile }

private fun decodeAvatar(path: String): android.graphics.Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sampleSize = 1
    while (bounds.outWidth / sampleSize > 512 || bounds.outHeight / sampleSize > 512) {
        sampleSize *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return BitmapFactory.decodeFile(path, options)
}

private fun copyProfileImage(context: Context, uri: Uri, userId: String): String {
    val temporaryFile = File(context.filesDir, "profile_$userId.tmp")
    val destination = File(context.filesDir, "profile_$userId.img")
    val input = context.contentResolver.openInputStream(uri)
        ?: throw IOException("No se pudo leer la imagen seleccionada.")
    try {
        input.use { source ->
            temporaryFile.outputStream().use { output ->
                val buffer = ByteArray(8_192)
                var totalBytes = 0
                while (true) {
                    val read = source.read(buffer)
                    if (read < 0) break
                    totalBytes += read
                    if (totalBytes > MAX_PROFILE_IMAGE_BYTES) {
                        throw IOException("La imagen supera el límite de 5 MB.")
                    }
                    output.write(buffer, 0, read)
                }
            }
        }
        if (!temporaryFile.renameTo(destination)) {
            throw IOException("No se pudo guardar la imagen en el almacenamiento privado.")
        }
        context.getSharedPreferences("resem_profile", Context.MODE_PRIVATE)
            .edit()
            .putString("photo_$userId", destination.absolutePath)
            .apply()
        return destination.absolutePath
    } catch (error: Exception) {
        temporaryFile.delete()
        throw error
    }
}