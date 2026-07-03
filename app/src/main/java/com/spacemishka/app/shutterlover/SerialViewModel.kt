package com.spacemishka.app.shutterlover

import android.app.Application
import android.hardware.usb.UsbManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import com.hoho.android.usbserial.util.SerialInputOutputManager
import com.spacemishka.app.shutterlover.data.Camera
import com.spacemishka.app.shutterlover.data.CameraObject
import com.spacemishka.app.shutterlover.data.ShutterMeasurement
import com.spacemishka.app.shutterlover.data.ShutterRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.jvm.Volatile

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

class SerialViewModel(application: Application, private val repository: ShutterRepository) : AndroidViewModel(application) {
    private val usbManager = application.getSystemService(Application.USB_SERVICE) as UsbManager
    private var usbSerialPort: UsbSerialPort? = null
    private var usbIoManager: SerialInputOutputManager? = null
    private var executorService: ExecutorService? = null

    // Reactive data flows
    val allCamerasFlow: Flow<List<Camera>> = repository.allCameras
    val camerasWithMeasurementsFlow: Flow<List<Camera>> = repository.camerasWithMeasurements

    fun getCameraObjectsFlow(cameraId: Int): Flow<List<CameraObject>> = repository.getCameraObjects(cameraId)
    fun getMeasurementsFlow(cameraObjectId: String): Flow<List<ShutterMeasurement>> = repository.getMeasurements(cameraObjectId)

    // UI state
    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<ConnectionStatus> get() = _connectionStatus

    private val _serialLogs = MutableStateFlow<List<String>>(emptyList())
    val serialLogs: StateFlow<List<String>> get() = _serialLogs

    private val _lastMeasurement = MutableStateFlow<ShutterMeasurement?>(null)
    val lastMeasurement: StateFlow<ShutterMeasurement?> get() = _lastMeasurement

    private val _targetShutterSpeedDenominator = MutableStateFlow<Int?>(null)
    val targetShutterSpeedDenominator: StateFlow<Int?> get() = _targetShutterSpeedDenominator

    @Volatile var activeCameraObjectSerial: String? = null
    private val serialBuffer = StringBuilder()

    fun addCamera(camera: Camera) {
        viewModelScope.launch {
            repository.insertCamera(camera)
        }
    }

    fun addCameraObject(serialNumber: String, cameraId: Int) {
        viewModelScope.launch {
            repository.insertCameraObject(CameraObject(serialNumber, cameraId))
        }
    }

    fun deleteCamera(cameraId: Int) {
        viewModelScope.launch {
            repository.deleteCamera(cameraId)
        }
    }

    fun deleteCameraObject(serialNumber: String) {
        viewModelScope.launch {
            repository.deleteCameraObject(serialNumber)
        }
    }

    fun deleteShutterMeasurement(measurementId: Int) {
        viewModelScope.launch {
            repository.deleteShutterMeasurement(measurementId)
        }
    }

    fun clearLogs() {
        _serialLogs.value = emptyList()
    }

    fun setTargetShutterSpeedDenominator(denominator: Int?) {
        _targetShutterSpeedDenominator.value = denominator
    }

    fun clearMeasurementsForActiveObject() {
        val serial = activeCameraObjectSerial ?: return
        viewModelScope.launch {
            repository.clearMeasurementsForCameraObject(serial)
            _lastMeasurement.value = null
            logMessage("Wiped all session measurements from database.")
        }
    }

    fun initializeSerialConnection() {
        connectSerial()
    }

