package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.LocationLog
import com.example.data.repository.LocationRepository
import com.example.util.PhoneNumberResolver
import com.example.util.TraceResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ScanStatus {
    object Idle : ScanStatus
    data class Scanning(val progress: Float, val stage: String) : ScanStatus
    data class Success(val result: TraceResult) : ScanStatus
    data class Error(val message: String) : ScanStatus
}

data class GPSState(
    val isGranted: Boolean = false,
    val isTracking: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitude: Double? = null,
    val speed: Float? = null,
    val accuracy: Float? = null,
    val error: String? = null
)

class LocationViewModel(
    application: Application,
    private val repository: LocationRepository
) : AndroidViewModel(application) {

    // Trace status
    private val _scanStatus = MutableStateFlow<ScanStatus>(ScanStatus.Idle)
    val scanStatus: StateFlow<ScanStatus> = _scanStatus.asStateFlow()

    // GPS Status
    private val _gpsState = MutableStateFlow(GPSState())
    val gpsState: StateFlow<GPSState> = _gpsState.asStateFlow()

    // Historical Logs
    val historicalLogs: StateFlow<List<LocationLog>> = repository.allLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setPermissionStatus(granted: Boolean) {
        _gpsState.value = _gpsState.value.copy(isGranted = granted)
    }

    fun setGPSTracking(active: Boolean) {
        _gpsState.value = _gpsState.value.copy(isTracking = active)
    }

    fun updateGPSLocation(
        lat: Double,
        lng: Double,
        alt: Double?,
        spd: Float?,
        acc: Float?
    ) {
        _gpsState.value = _gpsState.value.copy(
            latitude = lat,
            longitude = lng,
            altitude = alt,
            speed = spd,
            accuracy = acc,
            error = null
        )

        // Automatically log to Room if GPS tracking is active
        if (_gpsState.value.isTracking) {
            viewModelScope.launch {
                val speedText = spd?.let { String.format("%.1f m/s", it) } ?: "N/A"
                val accText = acc?.let { String.format("%.1f m", it) } ?: "N/A"
                repository.insertLog(
                    LocationLog(
                        type = "GPS",
                        target = "My Device",
                        latitude = lat,
                        longitude = lng,
                        address = "Active Tracking Point",
                        extraInfo = "Speed: $speedText, Acc: $accText"
                    )
                )
            }
        }
    }

    fun setGPSError(err: String) {
        _gpsState.value = _gpsState.value.copy(error = err)
    }

    // Trigger Phone Number Trace Simulation
    fun tracePhoneNumber(phoneNumber: String) {
        if (phoneNumber.isBlank() || phoneNumber.length < 7) {
            _scanStatus.value = ScanStatus.Error("Please enter a valid phone number (minimum 7 digits).")
            return
        }

        viewModelScope.launch {
            _scanStatus.value = ScanStatus.Scanning(0.05f, "Initializing signal scan...")
            delay(600)
            _scanStatus.value = ScanStatus.Scanning(0.20f, "Interposing international gateway routing...")
            delay(700)
            _scanStatus.value = ScanStatus.Scanning(0.45f, "Pinging network carrier channels...")
            delay(800)
            _scanStatus.value = ScanStatus.Scanning(0.70f, "Extracting sector coordinates & timezone...")
            delay(600)
            _scanStatus.value = ScanStatus.Scanning(0.90f, "Verifying channel status...")
            delay(500)

            val result = PhoneNumberResolver.resolve(phoneNumber)
            _scanStatus.value = ScanStatus.Success(result)

            // Save trace results to Historical Logs in database!
            repository.insertLog(
                LocationLog(
                    type = "PHONE_TRACE",
                    target = result.phoneNumber,
                    latitude = result.latitude,
                    longitude = result.longitude,
                    address = "${result.region}, ${result.country}",
                    extraInfo = "Carrier: ${result.carrier}, Active: ${result.activeStatus}"
                )
            )
        }
    }

    fun resetTrace() {
        _scanStatus.value = ScanStatus.Idle
    }

    fun pinCurrentLocation() {
        val currentGps = _gpsState.value
        val lat = currentGps.latitude
        val lng = currentGps.longitude
        if (lat != null && lng != null) {
            viewModelScope.launch {
                val speedText = currentGps.speed?.let { String.format("%.1f m/s", it) } ?: "N/A"
                val accText = currentGps.accuracy?.let { String.format("%.1f m", it) } ?: "N/A"
                repository.insertLog(
                    LocationLog(
                        type = "GPS",
                        target = "Pinned Spot",
                        latitude = lat,
                        longitude = lng,
                        address = "Manual Log Entry",
                        extraInfo = "Altitude: ${currentGps.altitude?.let { String.format("%.1f m", it) } ?: "N/A"}, Acc: $accText"
                    )
                )
            }
        } else {
            // Log a quick simulated or reference location if GPS is not ready/mocked in Android environment
            viewModelScope.launch {
                repository.insertLog(
                    LocationLog(
                        type = "GPS",
                        target = "Device Sector",
                        latitude = 37.7749,
                        longitude = -122.4194,
                        address = "Reference Benchmark Spot",
                        extraInfo = "Simulation / Dev Environment Fix"
                    )
                )
            }
        }
    }

    fun deleteLog(id: Int) {
        viewModelScope.launch {
            repository.deleteLogById(id)
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearAllLogs()
        }
    }
}

class LocationViewModelFactory(
    private val application: Application,
    private val repository: LocationRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LocationViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LocationViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
