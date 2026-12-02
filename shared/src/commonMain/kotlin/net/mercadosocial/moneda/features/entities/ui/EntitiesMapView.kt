package net.mercadosocial.moneda.features.entities.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.ic_map_marker
import net.mercadosocial.moneda.features.entities.domain.CameraTarget
import net.mercadosocial.moneda.features.entities.domain.MapPlace
import net.mercadosocial.moneda.features.entities.domain.Provider
import net.mercadosocial.moneda.features.entities.domain.cameraTarget
import net.mercadosocial.moneda.features.entities.domain.clusterCountFont
import net.mercadosocial.moneda.features.entities.domain.keptSelection
import net.mercadosocial.moneda.features.entities.domain.mapPlaces
import net.mercadosocial.moneda.features.entities.domain.placesKey
import net.mercadosocial.moneda.features.entities.domain.shouldFitCamera
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.theme.MesColors
import org.jetbrains.compose.resources.painterResource
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.convertToString
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.format
import org.maplibre.compose.expressions.dsl.image
import org.maplibre.compose.expressions.dsl.not
import org.maplibre.compose.expressions.dsl.span
import org.maplibre.compose.expressions.dsl.step
import org.maplibre.compose.expressions.dsl.asNumber
import org.maplibre.compose.expressions.dsl.eq
import org.maplibre.compose.expressions.value.SymbolAnchor
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.map.LocalMapState
import org.maplibre.compose.map.MapState
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.MapOverlay
import org.maplibre.compose.overlay.include
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.util.DpPadding
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position

private val log = Logger.withTag("EntitiesMap")

/** Margin around the fitted markers (legacy `padding_map`). */
private val MapPadding = 20.dp

/** Legacy `mipmap-xxhdpi/ic_marker_mes`: 102 px, 34 dp. */
private val MarkerSize = 34.dp

/**
 * Markers closer than this (dp) are clustered (design D5). Tuned on the phone with Madrid's 211 stored entities: at 40
 * the larger count circles (52 dp) touched each other; at 50 they stay apart.
 */
private const val CLUSTER_RADIUS = 50

/** No clustering at street level and closer: there the markers are shown one by one. */
private const val CLUSTER_MAX_ZOOM = 15

private const val CLUSTERS_LAYER = "entities-clusters"
private const val CLUSTER_COUNT_LAYER = "entities-cluster-count"
private const val MARKERS_LAYER = "entities-markers"
private const val PROPERTY_ID = "id"

/**
 * How long after the camera stops the bubble checks that its marker is still drawn: the clusters of the new zoom are
 * drawn a few frames after the camera's last move.
 */
private const val CLUSTER_CHECK_DELAY_MS = 300L

/**
 * The map view of the entities tab (legacy `EntitiesMapFragment`, spec `entities-map`): a marker per entity with
 * coordinates, clusters where they overlap, and a bubble with the tapped entity's name that opens its detail.
 */