    fun connectSerial() {
        if (_connectionStatus.value == ConnectionStatus.CONNECTED || _connectionStatus.value == ConnectionStatus.CONNECTING) {
            return
        }
        _connectionStatus.value = ConnectionStatus.CONNECTING
        logMessage("Connecting to USB Serial device...")
        
        viewModelScope.launch {
            try {
                val availableDrivers = withContext(Dispatchers.IO) {
                    UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)
                }
                if (availableDrivers.isEmpty()) {
                    _connectionStatus.value = ConnectionStatus.ERROR
                    logMessage("No USB Serial Devices found.")
                    return@launch
                }

                val driver = availableDrivers[0]
                val connection = withContext(Dispatchers.IO) {
                    usbManager.openDevice(driver.device)
                }
                if (connection == null) {
                    _connectionStatus.value = ConnectionStatus.ERROR
                    logMessage("Failed to open USB device: Permission denied or device busy.")
                    return@launch
                }

                val port = driver.ports[0]
                withContext(Dispatchers.IO) {
                    port.open(connection)
                    port.setParameters(9600, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
                }
                usbSerialPort = port

                val executor = Executors.newSingleThreadExecutor()
                executorService = executor

                val manager = SerialInputOutputManager(port, object : SerialInputOutputManager.Listener {
                    override fun onNewData(data: ByteArray) {
                        handleRawBytes(data)
                    }

                    override fun onRunError(e: Exception) {
                        viewModelScope.launch {
                            logMessage("Serial error: ${e.message}")
                            disconnectSerial()
                        }
                    }
                })
                usbIoManager = manager
                executor.submit(manager)

                _connectionStatus.value = ConnectionStatus.CONNECTED
                logMessage("Connected successfully to ${driver.device.deviceName}")
            } catch (e: Exception) {
                _connectionStatus.value = ConnectionStatus.ERROR
                logMessage("Error establishing connection: ${e.message}")
                disconnectSerial()
            }
        }
    }

    fun disconnectSerial() {
        viewModelScope.launch(Dispatchers.IO) {
            usbIoManager?.stop()
            usbIoManager = null

            executorService?.shutdownNow()
            executorService = null

            try {
                usbSerialPort?.close()
            } catch (e: Exception) {
                // Ignore close error
            }
            usbSerialPort = null

            _connectionStatus.value = ConnectionStatus.DISCONNECTED
            logMessage("Disconnected.")
        }
    }

    private fun handleRawBytes(data: ByteArray) {
        val receivedStr = String(data, Charsets.US_ASCII)
        viewModelScope.launch(Dispatchers.Default) {
            synchronized(serialBuffer) {
                serialBuffer.append(receivedStr)
                var newlineIndex = serialBuffer.indexOf("\n")
                while (newlineIndex != -1) {
                    val line = serialBuffer.substring(0, newlineIndex).trim()
                    serialBuffer.delete(0, newlineIndex + 1)
                    if (line.isNotEmpty()) {
                        viewModelScope.launch(Dispatchers.Main) {
                            parseAndProcessLine(line)
                        }
                    }
                    newlineIndex = serialBuffer.indexOf("\n")
                }
            }
        }
    }

    private fun parseAndProcessLine(line: String) {
        logMessage("RX: $line")
        try {
            val numbers = Regex("\\d+").findAll(line).map { it.value.toInt() }.toList()
            if (numbers.size >= 6) {
                val measurement = ShutterMeasurement(
                    id = 0,
                    cameraObjectId = activeCameraObjectSerial ?: "",
                    bottomLeftOpen = numbers[0],
                    bottomLeftClose = numbers[1],
                    centerOpen = numbers[2],
                    centerClose = numbers[3],
                    topRightOpen = numbers[4],
                    topRightClose = numbers[5],
                    timestamp = System.currentTimeMillis()
                )

                _lastMeasurement.value = measurement

                activeCameraObjectSerial?.let { serial ->
                    viewModelScope.launch {
                        repository.insertShutterMeasurement(measurement)
                        logMessage("Saved measurement to database.")
                    }
                }
            }
        } catch (e: Exception) {
            logMessage("Parse warning: ${e.message}")
        }
    }

    fun simulateMeasurement() {
        viewModelScope.launch {
            val baseOpen = 1000
            val baseClose = 5000 // 4000us -> 4ms -> 1/250s

            val bottomLeftOpen = baseOpen + (-20..20).random()
            val bottomLeftClose = baseClose + (-30..30).random()
            val centerOpen = baseOpen + (-10..10).random()
            val centerClose = baseClose + (-15..15).random()
            val topRightOpen = baseOpen + 400 + (-25..25).random() // Curtain travel delay
            val topRightClose = baseClose + 420 + (-40..40).random()

            val line = "M: $bottomLeftOpen,$bottomLeftClose,$centerOpen,$centerClose,$topRightOpen,$topRightClose"
            parseAndProcessLine(line)
        }
    }

    private fun logMessage(message: String) {
        viewModelScope.launch(Dispatchers.Main) {
            _serialLogs.value = _serialLogs.value.takeLast(99) + message
        }
    }

    override fun onCleared() {
        super.onCleared()
        usbIoManager?.stop()
        usbIoManager = null
        executorService?.shutdownNow()
        executorService = null
        try {
            usbSerialPort?.close()
        } catch (e: Exception) {
            // Ignored
        }
        usbSerialPort = null
    }
}