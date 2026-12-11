package com.homeremote.app

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.homeremote.app.data.Device
import com.homeremote.app.data.DeviceRepository
import com.homeremote.app.data.DeviceType
import com.homeremote.app.net.Discovery
import com.homeremote.app.net.FoundDevice
import com.homeremote.app.net.LgTvClient
import com.homeremote.app.net.PcClient
import com.homeremote.app.net.WakeOnLan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = DeviceRepository(app)
    val devices = repo.devices
    val selectedId = repo.selectedId

    val tv = LgTvClient()
    val pc = PcClient(viewModelScope)

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()
    private val _scanResults = MutableStateFlow<List<FoundDevice>>(emptyList())
    val scanResults: StateFlow<List<FoundDevice>> = _scanResults.asStateFlow()

    init {
        // Persist the pairing key the moment the TV hands it out.
        tv.onClientKey = { id, key -> repo.updateToken(id, key) }
    }

    fun select(device: Device) = repo.select(device.id)

    fun save(device: Device) = repo.upsert(device)

    fun delete(device: Device) {
        if (repo.selectedId.value == device.id) disconnectAll()
        repo.delete(device.id)
    }

    /** (Re)connects to the currently selected device using the freshest saved data. */
    fun connectSelected() {
        val d = repo.current() ?: return
        when (d.type) {
            DeviceType.LG_WEBOS -> { pc.disconnect(); tv.connect(d) }
            DeviceType.PC -> { tv.disconnect(); pc.connect(d) }
        }
    }

    fun disconnectAll() {
        tv.disconnect()
        pc.disconnect()
    }

    /** Clears the saved pairing key and reconnects so the TV shows the pairing prompt again. */
    fun forgetPairingAndReconnect() {
        val d = repo.current() ?: return
        repo.updateToken(d.id, "")
        connectSelected()
    }

    fun wake(device: Device) {
        viewModelScope.launch {
            val err = WakeOnLan.send(device.mac)
            toast(err ?: "Wake-on-LAN packet sent")
        }
    }

    fun scan(type: DeviceType) {
        if (_scanning.value) return
        viewModelScope.launch {
            _scanning.value = true
            _scanResults.value = emptyList()
            _scanResults.value = Discovery.scan(type)
            _scanning.value = false
            if (_scanResults.value.isEmpty()) toast("No devices found - enter the IP address manually")
        }
    }

    fun clearScan() { _scanResults.value = emptyList() }

    private fun toast(msg: String) =
        Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()

    override fun onCleared() {
        disconnectAll()
        super.onCleared()
    }
}
