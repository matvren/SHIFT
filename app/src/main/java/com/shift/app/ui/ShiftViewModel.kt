package com.shift.app.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shift.app.data.Api
import com.shift.app.data.FocusRequest
import com.shift.app.data.Geo
import com.shift.app.data.GeoPoint
import com.shift.app.data.MoveMode
import com.shift.app.data.PersistedState
import com.shift.app.data.PickTarget
import com.shift.app.data.PlaceSuggestion
import com.shift.app.data.Places
import com.shift.app.data.QuickPlace
import com.shift.app.data.RecentPlace
import com.shift.app.data.Repository
import com.shift.app.data.RoutePlan
import com.shift.app.data.SavedPlace
import com.shift.app.location.MockController
import com.shift.app.location.MockState
import com.shift.app.location.MockStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class ShiftViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repository(app)
    private val _persisted = MutableStateFlow(PersistedState())
    val persisted: StateFlow<PersistedState> = _persisted.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    val mock: StateFlow<MockState> = MockController.state
    val address = MutableStateFlow<String?>(null)
    val realLocation = MutableStateFlow<GeoPoint?>(null)
    val focus = MutableStateFlow<FocusRequest?>(null)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages

    // Search
    val searchQuery = MutableStateFlow("")
    val searchResults = MutableStateFlow<List<PlaceSuggestion>>(emptyList())
    val searching = MutableStateFlow(false)
    private var searchJob: Job? = null
    private var addressJob: Job? = null

    // Movement planning
    val moveMode = MutableStateFlow(MoveMode.WALKING)
    val moveFrom = MutableStateFlow<GeoPoint?>(null)
    val moveFromName = MutableStateFlow<String?>(null)
    val moveTo = MutableStateFlow<GeoPoint?>(null)
    val moveToName = MutableStateFlow<String?>(null)
    val moveSpeedKmh = MutableStateFlow(MoveMode.WALKING.speedKmh)
    val fixedDurationMin = MutableStateFlow<Float?>(null)
    val route = MutableStateFlow<RoutePlan?>(null)
    val routeLoading = MutableStateFlow(false)
    val routeNotice = MutableStateFlow<String?>(null)
    val pickMode = MutableStateFlow<PickTarget?>(null)

    private var locListener: LocationListener? = null
    private var autoFromSet = false
    private var autoToSet = false

    init {
        viewModelScope.launch {
            repo.state.collect { st ->
                _persisted.value = st
                _loaded.value = true
                MockController.applySettings(st.updateIntervalMs.toLong(), st.accuracyM, st.detailedNotification)
            }
        }
        MockController.refresh(app)
    }

    private fun tr(en: String, es: String): String = if (_persisted.value.language == "ES") es else en

    private fun message(text: String) {
        _messages.tryEmit(text)
    }

    // ---------- Lifecycle ----------

    fun onAppResume() {
        val ctx = getApplication<Application>()
        MockController.refresh(ctx)
        startRealLocation()
    }

    fun refreshConfig() {
        MockController.refresh(getApplication())
    }

    @SuppressLint("MissingPermission")
    fun startRealLocation() {
        val ctx = getApplication<Application>()
        val fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) return
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try {
            // Only the network provider is read, so the reading stays the real location while GPS is mocked.
            val last = runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
            if (last != null) applyReal(GeoPoint(last.latitude, last.longitude))
            if (locListener == null) {
                val listener = LocationListener { loc -> applyReal(GeoPoint(loc.latitude, loc.longitude)) }
                locListener = listener
                runCatching {
                    lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5000L, 3f, listener, Looper.getMainLooper())
                }
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    private fun applyReal(p: GeoPoint) {
        // While SHIFT mocks the network provider, do not overwrite the real marker with mock data.
        if (MockController.serviceRunning) return
        realLocation.value = p
        if (!autoFromSet) {
            autoFromSet = true
            if (moveFrom.value == null) {
                moveFrom.value = p
                moveFromName.value = tr("My location", "Mi ubicación")
            }
        }
    }

    // ---------- Target selection ----------

    fun selectPoint(point: GeoPoint, name: String? = null, subtitle: String? = null) {
        if (!Geo.isValid(point)) {
            message(tr("That point is not a valid coordinate.", "Ese punto no es una coordenada válida."))
            return
        }
        MockController.setTarget(point, name)
        address.value = subtitle
        addressJob?.cancel()
        if (subtitle == null) {
            addressJob = viewModelScope.launch {
                delay(400)
                val res = Api.reverseGeocode(point)
                if (res != null && mock.value.target == point) address.value = res
            }
        }
    }

    fun onMapTap(point: GeoPoint) {
        val pick = pickMode.value
        if (pick != null) {
            completePick(point)
            return
        }
        selectPoint(point)
    }

    // ---------- Search ----------

    fun onSearchQuery(q: String) {
        searchQuery.value = q
        searchJob?.cancel()
        val trimmed = q.trim()
        if (trimmed.length < 2) {
            searchResults.value = emptyList()
            searching.value = false
            return
        }
        searchJob = viewModelScope.launch {
            delay(350)
            searching.value = true
            val res = Api.search(trimmed)
            searching.value = false
            if (searchQuery.value == q) searchResults.value = res
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        searchQuery.value = ""
        searchResults.value = emptyList()
        searching.value = false
    }

    fun selectSearchResult(s: PlaceSuggestion) {
        val p = GeoPoint(s.lat, s.lon)
        selectPoint(p, s.name, s.detail)
        addRecent(s.name, p)
        requestFocus(p, 14.0)
        clearSearch()
    }

    fun requestFocus(p: GeoPoint, zoom: Double = 14.0) {
        focus.value = FocusRequest(p, zoom)
    }

    fun consumeFocus() {
        focus.value = null
    }

    // ---------- Mock control ----------

    private fun applySettings() {
        val st = _persisted.value
        MockController.applySettings(st.updateIntervalMs.toLong(), st.accuracyM, st.detailedNotification)
    }

    fun startStatic() {
        val ctx = getApplication<Application>()
        val s = mock.value
        if (s.isTransitioning) return
        if (s.status == MockStatus.ACTIVE) return
        if (s.status == MockStatus.PAUSED) {
            MockController.resume(ctx)
            return
        }
        val target = s.target
        if (target == null) {
            message(tr("Choose a location first. Tap the map or pick a destination.", "Elige una ubicación primero."))
            return
        }
        addRecent(s.targetName, target)
        applySettings()
        MockController.start(ctx, target, s.targetName ?: address.value, null, null, 0f, null)
    }

    fun stopMock() {
        MockController.stop(getApplication())
    }

    fun pauseMock() {
        MockController.pause(getApplication())
    }

    fun resumeMock() {
        MockController.resume(getApplication())
    }

    // ---------- Quick places ----------

    fun selectQuick(place: QuickPlace) {
        val p = GeoPoint(place.lat, place.lon)
        selectPoint(p, place.name, place.country)
        addRecent(place.name, p)
        requestFocus(p, 13.0)
    }

    fun addCustomPlace(name: String, lat: Double, lon: Double) {
        val place = QuickPlace(
            id = "c-" + UUID.randomUUID().toString(),
            name = name.trim(),
            country = tr("Custom place", "Lugar personalizado"),
            code = "MY",
            lat = lat,
            lon = lon,
            categories = listOf(Places.CAT_CUSTOM),
            tz = "",
            custom = true
        )
        viewModelScope.launch { repo.update { it.copy(customs = it.customs + place) } }
    }

    fun updateCustomPlace(id: String, name: String, lat: Double, lon: Double) {
        viewModelScope.launch {
            repo.update { st ->
                st.copy(customs = st.customs.map {
                    if (it.id == id) it.copy(name = name.trim(), lat = lat, lon = lon) else it
                })
            }
        }
        if (mock.value.targetName == null || true) {
            // If the edited place is the current target, refresh its name.
            val edited = _persisted.value.customs.firstOrNull { it.id == id }
            val target = mock.value.target
            if (edited != null && target != null && Geo.distanceMeters(edited.point(), target) < 1.0) {
                MockController.setTarget(target, name.trim())
            }
        }
    }

    private fun QuickPlace.point() = GeoPoint(lat, lon)

    fun deleteCustomPlace(id: String) {
        viewModelScope.launch { repo.update { st -> st.copy(customs = st.customs.filterNot { it.id == id }) } }
    }

    // ---------- Recents ----------

    fun addRecent(name: String?, point: GeoPoint) {
        viewModelScope.launch {
            repo.update { st ->
                val label = name?.takeIf { it.isNotBlank() } ?: address.value ?: Geo.formatPoint(point)
                val filtered = st.recents.filterNot { Geo.distanceMeters(GeoPoint(it.lat, it.lon), point) < 25.0 }
                val item = RecentPlace(UUID.randomUUID().toString(), label, point.lat, point.lon, System.currentTimeMillis())
                st.copy(recents = (listOf(item) + filtered).take(25))
            }
        }
    }

    fun selectRecent(r: RecentPlace) {
        selectPoint(r.point, r.name)
        requestFocus(r.point, 14.0)
    }

    fun removeRecent(id: String) {
        viewModelScope.launch { repo.update { st -> st.copy(recents = st.recents.filterNot { it.id == id }) } }
    }

    // ---------- Favourites ----------

    fun isFavourite(point: GeoPoint?): Boolean {
        if (point == null) return false
        return _persisted.value.favourites.any { Geo.distanceMeters(it.point, point) < 25.0 }
    }

    fun toggleFavourite() {
        val target = mock.value.target ?: return
        if (isFavourite(target)) {
            viewModelScope.launch {
                repo.update { st ->
                    st.copy(favourites = st.favourites.filterNot { Geo.distanceMeters(it.point, target) < 25.0 })
                }
            }
            message(tr("Removed from favourites", "Eliminado de favoritos"))
        } else {
            val label = mock.value.targetName?.takeIf { it.isNotBlank() }
                ?: address.value?.takeIf { it.isNotBlank() }
                ?: Geo.formatPoint(target)
            viewModelScope.launch {
                repo.update { st ->
                    if (st.favourites.any { Geo.distanceMeters(it.point, target) < 25.0 }) st
                    else st.copy(
                        favourites = listOf(SavedPlace(UUID.randomUUID().toString(), label, target.lat, target.lon, System.currentTimeMillis())) + st.favourites
                    )
                }
            }
            message(tr("Saved to favourites", "Guardado en favoritos"))
        }
    }

    fun updateFavourite(id: String, name: String, lat: Double, lon: Double) {
        viewModelScope.launch {
            repo.update { st ->
                st.copy(favourites = st.favourites.map { if (it.id == id) it.copy(name = name.trim(), lat = lat, lon = lon) else it })
            }
        }
    }

    fun removeFavourite(id: String) {
        viewModelScope.launch { repo.update { st -> st.copy(favourites = st.favourites.filterNot { it.id == id }) } }
    }

    fun selectFavourite(f: SavedPlace) {
        selectPoint(f.point, f.name)
        requestFocus(f.point, 14.0)
    }

    // ---------- Movement planning ----------

    fun prepareMovementDefaults() {
        if (moveTo.value == null && !autoToSet) {
            autoToSet = true
            val s = mock.value
            if (s.target != null) {
                moveTo.value = s.target
                moveToName.value = s.targetName ?: address.value ?: Geo.formatPoint(s.target)
            }
        }
        if (moveFrom.value == null) {
            realLocation.value?.let {
                moveFrom.value = it
                moveFromName.value = tr("My location", "Mi ubicación")
            }
        }
    }

    fun invalidateRoute() {
        route.value = null
        routeNotice.value = null
    }

    fun setMoveMode(m: MoveMode) {
        moveMode.value = m
        val speed = if (m == MoveMode.CUSTOM) moveSpeedKmh.value.coerceIn(m.minKmh, m.maxKmh) else m.speedKmh
        moveSpeedKmh.value = speed
        invalidateRoute()
    }

    fun setMoveSpeed(kmh: Float) {
        moveSpeedKmh.value = kmh.coerceIn(moveMode.value.minKmh, moveMode.value.maxKmh)
    }

    fun setFixedDuration(min: Float?) {
        fixedDurationMin.value = min
    }

    fun setFrom(point: GeoPoint, name: String?) {
        moveFrom.value = point
        moveFromName.value = name ?: Geo.formatPoint(point)
        invalidateRoute()
    }

    fun setTo(point: GeoPoint, name: String?) {
        moveTo.value = point
        moveToName.value = name ?: Geo.formatPoint(point)
        invalidateRoute()
    }

    fun startPick(target: PickTarget) {
        pickMode.value = target
    }

    fun cancelPick() {
        pickMode.value = null
    }

    fun completePick(point: GeoPoint) {
        val mode = pickMode.value ?: return
        pickMode.value = null
        if (mode == PickTarget.FROM) {
            moveFrom.value = point
            moveFromName.value = Geo.formatPoint(point)
        } else {
            moveTo.value = point
            moveToName.value = Geo.formatPoint(point)
        }
        invalidateRoute()
        viewModelScope.launch {
            val name = Api.reverseGeocode(point)
            if (name != null) {
                if (mode == PickTarget.FROM && moveFrom.value == point) moveFromName.value = name
                if (mode == PickTarget.TO && moveTo.value == point) moveToName.value = name
            }
        }
    }

    private suspend fun ensureRoute(): RoutePlan? {
        val from = moveFrom.value
        val to = moveTo.value
        if (from == null || to == null) {
            message(tr("Choose a starting point and a destination.", "Elige un punto de partida y un destino."))
            return null
        }
        if (Geo.distanceMeters(from, to) < 5.0) {
            routeNotice.value = tr(
                "Start and destination are too close. Move one of them.",
                "El inicio y el destino están demasiado cerca. Mueve uno de ellos."
            )
            return null
        }
        routeLoading.value = true
        routeNotice.value = null
        val foot = moveMode.value.foot
        val fetched = try {
            Api.route(from, to, foot)
        } catch (e: Exception) {
            null
        }
        routeLoading.value = false
        val plan = if (fetched != null && fetched.points.size >= 2) {
            fetched
        } else {
            val detail = Api.lastRoutingError?.takeIf { it.isNotBlank() }
            val suffixEn = if (detail != null) " ($detail)" else ""
            routeNotice.value = tr(
                "No route was available from the routing service$suffixEn. SHIFT will move in a straight line between the points.",
                "No hay ruta disponible del servicio$suffixEn. SHIFT se moverá en línea recta entre los puntos."
            )
            Geo.straightRoute(from, to)
        }
        route.value = plan
        return plan
    }

    fun planRoute() {
        viewModelScope.launch { ensureRoute() }
    }

    /** Speed used for the plan (m/s), taking a fixed duration into account. */
    fun effectiveSpeedMs(plan: RoutePlan? = route.value): Double {
        if (plan == null) return moveSpeedKmh.value / 3.6
        val fixed = fixedDurationMin.value?.takeIf { it > 0f }?.times(60.0)
        return if (fixed != null) plan.distanceM / fixed else (moveSpeedKmh.value / 3.6)
    }

    fun startMovement() {
        val ctx = getApplication<Application>()
        if (mock.value.isTransitioning) return
        if (mock.value.status == MockStatus.ACTIVE && mock.value.route != null) return
        if (mock.value.status == MockStatus.PAUSED && mock.value.route != null) {
            MockController.resume(ctx)
            return
        }
        viewModelScope.launch {
            val plan = route.value ?: ensureRoute() ?: return@launch
            val to = moveTo.value ?: return@launch
            val mode = moveMode.value
            val name = moveToName.value ?: Geo.formatPoint(to)
            val fixed = fixedDurationMin.value?.takeIf { it > 0f }?.times(60.0)
            val speedMs = (moveSpeedKmh.value / 3.6).toFloat()
            // A static mock may still be running. Stop it first so the service can start the route.
            if (MockController.serviceRunning) {
                MockController.stop(ctx)
                var waited = 0
                while (MockController.serviceRunning && waited < 4000) {
                    delay(50)
                    waited += 50
                }
                if (MockController.serviceRunning) {
                    message(tr("Could not stop the current mock location. Try again.", "No se pudo detener la ubicación simulada. Inténtalo de nuevo."))
                    return@launch
                }
            }
            addRecent(moveToName.value, to)
            applySettings()
            address.value = null
            addressJob?.cancel()
            addressJob = viewModelScope.launch {
                delay(300)
                val res = Api.reverseGeocode(to)
                if (res != null && mock.value.target == to) address.value = res
            }
            MockController.start(ctx, to, name, plan, mode, speedMs, fixed)
        }
    }

    // ---------- Settings ----------

    private fun updatePrefs(transform: (PersistedState) -> PersistedState) {
        viewModelScope.launch { repo.update(transform) }
    }

    fun setTheme(mode: String) = updatePrefs { it.copy(theme = mode) }
    fun setLanguage(lang: String) = updatePrefs { it.copy(language = lang) }
    fun setMapStyle(style: String) = updatePrefs { it.copy(mapStyle = style) }
    fun setUpdateInterval(ms: Int) = updatePrefs { it.copy(updateIntervalMs = ms) }
    fun setAccuracy(m: Float) = updatePrefs { it.copy(accuracyM = m) }
    fun setDetailedNotification(v: Boolean) = updatePrefs { it.copy(detailedNotification = v) }
    fun setOnboarded() = updatePrefs { it.copy(onboarded = true) }
}
