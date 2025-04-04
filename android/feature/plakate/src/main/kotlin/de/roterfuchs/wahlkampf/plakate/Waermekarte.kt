package de.roterfuchs.wahlkampf.plakate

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
import org.maplibre.android.style.expressions.Expression.heatmapDensity
import org.maplibre.android.style.expressions.Expression.interpolate
import org.maplibre.android.style.expressions.Expression.linear
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.style.expressions.Expression.rgba
import org.maplibre.android.style.expressions.Expression.stop
import org.maplibre.android.style.expressions.Expression.zoom
import org.maplibre.android.style.layers.HeatmapLayer
import org.maplibre.android.style.layers.PropertyFactory.heatmapColor
import org.maplibre.android.style.layers.PropertyFactory.heatmapRadius
import org.maplibre.android.style.layers.PropertyFactory.heatmapWeight
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

data class Waerme(val lat: Double, val lon: Double, val gewicht: Double)

/** ORT-03, Gewicht 0..1 */
@Composable
fun Waermekarte(punkte: List<Waerme>, modifier: Modifier = Modifier, mitte: LatLng = LatLng(52.5065, 13.5105), zoom: Double = 13.5) {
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
                s.addSource(GeoJsonSource("waerme", FeatureCollection.fromFeatures(emptyList())))
                s.addLayer(
                    HeatmapLayer("waerme", "waerme").withProperties(
                        heatmapWeight(get("w")),
                        heatmapRadius(interpolate(linear(), zoom(), stop(11, 12f), stop(16, 40f))),
                        heatmapColor(
                            interpolate(
                                linear(), heatmapDensity(),
                                literal(0), rgba(226, 0, 15, 0),
                                literal(0.3), rgba(226, 0, 15, 0.35),
                                literal(1), rgba(226, 0, 15, 0.85),
                            ),
                        ),
                    ),
                )
                stil = s
            }
        }
    }
    LaunchedEffect(stil, punkte) {
        stil?.getSourceAs<GeoJsonSource>("waerme")?.setGeoJson(
            FeatureCollection.fromFeatures(
                punkte.map { p -> Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)).apply { addNumberProperty("w", p.gewicht) } },
            ),
        )
    }
    AndroidView({ karte }, modifier)
}
