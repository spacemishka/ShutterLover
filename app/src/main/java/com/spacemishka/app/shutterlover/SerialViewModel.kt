package com.spacemishka.app.shutterlover

import android.app.Application
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import com.hoho.android.usbserial.util.SerialInputOutputManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

class SerialViewModel(application: Application) : AndroidViewModel(application) {
    private val usbManager = application.getSystemService(Application.USB_SERVICE) as UsbManager
    private var usbSerialPort: UsbSerialPort? = null

    private val _serialData = MutableLiveData<String>()
    val serialData: LiveData<String> get() = _serialData

    fun initializeSerialConnection() {
        viewModelScope.launch {
            val availableDrivers = withContext(Dispatchers.IO) {
                UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)
            }
            if (availableDrivers.isNotEmpty()) {
                val driver = availableDrivers[0]
                val connection = usbManager.openDevice(driver.device)
                usbSerialPort = driver.ports[0]
                usbSerialPort?.open(connection)
                usbSerialPort?.setParameters(9600, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)

                val usbIoManager = SerialInputOutputManager(usbSerialPort, object : SerialInputOutputManager.Listener {
                    override fun onNewData(data: ByteArray) {
                        val receivedData = String(data)
                        _serialData.postValue(receivedData)
                    }

                    override fun onRunError(e: Exception) {
                        // Fehlerbehandlung
                    }
                })
                Executors.newSingleThreadExecutor().submit(usbIoManager)
            }
        }
    }
}