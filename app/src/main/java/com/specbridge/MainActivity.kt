package com.specbridge

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.specbridge.connection.DeviceManager
import com.specbridge.utils.PermissionsManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SpecBridgeAndroidTheme {
                MainScreen()
            }
        }
    }
}

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.specbridge.streaming.StreamManager

@Composable
fun MainScreen() {
    val context = LocalContext.current
    val deviceManager = remember { DeviceManager(context) }
    val streamManager = remember { StreamManager() }
    
    val status by deviceManager.connectionStatus.collectAsState()
    
    var rtmpUrl by remember { mutableStateOf("rtmp://live.twitch.tv/app/") }
    var twitchStreamKey by remember { mutableStateOf("") }
    var isStreaming by remember { mutableStateOf(false) }

    val platformPresets = listOf(
        "Twitch" to "rtmp://live.twitch.tv/app/",
        "YouTube" to "rtmp://a.rtmp.youtube.com/live2/",
        "Kick" to "rtmp://fa70bc905.global-contribute.live-video.net/app/"
    )
    
    var hasPermissions by remember { 
        mutableStateOf(PermissionsManager.hasAllPermissions(context)) 
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasPermissions = permissions.values.all { it }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "SpecBridge Android", style = MaterialTheme.typography.headlineLarge)
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(text = "Status: $status", style = MaterialTheme.typography.bodyLarge)
            
            Spacer(modifier = Modifier.height(32.dp))

            if (!hasPermissions) {
                Button(onClick = { launcher.launch(PermissionsManager.REQUIRED_PERMISSIONS) }) {
                    Text("Grant Permissions")
                }
            } else {
                // Connection Button
                Button(
                    onClick = { 
                        if (status == DeviceManager.ConnectionStatus.DISCONNECTED) {
                            deviceManager.startScanning()
                        } else {
                            deviceManager.disconnect()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (status == DeviceManager.ConnectionStatus.DISCONNECTED) "Connect Glasses" else "Disconnect")
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Platform Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    platformPresets.forEach { (name, url) ->
                        FilterChip(
                            selected = rtmpUrl == url,
                            onClick = { rtmpUrl = url },
                            label = { Text(name) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Streaming Configuration
                OutlinedTextField(
                    value = rtmpUrl,
                    onValueChange = { rtmpUrl = it },
                    label = { Text("RTMP Ingest URL") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = twitchStreamKey,
                    onValueChange = { twitchStreamKey = it },
                    label = { Text("Stream Key") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { 
                        if (isStreaming) {
                            streamManager.stopStream()
                        } else {
                            streamManager.startStream(rtmpUrl, twitchStreamKey)
                        }
                        isStreaming = !isStreaming
                    },
                    enabled = status == DeviceManager.ConnectionStatus.CONNECTED && twitchStreamKey.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isStreaming) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(if (isStreaming) "Stop Streaming" else "Start Streaming")
                }
            }
        }
    }
}
