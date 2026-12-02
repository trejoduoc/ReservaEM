package com.sebatrejo.resem.ui.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.sebatrejo.resem.data.User
import com.sebatrejo.resem.data.resolveUserRole

class AuthViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    var isLoading = mutableStateOf(false)
    var userRole = mutableStateOf<String?>(null)
    var authError = mutableStateOf<String?>(null)
    var currentUser = mutableStateOf<User?>(null)

    val currentUserId: String
        get() = auth.currentUser?.uid ?: ""

    val currentUserName: String
        get() = currentUser.value?.nombre ?: ""

    val currentUserEmail: String
        get() = currentUser.value?.correo ?: auth.currentUser?.email ?: ""

    fun login(email: String, pass: String, onResult: (Boolean) -> Unit) {
        isLoading.value = true
        authError.value = null

        auth.signInWithEmailAndPassword(email, pass)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid ?: ""
                    loadUserData(uid, onResult)
                } else {
                    authError.value = "Error: ${task.exception?.message}"
                    isLoading.value = false
                    onResult(false)
                }
            }
    }

    private fun loadUserData(uid: String, onResult: (Boolean) -> Unit) {
        db.collection("users").document(uid).get()
            .addOnCompleteListener { task ->
                if (task.isSuccessful && task.result != null) {
                    val doc = task.result
                    val role = resolveUserRole(doc?.getString("role"), doc?.getString("rol"))
                    val nombre = doc?.getString("nombre") ?: doc?.getString("name") ?: "Usuario"
                    val correo = doc?.getString("correo") ?: doc?.getString("email") ?: auth.currentUser?.email ?: ""

                    userRole.value = role
                    currentUser.value = User(uid = uid, nombre = nombre, correo = correo, rol = role)
                    isLoading.value = false
                    onResult(true)
                } else {
                    authError.value = "Usuario no registrado en la base de datos."
                    isLoading.value = false
                    onResult(false)
                }
            }
    }

    fun logout() {
        auth.signOut()
        userRole.value = null
        currentUser.value = null
    }

    fun isAuthenticated(): Boolean {
        return auth.currentUser != null
    }
}