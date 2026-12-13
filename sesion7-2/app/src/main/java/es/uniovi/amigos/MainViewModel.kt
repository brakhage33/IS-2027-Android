package es.uniovi.amigos

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val locationFlow = application.createLocationFlow()

    private var userName: String? = null
    // No es private: la Activity necesitara leerlo mas adelante
    var userId: Int? = null

    // Privada y mutable: solo el ViewModel puede modificar esta lista
    private val _amigosList = MutableLiveData<List<Amigo>>()

    // Publica e inmutable: la Activity la "vera", pero no podra modificarla
    val amigosList: LiveData<List<Amigo>> = _amigosList

    init {
        Log.d("MainViewModel", "MainViewModel created")
        startPolling() // Empezamos el polling
    }

    fun setUserName(name: String) {
        userName = name
        Log.d("MainViewModel", "Nombre de usuario establecido: $userName")

        // La llamada REST va en una corutina para no bloquear el hilo GUI
        viewModelScope.launch {
            try {
                val response = RetrofitClient.api.getAmigoByName(name)
                if (!response.isSuccessful) {
                    Log.e("MainViewModel", "No existe el amigo $name: ${response.code()}")
                    return@launch
                }
                val amigo = response.body()
                if (amigo == null) {
                    Log.e("MainViewModel", "Respuesta sin cuerpo al buscar $name")
                    return@launch
                }
                userId = amigo.id
                Log.d("MainViewModel", "Id del usuario: $userId")
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error al obtener el id: ${e.message}")
            }
        }
    }

    fun startLocationUpdates() {
        // Lanzamos una corutina para consumir asincronamente del Flow
        viewModelScope.launch {
            locationFlow.collect { result ->
                // Este bloque se llamara cada vez que el Flow emita un valor
                if (result is LocationResult.NewLocation) {
                    val location = result.location
                    Log.d("GPS", "Nueva ubicación: ${location.latitude}, ${location.longitude}")
                    // idNoNulo es una copia que ningun otro hilo puede poner a null.
                    // Si todavia no sabemos el id del usuario, no se envia nada.
                    userId?.let { idNoNulo ->
                        try {
                            val payload = LocationPayload(location.latitude, location.longitude)
                            val resp = RetrofitClient.api.updateAmigoPosition(idNoNulo, payload)
                            if (!resp.isSuccessful) {
                                Log.e("GPS", "PUT fallido: ${resp.code()}")
                            }
                        } catch (e: Exception) {
                            Log.e("GPS", "No se pudo enviar la posicion: ${e.message}")
                        }
                    }
                } else if (result is LocationResult.ProviderDisabled) {
                    Log.w("GPS", "El proveedor de GPS está desactivado.")
                } else if (result is LocationResult.PermissionDenied) {
                    Log.e("GPS", "Permiso de ubicación denegado.")
                }
            }
        }
    }

    private fun startPolling() {
        viewModelScope.launch {
            while (true) {
                Log.d("Polling", "Timer disparado, pidiendo amigos...")
                getAmigosList()
                // delay es un punto de suspension: devuelve el control al hilo GUI
                delay(5000)
            }
        }
    }

    fun getAmigosList() {
        viewModelScope.launch {
            try {
                // 1. Pedimos la lista al backend (suspend: no bloquea el hilo GUI)
                val response = RetrofitClient.api.getAmigos()

                // 2. ¿Respondio el servidor con un codigo de exito?
                if (!response.isSuccessful) {
                    Log.e("MainViewModel", "Respuesta no exitosa: ${response.code()}")
                    return@launch
                }

                // 3. ¿Venia cuerpo en la respuesta?
                val body = response.body()
                if (body == null) {
                    Log.e("MainViewModel", "La respuesta no traia cuerpo (body nulo)")
                    return@launch
                }

                // 4. Publicamos el valor: esto avisa a los observadores al instante
                _amigosList.setValue(body)
                Log.d("MainViewModel", "Amigos: ${amigosList.value}")
            } catch (e: Exception) {
                // Sin esto, un fallo de red tumba la app entera
                Log.e("MainViewModel", "No se pudo contactar con el backend: ${e.message}")
            }
        }
    }
}