@Composable
fun EntitiesMap(
    entities: List<Provider>,
    mapStyleUrl: String,
    onEntityClick: (Provider) -> Unit,
    modifier: Modifier = Modifier,
    /** A search or the first sync is running: [entities] is empty meanwhile, which is not a change of the places. */
    loading: Boolean = false,
) {
    val places = remember(entities) { entities.mapPlaces() }
    val geoJson = remember(places) { GeoJsonData.JsonString(places.toGeoJson()) }
    // Screen-local UI state (doc 04): the tapped marker, kept across a detail and back.
    var selectedPlaceId by rememberSaveable { mutableStateOf<String?>(null) }
    var countFont by remember { mutableStateOf<List<String>?>(null) }
    val scope = rememberCoroutineScope()
    val marker = painterResource(Res.drawable.ic_map_marker)

    val mapState = rememberMapState(baseStyle = BaseStyle.Uri(mapStyleUrl)) {
        val state = LocalMapState.current
        val source = rememberGeoJsonSource(geoJson) {
            cluster = true
            clusterRadius = CLUSTER_RADIUS
            clusterMaxZoom = CLUSTER_MAX_ZOOM
        }
        val isCluster = feature.has("point_count")
        CircleLayer(
            id = CLUSTERS_LAYER,
            source = source,
            filter = isCluster,
            color = const(MesColors.Purple),
            radius = step(feature["point_count"].asNumber(), const(18.dp), 10 to const(22.dp), 50 to const(26.dp)),
            strokeColor = const(Color.White),
            strokeWidth = const(2.dp),
            onClick = { features ->
                val cluster = features.firstOrNull() ?: return@CircleLayer ClickResult.Pass
                // The cluster's own point, not the tap's: zooming around an edge tap could push its markers off screen.
                val center = (cluster.geometry as? Point)?.coordinates ?: position ?: return@CircleLayer ClickResult.Pass
                scope.launch {
                    val zoom = try {
                        state?.style?.sources?.get(source)?.getClusterExpansionZoom(cluster)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        log.w(e) { "Cluster expansion zoom failed" }
                        null
                    }
                    val current = state?.cameraPosition?.zoom ?: return@launch
                    state.animateCamera(CameraUpdate(center = center, zoom = zoom ?: (current + 2)))
                }
                ClickResult.Consume
            },
        )
        // Only with a font the style's server has: a missing one stops the whole source from rendering (task 1.3).
        countFont?.let { font ->
            SymbolLayer(
                id = CLUSTER_COUNT_LAYER,
                source = source,
                filter = isCluster,
                textField = format(span(feature["point_count"].convertToString())),  // plain numbers (spec), never "1.2k"
                textFont = const(font),
                textSize = const(14.sp),
                textColor = const(Color.White),
                textAllowOverlap = const(true),
                textIgnorePlacement = const(true),
            )
        }
        SymbolLayer(
            id = MARKERS_LAYER,
            source = source,
            filter = !isCluster,
            iconImage = image(marker, size = DpSize(MarkerSize, MarkerSize)),
            iconAnchor = const(SymbolAnchor.Bottom),
            iconAllowOverlap = const(true),
            iconIgnorePlacement = const(true),
            onClick = { features ->
                selectedPlaceId = features.firstOrNull()?.properties?.get(PROPERTY_ID)?.jsonPrimitive?.contentOrNull
                ClickResult.Consume
            },
        )
    }

    LaunchedEffect(mapState) {
        snapshotFlow { mapState.style.loadState }.first { it == StyleLoadState.Ready }
        countFont = clusterCountFont(mapState.styleFontStacks())
        if (countFont == null) log.w { "The map style has no symbol font: cluster counts are not drawn" }
    }

    // Fit only when the shown entities change (design D6): not on a return from a detail, whose camera is restored, and
    // not for a search's loading.
    val key = placesKey(places).hashCode()
    var fittedKey by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(key, loading) {
        if (!shouldFitCamera(key, fittedKey, loading)) return@LaunchedEffect
        mapState.moveTo(cameraTarget(places))
        fittedKey = key
    }

    // A bubble whose entity a loaded result left out is closed, so it does not come back with a later result.
    LaunchedEffect(places, loading) { selectedPlaceId = keptSelection(selectedPlaceId, places, loading) }

    // A bubble whose marker joined a cluster (a zoom out) is closed once the camera stops.
    val currentPlaces by rememberUpdatedState(places)
    LaunchedEffect(mapState, selectedPlaceId) {
        val id = selectedPlaceId ?: return@LaunchedEffect
        snapshotFlow { mapState.isCameraMoving }.collect { moving ->
            if (moving) return@collect
            delay(CLUSTER_CHECK_DELAY_MS)
            val place = currentPlaces.firstOrNull { it.id == id } ?: return@collect
            if (mapState.isMarkerHidden(place)) selectedPlaceId = null
        }
    }

    val selected = places.firstOrNull { it.id == selectedPlaceId }
    MaplibreMap(
        modifier = modifier,
        state = mapState,
        interactions = MapInteractions {
            callbacks {
                click {
                    onUnhandled {
                        selectedPlaceId = null
                        ClickResult.Pass
                    }
                }
            }
        },
    ) {
        include(MapOverlay.Default)
        selected?.let { place ->
            MarkerBubble(
                name = place.name,
                onClick = { entities.firstOrNull { it.id == place.id }?.let(onEntityClick) },
                modifier = Modifier
                    .placedAt(Position(longitude = place.longitude, latitude = place.latitude), Alignment.BottomCenter)
                    .padding(bottom = MarkerSize),
            )
        }
    }
}

