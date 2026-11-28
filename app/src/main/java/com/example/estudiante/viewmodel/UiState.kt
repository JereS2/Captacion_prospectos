package com.example.estudiante.viewmodel

/** Estado de una pantalla que carga datos del servidor. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val datos: T) : UiState<T>
    data class Error(val mensaje: String) : UiState<Nothing>
}

/** Los datos si ya se cargaron; null mientras carga o si hubo error. */
fun <T> UiState<T>.datosOrNull(): T? = (this as? UiState.Success)?.datos

fun <T> Result<T>.aUiState(): UiState<T> = fold(
    onSuccess = { UiState.Success(it) },
    onFailure = { UiState.Error(it.message ?: "OCURRIÓ UN ERROR INESPERADO") }
)
