package de.roterfuchs.wahlkampf.plakate

import android.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.roterfuchs.wahlkampf.data.Plakat
import de.roterfuchs.wahlkampf.data.PlakatStatus
import de.roterfuchs.wahlkampf.design.Wahlkampf
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.color
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.has
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.style.expressions.Expression.match
import org.maplibre.android.style.expressions.Expression.not
import org.maplibre.android.style.expressions.Expression.step
import org.maplibre.android.style.expressions.Expression.stop
import org.maplibre.android.style.expressions.Expression.toString
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

// OpenFreeMap braucht keinen Schlüssel. Für den Pilot eigenen Tileserver nehmen (Last, Datenschutz)
const val KARTENSTIL = "https://tiles.openfreemap.org/styles/liberty"

private val friedrichsfelde = LatLng(52.5065, 13.5105)

/**
 * Plakate als geclusterte Punkte. In Paparazzi/Preview gibt es kein natives MapLibre,
 * da wird nur eine Fläche gezeichnet.
 */
@Composable
fun PlakatKarte(
    plakate: List<Plakat>,
    modifier: Modifier = Modifier,
    mitte: LatLng = friedrichsfelde,
    zoom: Double = 14.0,
    antippen: ((String) -> Unit)? = null,
    onKarte: (MapLibreMap) -> Unit = {},
) {
    if (LocalInspectionMode.current) {
        Box(modifier.background(Wahlkampf.farben.flaeche))
        return
    }
    val karte = rememberKarte()
    var stil by remember { mutableStateOf<Style?>(null) }

    LaunchedEffect(karte) {
        karte.getMapAsync { map ->
            map.cameraPosition = CameraPosition.Builder().target(mitte).zoom(zoom).build()
            map.uiSettings.isRotateGesturesEnabled = false
            map.setStyle(Style.Builder().fromUri(KARTENSTIL)) { s ->
                ebenenAnlegen(s)
                stil = s
            }
            if (antippen != null) {
                map.addOnMapClickListener { punkt ->
                    val px = map.projection.toScreenLocation(punkt)
                    val einzeln = map.queryRenderedFeatures(px, "plakate-einzeln").firstOrNull()
                    when {
                        einzeln != null -> antippen(einzeln.getStringProperty("id"))
                        map.queryRenderedFeatures(px, "plakate-cluster").isNotEmpty() ->
                            map.animateCamera(CameraUpdateFactory.newLatLngZoom(punkt, map.cameraPosition.zoom + 2))
                        else -> return@addOnMapClickListener false
                    }
                    true
                }
            }
            onKarte(map)
        }
    }

    LaunchedEffect(stil, plakate) {
        stil?.getSourceAs<GeoJsonSource>(QUELLE)?.setGeoJson(alsGeoJson(plakate))
    }

    AndroidView({ karte }, modifier)
}

/** MapView am Lebenszyklus der Activity, für alle Karten gleich */
@Composable
internal fun rememberKarte(): MapView {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val karte = remember {
        MapLibre.getInstance(context)
        MapView(context).apply { onCreate(null) }
    }
    DisposableEffect(lifecycle) {
        val beobachter = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> karte.onStart()
                Lifecycle.Event.ON_RESUME -> karte.onResume()
                Lifecycle.Event.ON_PAUSE -> karte.onPause()
                Lifecycle.Event.ON_STOP -> karte.onStop()
                else -> {}
            }
        }
        lifecycle.addObserver(beobachter)
        onDispose {
            lifecycle.removeObserver(beobachter)
            karte.onDestroy()
        }
    }
    return karte
}

private const val QUELLE = "plakate"

internal fun alsGeoJson(plakate: List<Plakat>): FeatureCollection = FeatureCollection.fromFeatures(
    plakate.map { p ->
        Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)).apply {
            addStringProperty("id", p.id)
            addStringProperty("status", p.status.name)
        }
    },
)

private fun ebenenAnlegen(s: Style) {
    s.addSource(
        GeoJsonSource(
            QUELLE,
            FeatureCollection.fromFeatures(emptyList()),
            GeoJsonOptions().withCluster(true).withClusterRadius(48).withClusterMaxZoom(16),
        ),
    )
    s.addLayer(
        CircleLayer("plakate-cluster", QUELLE).withFilter(has("point_count")).withProperties(
            circleColor(Color.WHITE),
            circleRadius(step(get("point_count"), literal(14f), stop(25, 18f), stop(100, 22f))),
            circleStrokeColor(Color.BLACK),
            circleStrokeWidth(1f),
        ),
    )
    s.addLayer(
        SymbolLayer("plakate-anzahl", QUELLE).withFilter(has("point_count")).withProperties(
            textField(toString(get("point_count"))),
            textSize(12f),
            textColor(Color.BLACK),
        ),
    )
    s.addLayer(
        CircleLayer("plakate-einzeln", QUELLE).withFilter(not(has("point_count"))).withProperties(
            circleColor(
                match(
                    get("status"), color(0xFF34C759.toInt()),
                    stop(PlakatStatus.BESCHAEDIGT.name, color(0xFFFF9F0A.toInt())),
                    stop(PlakatStatus.ENTWENDET.name, color(0xFFE2000F.toInt())),
                    stop(PlakatStatus.ABGEHAENGT.name, color(0xFF8E8E93.toInt())),
                ),
            ),
            circleRadius(7f),
            circleStrokeColor(Color.BLACK),
            circleStrokeWidth(1.5f),
        ),
    )
}
