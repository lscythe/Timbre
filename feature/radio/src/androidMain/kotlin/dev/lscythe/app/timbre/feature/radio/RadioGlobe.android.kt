/*
 * Copyright (C) 2026 Lscythe
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package dev.lscythe.app.timbre.feature.radio

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.common.DefaultAppDispatchers
import dev.lscythe.app.timbre.core.resources.Res
import dev.lscythe.app.timbre.domain.radio.RadioCity
import java.io.InputStream
import java.util.zip.GZIPInputStream
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.maplibre.compose.ExperimentalMaplibreComposeApi
import org.maplibre.compose.MaplibreComposable
import org.maplibre.compose.camera.CameraAnimation
import org.maplibre.compose.camera.CameraConstraints
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expression.dsl.asNumber
import org.maplibre.compose.expression.dsl.branch
import org.maplibre.compose.expression.dsl.case
import org.maplibre.compose.expression.dsl.const
import org.maplibre.compose.expression.dsl.exponential
import org.maplibre.compose.expression.dsl.feature
import org.maplibre.compose.expression.dsl.interpolate
import org.maplibre.compose.expression.dsl.linear
import org.maplibre.compose.expression.dsl.lt
import org.maplibre.compose.expression.dsl.zoom
import org.maplibre.compose.expression.value.ProjectionType
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.GestureOptions
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.layer.BackgroundLayer
import org.maplibre.compose.layer.CircleLayer
import org.maplibre.compose.map.MapUiOptions
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.AttributionDefaults
import org.maplibre.compose.overlay.AttributionStyle
import org.maplibre.compose.overlay.BasicExpandingAttributionButton
import org.maplibre.compose.source.CustomGeometrySourceOptions
import org.maplibre.compose.source.GeoJsonData
import org.maplibre.compose.source.rememberCustomGeometrySource
import org.maplibre.compose.source.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.style.Projection
import org.maplibre.compose.style.StyleOptions
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.MultiPoint
import org.maplibre.spatialk.geojson.Position

private const val START_ZOOM = 2.2
private const val MIN_ZOOM = 1.0
private const val MAX_ZOOM = 8.0
private const val DETAIL_MIN_ZOOM = 3
private const val DETAIL_MAX_ZOOM = 7
private const val DETAIL_FADE_START = 3f
private const val DETAIL_FADE_END = 4f
private const val FULL_SIZE_AFTER_ZOOM = "fullSizeAfterZoom"
private const val EMPTY_GEO_JSON = """{"type":"FeatureCollection","features":[]}"""
private val DetailDotRadius = 4.dp
private const val PLACES_ATTRIBUTION =
    "Places: <a href=\"https://www.geonames.org\">GeoNames</a> (CC BY 4.0)"

@OptIn(ExperimentalMaplibreComposeApi::class)
private val GlobeStyle = StyleOptions { projection = Projection(ProjectionType.Globe) }

private val GlobeConstraints = CameraConstraints {
    minZoom = MIN_ZOOM
    maxZoom = MAX_ZOOM
}

private val GlobeGestures = GestureOptions {
    rotate { enabled = false }
    pitch { enabled = false }
}

private val GlobeUi = MapUiOptions { loadColor = RadioColors.DarkCanvas }

@Composable
internal actual fun RadioGlobe(
    cities: ImmutableList<RadioCity>,
    selectedCity: RadioCity?,
    homeCity: RadioCity?,
    onSelectCity: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier,
) {
    val currentCities by rememberUpdatedState(cities)
    val currentOnSelectCity by rememberUpdatedState(onSelectCity)
    val currentSelectedCity by rememberUpdatedState(selectedCity)
    var returnFlights by remember { mutableIntStateOf(0) }
    val mapState =
        rememberMapState(
            baseStyle = BaseStyle.Empty,
            styleOptions = GlobeStyle,
            initialCameraPosition =
                CameraPosition(
                    center = selectedCity?.position() ?: Position(0.0, 0.0),
                    zoom = START_ZOOM,
                ),
        ) {
            BackgroundLayer(id = "ocean") { color = const(RadioColors.DarkCard) }
            LandDots()
            DetailLandDots()
            CityDots(id = "cities", cities = cities, color = RadioColors.MapDot, scale = 1f)
            CityDots(
                id = "home",
                cities = listOfNotNull(homeCity).toImmutableList(),
                color = Color.White,
                scale = 2f,
            )
            CityDots(
                id = "selected",
                cities = listOfNotNull(selectedCity).toImmutableList(),
                color = RadioColors.RadioRed,
                scale = 3f,
            )
        }

    fun select(point: Position) {
        val city = currentCities.nearestTo(point.latitude, point.longitude) ?: return
        if (city.id == currentSelectedCity?.id) {
            returnFlights++
        } else {
            currentOnSelectCity(city.id)
        }
    }

    LaunchedEffect(selectedCity, returnFlights) {
        selectedCity?.let { city ->
            mapState.animateCamera(
                CameraUpdate(center = city.position()),
                CameraAnimation.Fly.Standard,
            )
        }
    }
    LaunchedEffect(mapState) {
        snapshotFlow { mapState.cameraMotion.gestureInProgress }
            .distinctUntilChanged()
            .drop(1)
            .filterNot { it }
            .collect { select(mapState.cameraPosition.center) }
    }

    Box(modifier = modifier) {
        MaplibreMap(
            modifier = Modifier.fillMaxSize(),
            state = mapState,
            viewportInsets = contentPadding,
            cameraConstraints = GlobeConstraints,
            gestureOptions = GlobeGestures,
            interactions =
                remember {
                    MapInteractions {
                        onClick { event ->
                            event.position?.let(::select)
                            ClickResult.Consume
                        }
                    }
                },
            uiOptions = GlobeUi,
        ) {
            MapCredits(modifier = Modifier.fillMaxSize().padding(contentPadding).padding(8.dp))
        }
        RadioCrosshair(
            isDragging = mapState.cameraMotion.gestureInProgress,
            contentPadding = contentPadding,
        )
    }
}

@Composable
private fun MapCredits(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.BottomEnd) {
        BasicExpandingAttributionButton(
            toggleButton = { onClick ->
                Box(
                    modifier =
                        Modifier.size(40.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = AttributionDefaults.icon(),
                        contentDescription = AttributionDefaults.contentDescription(),
                        colorFilter = ColorFilter.tint(Color.White),
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
            expandedStyle =
                AttributionStyle(
                    containerColor = RadioColors.DarkControl,
                    contentColor = Color.White,
                    textStyle = TextStyle(fontSize = 10.sp),
                ),
        )
    }
}

@Composable
@MaplibreComposable
private fun DetailLandDots() {
    val land by produceState<LandMask?>(null) { value = loadLandMask() }
    val mask = land ?: return
    val source =
        rememberCustomGeometrySource(options = DetailSourceOptions) { tile ->
            withContext(DefaultAppDispatchers.default) {
                mask.dotsIn(tile.zoomLevel, tile.x, tile.y).toFeatures(tile.zoomLevel)
            }
        }
    CircleLayer(id = "land-detail", source = source) {
        minZoom = DETAIL_FADE_START
        color = const(RadioColors.MapLand)
        radius =
            interpolate(
                linear(),
                zoom(),
                detailRadiusAt(3),
                detailRadiusAt(4),
                detailRadiusAt(5),
                detailRadiusAt(6),
                detailRadiusAt(7),
                detailRadiusAt(8),
            )
        opacity =
            interpolate(
                linear(),
                zoom(),
                DETAIL_FADE_START to const(0f),
                DETAIL_FADE_END to const(1f),
            )
    }
}

@Composable
@MaplibreComposable
private fun LandDots() {
    val land by
        produceState(EMPTY_GEO_JSON) {
            value = Res.readBytes("files/radio_land_dots.geojson").decodeToString()
        }
    val source = rememberGeoJsonSource(data = remember(land) { GeoJsonData.JsonString(land) })
    CircleLayer(id = "land", source = source) {
        maxZoom = DETAIL_FADE_END
        color = const(RadioColors.MapLand)
        radius =
            interpolate(
                exponential(2f),
                zoom(),
                MIN_ZOOM to const(1.4.dp),
                DETAIL_FADE_END to const(11.2.dp),
            )
        opacity =
            interpolate(
                linear(),
                zoom(),
                DETAIL_FADE_START to const(1f),
                DETAIL_FADE_END to const(0f),
            )
    }
}

@Composable
@MaplibreComposable
private fun CityDots(id: String, cities: ImmutableList<RadioCity>, color: Color, scale: Float) {
    val source =
        rememberGeoJsonSource(
            data = remember(cities) { GeoJsonData.JsonString(cities.toGeoJson()) }
        ) {
            attributionHtml = PLACES_ATTRIBUTION
        }
    CircleLayer(id = id, source = source) {
        this.color = const(color)
        radius =
            interpolate(
                linear(),
                zoom(),
                MIN_ZOOM to const(dotRadius(1.2.dp, scale)),
                6 to const(dotRadius(3.dp, scale)),
            )
    }
}

private val DetailSourceOptions = CustomGeometrySourceOptions {
    minZoom = DETAIL_MIN_ZOOM
    maxZoom = DETAIL_MAX_ZOOM
}

private fun detailRadiusAt(zoom: Int) =
    zoom to
        case(
            branch(
                feature[FULL_SIZE_AFTER_ZOOM].asNumber() lt const(zoom),
                const(DetailDotRadius),
            ),
            fallback = const(0.dp),
        )

private suspend fun loadLandMask(): LandMask =
    withContext(DefaultAppDispatchers.default) {
        val compressed = Res.readBytes("files/radio_land_mask.gzip")
        LandMask(GZIPInputStream(compressed.inputStream()).use(InputStream::readBytes))
    }

private fun LandDotTile.toFeatures(zoom: Int): FeatureCollection<MultiPoint, JsonObject> =
    FeatureCollection(
        listOf(settled to zoom - 1, growing to zoom)
            .filter { (dots, _) -> dots.isNotEmpty() }
            .map { (dots, fullSizeAfterZoom) ->
                Feature(
                    geometry =
                        MultiPoint(
                            dots.map { dot ->
                                Position(longitude = dot.longitude, latitude = dot.latitude)
                            }
                        ),
                    properties =
                        buildJsonObject { put(FULL_SIZE_AFTER_ZOOM, fullSizeAfterZoom) },
                )
            }
    )

private fun dotRadius(radius: Dp, scale: Float): Dp = radius * scale

private fun List<RadioCity>.toGeoJson(): String =
    joinToString(
        separator = ",",
        prefix =
            """{"type":"Feature","properties":{},""" +
                """"geometry":{"type":"MultiPoint","coordinates":[""",
        postfix = "]}}",
    ) {
        "[${it.longitude},${it.latitude}]"
    }

private fun RadioCity.position() = Position(longitude = longitude, latitude = latitude)