/** Applies a [CameraTarget]: bounds with the legacy margin, one place at street level, nothing for no place. */
private suspend fun MapState.moveTo(target: CameraTarget) {
    when (target) {
        CameraTarget.None -> Unit
        is CameraTarget.Point -> setCameraPosition(
            CameraPosition(center = Position(longitude = target.longitude, latitude = target.latitude), zoom = target.zoom),
        )
        is CameraTarget.Bounds -> fitCameraToBounds(
            BoundingBox(west = target.west, south = target.south, east = target.east, north = target.north),
            CameraFit(fitPadding = DpPadding(MapPadding, MapPadding, MapPadding, MapPadding)),
        )
    }
}

/**
 * Whether [place] is on screen but not drawn as a marker, that is, inside a cluster. Off screen nothing is known, so
 * it is not hidden: the bubble stays for when the user pans back.
 */
private suspend fun MapState.isMarkerHidden(place: MapPlace): Boolean {
    val size = viewport?.size ?: return false
    val at = screenLocationFromPosition(Position(longitude = place.longitude, latitude = place.latitude)) ?: return false
    if (at.x < 0.dp || at.y < 0.dp || at.x > size.width || at.y > size.height) return false
    // The middle of the marker, which is anchored at its bottom.
    val drawn = try {
        queryRenderedFeatures(
            offset = DpOffset(at.x, at.y - MarkerSize / 2),
            layerIds = setOf(MARKERS_LAYER),
            predicate = feature[PROPERTY_ID].convertToString() eq const(place.id),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.w(e) { "Marker query failed" }
        return false
    }
    return drawn.isEmpty()
}

/** The `text-font` of the loaded style's symbol layers, in the style's order (null where a layer sets none). */
private suspend fun MapState.styleFontStacks(): List<List<String>?> =
    style.layers
        .filter { it.type == "symbol" && it.id !in setOf(CLUSTER_COUNT_LAYER, MARKERS_LAYER) }
        .map { layer ->
            (layer.getProperty("text-font") as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        }

/** The places as a GeoJSON feature collection of points with their id and name. */
private fun List<MapPlace>.toGeoJson(): String = buildJsonObject {
    put("type", "FeatureCollection")
    putJsonArray("features") {
        for (place in this@toGeoJson) {
            add(
                buildJsonObject {
                    put("type", "Feature")
                    putJsonObject("geometry") {
                        put("type", "Point")
                        put("coordinates", buildJsonArray { add(place.longitude); add(place.latitude) })
                    }
                    putJsonObject("properties") {
                        put(PROPERTY_ID, place.id)
                        put("name", place.name)
                    }
                },
            )
        }
    }
}.toString()

/**
 * The tapped marker's bubble (legacy Google info window, task 1.2): a white card with barely rounded corners, a
 * shadow and a tail pointing at the marker; the name in the system font, bold, 15 sp, black (cap height measured against the legacy capture). A button opening the
 * entity's detail.
 */
@Composable
fun MarkerBubble(name: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = RoundedCornerShape(2.dp),
            color = Color.White,
            shadowElevation = 2.dp,
            modifier = Modifier.widthIn(max = 280.dp).clickable(role = Role.Button, onClick = onClick),
        ) {
            Text(
                name,
                color = Color.Black,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Canvas(modifier = Modifier.size(width = 12.dp, height = 6.dp)) {
            drawPath(
                Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width / 2, size.height)
                    close()
                },
                color = Color.White,
            )
        }
    }
}

@Preview
@Composable
private fun MarkerBubblePreview() {
    AppTheme { MarkerBubble(name = "El Salto. Cooperativa Editorial S. Coop.", onClick = {}) }
}
