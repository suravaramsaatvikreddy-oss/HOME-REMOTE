package com.homeremote.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.homeremote.app.AppViewModel
import com.homeremote.app.data.Device
import com.homeremote.app.net.ConnectionState
import com.homeremote.app.net.TvApp

@Composable
fun TvRemoteScreen(vm: AppViewModel, device: Device, padding: PaddingValues) {
    val tv = vm.tv
    val state by tv.state.collectAsStateWithLifecycle()
    val ok = state is ConnectionState.Connected

    var showApps by remember { mutableStateOf(false) }
    var apps by remember { mutableStateOf<List<TvApp>?>(null) }
    var showToast by remember { mutableStateOf(false) }

    Column(
        Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ConnectionBar(
            state, device.name,
            onReconnect = { vm.connectSelected() },
            onForgetPairing = { vm.forgetPairingAndReconnect() }
        )

        SectionTitle("Power & screen")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextKey("Power off", ok, Modifier.weight(1f)) { tv.powerOff() }
            TextKey("Screen off", ok, Modifier.weight(1f)) { tv.screenOff() }
            TextKey("Screen on", ok, Modifier.weight(1f)) { tv.screenOn() }
        }
        if (device.mac.isNotBlank()) {
            TextKey("Power on (Wake-on-LAN)", true, Modifier.fillMaxWidth()) { vm.wake(device) }
        }

        SectionTitle("Volume & channel")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IconKey(Icons.Default.VolumeUp, "Volume up", ok) { tv.volumeUp() }
                IconKey(Icons.Default.VolumeOff, "Mute", ok) { tv.toggleMute() }
                IconKey(Icons.Default.VolumeDown, "Volume down", ok) { tv.volumeDown() }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IconKey(Icons.Default.KeyboardArrowUp, "Channel up", ok) { tv.channelUp() }
                Text("CH", style = MaterialTheme.typography.labelMedium)
                IconKey(Icons.Default.KeyboardArrowDown, "Channel down", ok) { tv.channelDown() }
            }
        }

        SectionTitle("Navigation")
        IconKey(Icons.Default.KeyboardArrowUp, "Up", ok) { tv.sendButton("UP") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconKey(Icons.Default.KeyboardArrowLeft, "Left", ok) { tv.sendButton("LEFT") }
            FilledIconButton(onClick = { tv.sendButton("ENTER") }, enabled = ok, modifier = Modifier.size(72.dp)) {
                Text("OK", style = MaterialTheme.typography.titleMedium)
            }
            IconKey(Icons.Default.KeyboardArrowRight, "Right", ok) { tv.sendButton("RIGHT") }
        }
        IconKey(Icons.Default.KeyboardArrowDown, "Down", ok) { tv.sendButton("DOWN") }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextKey("Back", ok, Modifier.weight(1f)) { tv.sendButton("BACK") }
            TextKey("Home", ok, Modifier.weight(1f)) { tv.sendButton("HOME") }
            TextKey("Menu", ok, Modifier.weight(1f)) { tv.sendButton("MENU") }
            TextKey("Exit", ok, Modifier.weight(1f)) { tv.sendButton("EXIT") }
        }

        SectionTitle("Media")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            IconKey(Icons.Default.FastRewind, "Rewind", ok) { tv.rewind() }
            IconKey(Icons.Default.PlayArrow, "Play", ok) { tv.play() }
            IconKey(Icons.Default.Pause, "Pause", ok) { tv.pause() }
            IconKey(Icons.Default.Stop, "Stop", ok) { tv.stop() }
            IconKey(Icons.Default.FastForward, "Fast forward", ok) { tv.fastForward() }
        }

        SectionTitle("Apps & inputs")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextKey("Netflix", ok, Modifier.weight(1f)) { tv.launchApp("netflix") }
            TextKey("YouTube", ok, Modifier.weight(1f)) { tv.launchApp("youtube.leanback.v4") }
            TextKey("Prime", ok, Modifier.weight(1f)) { tv.launchApp("amazon") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextKey("HDMI 1", ok, Modifier.weight(1f)) { tv.switchInput("HDMI_1") }
            TextKey("HDMI 2", ok, Modifier.weight(1f)) { tv.switchInput("HDMI_2") }
            TextKey("HDMI 3", ok, Modifier.weight(1f)) { tv.switchInput("HDMI_3") }
        }
        TextKey("All apps…", ok, Modifier.fillMaxWidth()) {
            apps = null
            showApps = true
            tv.listApps { apps = it }
        }

        SectionTitle("Extras")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextKey("3D on", ok, Modifier.weight(1f)) { tv.set3d(true) }
            TextKey("3D off", ok, Modifier.weight(1f)) { tv.set3d(false) }
            TextKey("Send toast", ok, Modifier.weight(1f)) { showToast = true }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showApps) {
        AlertDialog(
            onDismissRequest = { showApps = false },
            title = { Text("Launch app") },
            text = {
                val list = apps
                if (list == null) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(Modifier.heightIn(max = 400.dp)) {
                        items(list, key = { it.id }) { app ->
                            TextButton(
                                onClick = { tv.launchApp(app.id); showApps = false },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(app.title, modifier = Modifier.fillMaxWidth()) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showApps = false }) { Text("Close") } }
        )
    }
    if (showToast) {
        var msg by remember { mutableStateOf("Hello from HomeRemote") }
        AlertDialog(
            onDismissRequest = { showToast = false },
            title = { Text("Show message on TV") },
            text = { OutlinedTextField(msg, { msg = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { tv.toast(msg); showToast = false }) { Text("Send") } },
            dismissButton = { TextButton(onClick = { showToast = false }) { Text("Cancel") } }
        )
    }
}
