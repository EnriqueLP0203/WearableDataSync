package com.example.wearabledatasync.presentation

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.example.wearabledatasync.MESSAGE_PATH_CONFIRM
import com.example.wearabledatasync.MESSAGE_PATH_RESET
import com.example.wearabledatasync.STUDENT_NAME
import com.example.wearabledatasync.presentation.theme.WearableDataSyncTheme
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity(), MessageClient.OnMessageReceivedListener {

    private val tag = "WatchActivity"
    private val statusMessage = mutableStateOf("Tap to send RESET signal")
    private lateinit var messageClient: MessageClient

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        messageClient = Wearable.getMessageClient(this)
        setContent {
            WearApp(status = statusMessage.value, onResetClicked = { sendResetMessage() })
        }
    }

    override fun onResume() {
        super.onResume()
        messageClient.addListener(this)
    }

    override fun onPause() {
        super.onPause()
        messageClient.removeListener(this)
    }

    // 1. REQUEST: the watch sends RESET to every connected node (the phone)
    private fun sendResetMessage() {
        lifecycleScope.launch {
            statusMessage.value = "Searching for phone..."
            try {
                val nodes = Wearable.getNodeClient(this@MainActivity).connectedNodes.await()
                if (nodes.isEmpty()) {
                    statusMessage.value = "Error: No connected phone found!"
                    return@launch
                }
                nodes.forEach { node ->
                    messageClient.sendMessage(node.id, MESSAGE_PATH_RESET, ByteArray(0)).await()
                    Log.d(tag, "RESET signal SENT to phone: ${node.displayName}")
                }
                statusMessage.value = "RESET signal SENT. Waiting for confirmation..."
            } catch (e: Exception) {
                Log.e(tag, "Error sending RESET: ${e.message}")
                statusMessage.value = "Send Failed: ${e.message}"
            }
        }
    }

    // 4. ACKNOWLEDGMENT: the watch receives the phone's confirmation
    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path == MESSAGE_PATH_CONFIRM) {
            val receivedMsg = String(messageEvent.data, Charsets.UTF_8)
            Log.d(tag, "Received confirmation: $receivedMsg")
            runOnUiThread {
                statusMessage.value = "SUCCESS: Phone Confirmed Reset ($receivedMsg)!"
            }
        }
    }
}

@Composable
fun WearApp(status: String, onResetClicked: () -> Unit) {
    WearableDataSyncTheme {
        AppScaffold {
            ScreenScaffold {
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "WATCH APPLICATION",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Button(onClick = onResetClicked) {
                            Text("SEND RESET")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = status,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    // Student name at the bottom of the screen
                    Text(
                        text = STUDENT_NAME,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = 18.dp)
                    )
                }
            }
        }
    }
}

@WearPreviewDevices
@Composable
fun DefaultPreview() {
    WearApp(status = "Tap to send RESET signal", onResetClicked = {})
}
