package es.uniovi.amigos

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import android.widget.EditText
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

class MainActivity : AppCompatActivity() {
    private var map: MapView? = null // Referencia al objeto MapView
    private val viewModel: MainViewModel by viewModels()

    private val requestPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            // Este bloque se ejecuta cuando el usuario responde al diálogo
            if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
                // Permiso concedido
                Log.d("Permissions", "Permiso de GPS CONCEDIDO")
                viewModel.startLocationUpdates()
            } else {
                // Permiso denegado
                Log.d("Permissions", "Permiso de GPS DENEGADO")
            }
        }

    private fun checkAndRequestLocationPermissions() {
        val permissionsToRequest = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        // Comprueba si ya tenemos los permisos
        if (permissionsToRequest.all
            { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }
        ) {
            Log.d("Permissions", "Permisos ya concedidos. Iniciando GPS.")
            viewModel.startLocationUpdates()
        } else {
            // Si no los tenemos, lanzamos el diálogo para pedirlos
            Log.d("Permissions", "No tenemos permisos. Solicitándolos...")
            requestPermissionLauncher.launch(permissionsToRequest)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 1. Cargar el layout
        setContentView(R.layout.activity_main)
        // 2. Leer la configuración de la aplicación e inicializar mapa
        // Esta es una operación de E/S en disco, para no bloquear el hilo GUI lo lanzamos
        // en un hilo separado, via una corutina
        lifecycleScope.launch {
            // Dentro de la corutina, usamos un hilo del pool de hilos I/O
            withContext(Dispatchers.IO) {
                val ctx: Context = applicationContext
                Configuration.getInstance().load(ctx, PreferenceManager.getDefaultSharedPreferences(ctx))
            }
            // Una vez cargada la configuración, inicializamos el mapa
            map = findViewById(R.id.map)
            map?.setTileSource(TileSourceFactory.MAPNIK)
            // Ya tenemos 'map' con valor: ahora si podemos centrarlo
            centrarMapaEnEuropa()
        }
        // Observador: se ejecuta cada vez que el ViewModel publica una lista nueva
        viewModel.amigosList.observe(this) { listaDeAmigos ->
            Log.d("MainActivity", "¡Observer notificado! Amigos: $listaDeAmigos")
            paintAmigosList(listaDeAmigos)
        }

        checkAndRequestLocationPermissions()
        askUserName()
    }

    fun centrarMapaEnEuropa() {
        // Esta función mueve el centro del mapa a Paris y ajusta el zoom
        // para que se vea Europa
        val mapController = map?.controller
        mapController?.setZoom(5.5)
        val startPoint = GeoPoint(48.8583, 2.2944)
        mapController?.setCenter(startPoint)
    }

    private fun askUserName() {
        // 1. Crear el constructor del diálogo
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Identificación")
        builder.setMessage("Introduce tu nombre de usuario:")
        // 2. Crear un EditText para que el usuario escriba
        val input = EditText(this)
        builder.setView(input)
        // 3. Configurar el botón "OK"
        builder.setPositiveButton("Aceptar") { dialog, which ->
            val name = input.text.toString()
            // 4. ¡LA CONEXIÓN CLAVE!
            if (name.isNotBlank()) {
                viewModel.setUserName(name)
            }
        }
        // 5. Mostrar el diálogo
        builder.show()
    }

    private fun addMarker(latitud: Double, longitud: Double, name: String?) {
        // 'map' puede ser null todavia: el bloque let solo se ejecuta si no lo es,
        // y dentro mapaNoNulo es una copia que ningun otro hilo puede poner a null
        map?.let { mapaNoNulo ->
            val coords = GeoPoint(latitud, longitud)
            val startMarker = Marker(mapaNoNulo)
            startMarker.position = coords
            startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            startMarker.title = name
            mapaNoNulo.overlays.add(startMarker)
        }
    }

    private fun paintAmigosList(amigos: List<Amigo>) {
        // Sin esto, cada refresco apilaria chinchetas nuevas sobre las viejas
        map?.overlays?.clear()
        for (amigo in amigos) {
            addMarker(amigo.lati, amigo.longi, amigo.name)
        }
        // Sin esto el mapa no se repinta hasta que el usuario lo toque
        map?.invalidate()
    }

    override fun onResume() {
        super.onResume()
        map?.onResume()
    }

    override fun onPause() {
        super.onPause()
        map?.onPause()
    }
}
