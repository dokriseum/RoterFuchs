package de.roterfuchs.wahlkampf.plakate

import android.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import de.roterfuchs.wahlkampf.design.Wahlkampf
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/** Ein Punkt mit Buchstabe drin, z. B. I für Infostand */
data class Punkt(val id: String, val lat: Double, val lon: Double, val buchstabe: String)

@Composable
fun Punktkarte(
    punkte: List<Punkt>,
    modifier: Modifier = Modifier,
    mitte: LatLng = LatLng(52.5110, 13.4990),
    zoom: Double = 12.5,
    antippen: (String) -> Unit = {},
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
                s.addSource(GeoJsonSource("punkte", FeatureCollection.fromFeatures(emptyList())))
                s.addLayer(
                    CircleLayer("punkte", "punkte").withProperties(
                        circleColor(Color.rgb(226, 0, 15)),
                        circleRadius(13f),
                        circleStrokeColor(Color.WHITE),
                        circleStrokeWidth(2f),
                    ),
                )
                s.addLayer(
                    SymbolLayer("punkte-text", "punkte").withProperties(
                        textField(get("b")),
                        textSize(12f),
                        textColor(Color.WHITE),
                        textAllowOverlap(true),
                    ),
                )
                stil = s
            }
            map.addOnMapClickListener { p ->
                val f = map.queryRenderedFeatures(map.projection.toScreenLocation(p), "punkte").firstOrNull()
                    ?: return@addOnMapClickListener false
                antippen(f.getStringProperty("id"))
                true
            }
        }
    }
    LaunchedEffect(stil, punkte) {
        stil?.getSourceAs<GeoJsonSource>("punkte")?.setGeoJson(
            FeatureCollection.fromFeatures(
                punkte.map { p ->
                    Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)).apply {
                        addStringProperty("id", p.id)
                        addStringProperty("b", p.buchstabe)
                    }
                },
            ),
        )
    }
    AndroidView({ karte }, modifier)
}
