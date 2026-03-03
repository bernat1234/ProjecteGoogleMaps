package com.example.act_googlemaps.ui.theme

import android.annotation.SuppressLint
import android.location.Geocoder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.act_googlemaps.api.CrudApi
import com.google.accompanist.permissions.*
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch
import java.util.*

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MapApp()
        }
    }
}

@SuppressLint("UnrememberedMutableState")
@Composable
fun MapApp() {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var permisUbicacioActual by remember { mutableStateOf(false) }
    var permisUbicacioTempsReal by remember { mutableStateOf(false) }

    var origenNom by remember { mutableStateOf("") }
    var destiNom by remember { mutableStateOf("") }
    var origenCoord by remember { mutableStateOf<LatLng?>(null) }
    var destiCoord by remember { mutableStateOf<LatLng?>(null) }

    var ubicacioActual by remember { mutableStateOf<LatLng?>(null) }
    var nomUbicacioActual by remember { mutableStateOf("") }
    var coordenades by remember { mutableStateOf<List<LatLng>>(emptyList()) }
    var infoRuta by remember { mutableStateOf("") }
    var passosRuta by remember { mutableStateOf<List<String>>(emptyList()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState())
    ) {

        GestioPermisLocalitzacioActual(PaddingValues(0.dp)) { permisUbicacioActual = it }
        GestioPermisLocalitzacioFina(PaddingValues(0.dp)) { permisUbicacioTempsReal = it }

        if (permisUbicacioActual && permisUbicacioTempsReal) {

            Button(onClick = @androidx.annotation.RequiresPermission(allOf = [android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION]) {
                val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    location?.let {
                        ubicacioActual = LatLng(it.latitude, it.longitude)
                        val geocoder = Geocoder(context, Locale.getDefault())
                        val addresses = geocoder.getFromLocation(it.latitude, it.longitude, 1)
                        nomUbicacioActual =
                            addresses?.firstOrNull()?.getAddressLine(0) ?: "Nom desconegut"
                    }
                }
            }) {
                Text("Ubicació Actual")
            }

            ubicacioActual?.let {
                Text("Nom: $nomUbicacioActual")
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = origenNom,
                onValueChange = { origenNom = it },
                label = { Text("Origen (Nom)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses = geocoder.getFromLocationName(origenNom, 1)
                if (!addresses.isNullOrEmpty()) {
                    val addr = addresses[0]
                    origenCoord = LatLng(addr.latitude, addr.longitude)
                }
            }) { Text("Cercar Origen") }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = destiNom,
                onValueChange = { destiNom = it },
                label = { Text("Destí (Nom)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses = geocoder.getFromLocationName(destiNom, 1)
                if (!addresses.isNullOrEmpty()) {
                    val addr = addresses[0]
                    destiCoord = LatLng(addr.latitude, addr.longitude)
                }
            }) { Text("Cercar Destí") }

            Spacer(Modifier.height(16.dp))

            if (origenCoord != null || destiCoord != null || ubicacioActual != null) {
                val camera = rememberCameraPositionState {
                    position = CameraPosition.fromLatLngZoom(
                        ubicacioActual ?: origenCoord ?: destiCoord!!, 12f
                    )
                }

                GoogleMap(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp),
                    cameraPositionState = camera
                ) {
                    origenCoord?.let { Marker(state = MarkerState(it), title = "Origen") }
                    destiCoord?.let { Marker(state = MarkerState(it), title = "Destí") }
                    ubicacioActual?.let {
                        MarkerComposable(
                            state = MarkerState(it),
                            title = "Actual"
                        ) { Box(modifier = Modifier.padding(8.dp)) { Text(text = "📍") } }
                    }

                    if (coordenades.isNotEmpty()) {
                        Polyline(points = coordenades, color = Color.Blue, width = 10f)
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (origenCoord != null && destiCoord != null) {


                    var rutaActual by remember { mutableStateOf("") }

                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Button(onClick = { rutaActual = "cotxe" }) {
                            Text("COTXE")
                        }

                        Button(onClick = { rutaActual = "bici" }) {
                            Text("BICI")
                        }

                        Button(onClick = { rutaActual = "caminar" }) {
                            Text("CAMINAR")
                        }
                    }

                    val crudApi = remember { CrudApi() }

                    LaunchedEffect(rutaActual) {

                        if (rutaActual.isNotEmpty()) {

                            val resposta = when (rutaActual) {
                                "cotxe" -> crudApi.getRutaCotxe(origenCoord!!, destiCoord!!)
                                "bici" -> crudApi.getRutaBici(origenCoord!!, destiCoord!!)
                                else -> crudApi.getRutaCaminant(origenCoord!!, destiCoord!!)
                            }

                            resposta?.features?.firstOrNull()?.let { feature ->

                                coordenades = feature.geometry.coordinates.map {
                                    LatLng(it[1], it[0])
                                }

                                val summary = feature.properties.summary

                                infoRuta = "Distància: %.2f Km | Temps: %s".format(
                                    summary.distance / 1000,
                                    CrudApi.formatTemps(summary.duration)
                                )

                                passosRuta = feature.properties.segments.flatMap { seg ->
                                    seg.steps.map { step ->
                                        "- ${step.instruction} | ${step.distance.toInt()} m | ${
                                            CrudApi.formatTemps(step.duration)
                                        }"
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    if (infoRuta.isNotEmpty() || passosRuta.isNotEmpty()) {

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(6.dp)
                        ) {

                            Column(modifier = Modifier.padding(16.dp)) {

                                Text(
                                    text = "📍 Informació de la Ruta",
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Spacer(Modifier.height(8.dp))

                                if (infoRuta.isNotEmpty()) {
                                    Text(
                                        text = infoRuta,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }

                                Spacer(Modifier.height(12.dp))

                                if (passosRuta.isNotEmpty()) {

                                    Text(
                                        text = " Indicacions:",
                                        style = MaterialTheme.typography.titleSmall
                                    )

                                    Spacer(Modifier.height(6.dp))

                                    passosRuta.forEach { pas ->
                                        Text(
                                            text = "• $pas",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }


                }


            }
        }
    }
}


@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun GestioPermisLocalitzacioFina(
    paddingValues: PaddingValues,
    onChange: (Boolean) -> Unit
) {
    var otorgat by remember { mutableStateOf(false) }
    val finePermissionState = rememberPermissionState(
        android.Manifest.permission.ACCESS_FINE_LOCATION
    )

    if (finePermissionState.status.isGranted) {
        otorgat = true
    } else {
        Column(modifier = Modifier.padding(paddingValues)) {
            val textToShow =
                "El permís d'ubicació en temps real és important per aquesta aplicació. Si us plau concediu el permís."
            Text(textToShow)
            Button(onClick = { finePermissionState.launchPermissionRequest() }) {
                Text("Sol·licitar permís d'ubicació en temps real")
            }
        }
    }
    onChange(otorgat)
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun GestioPermisLocalitzacioActual(
    paddingValues: PaddingValues,
    onChange: (Boolean) -> Unit
) {
    var otorgat by remember { mutableStateOf(false) }
    val coarsePermissionState = rememberPermissionState(
        android.Manifest.permission.ACCESS_COARSE_LOCATION
    )

    if (coarsePermissionState.status.isGranted) {
        otorgat = true
    } else {
        Column(modifier = Modifier.padding(paddingValues)) {
            val textToShow =
                "El permís d'ubicació actual és important per aquesta aplicació. Si us plau concediu el permís."
            Text(textToShow)
            Button(onClick = { coarsePermissionState.launchPermissionRequest() }) {
                Text("Sol·licitar permís d'ubicació actual")
            }
        }
    }
    onChange(otorgat)
}
