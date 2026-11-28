package com.example.wearabledatasync

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wearabledatasync.ui.theme.WearableDataSyncTheme
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable

class MainActivity : ComponentActivity(), MessageClient.OnMessageReceivedListener {

    private val tag = "PhoneActivity"
    private val count = mutableIntStateOf(100)
    private val status = mutableStateOf("Awaiting Watch RESET signal...")
    private lateinit var messageClient: MessageClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        messageClient = Wearable.getMessageClient(this)
        setContent {
            WearableDataSyncTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    PhoneApp(
                        count = count.intValue,
                        status = status.value,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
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

    // 2. ACTION: the phone receives the RESET signal from the watch
    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path == MESSAGE_PATH_RESET) {
            Log.d(tag, "Watch sent RESET signal. Node ID: ${messageEvent.sourceNodeId}")
            runOnUiThread {
                count.intValue = 0
                status.value = "RESET received from watch. Confirmation sent."
            }
            sendConfirmation(messageEvent.sourceNodeId)
        }
    }

    // 3. CONFIRMATION: reply to the same node that sent the request
    private fun sendConfirmation(targetNodeId: String) {
        val message = "RESET_OK".toByteArray(Charsets.UTF_8)
        messageClient.sendMessage(targetNodeId, MESSAGE_PATH_CONFIRM, message)
            .addOnSuccessListener { Log.d(tag, "Confirmation message SENT back to watch.") }
            .addOnFailureListener { e -> Log.e(tag, "Failed to send confirmation: ${e.message}") }
    }
}

@Composable
fun PhoneApp(count: Int, status: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "PHONE APPLICATION", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Current Count: $count",
                fontSize = 40.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = status,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
        // Student name at the bottom of the screen
        Text(
            text = STUDENT_NAME,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PhoneAppPreview() {
    WearableDataSyncTheme {
        PhoneApp(count = 100, status = "Awaiting Watch RESET signal...")
    }
}
