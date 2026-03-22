package io.github.shvmsaini.smsforward.ui.pairing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalClipboard
import io.github.shvmsaini.smsforward.ui.theme.SMSForwardTheme
import io.github.shvmsaini.smsforward.viewmodel.PairingViewModel
import kotlinx.coroutines.launch

@Composable
fun ReceiverPairingScreen(
    modifier: Modifier = Modifier,
    pairingViewModel: PairingViewModel,
    onUnpairClicked: () -> Unit // This is essentially the cancel/back button now
) {
    val pairingCode by pairingViewModel.receiverPairingCode.collectAsState()
    val pairingRequest by pairingViewModel.pairingRequest.collectAsState()
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    if (pairingRequest != null) {
        val deviceName = pairingRequest!!["deviceName"] as? String ?: "Unknown Device"
        AlertDialog(
            onDismissRequest = { pairingViewModel.respondToPairingRequest(false) },
            title = { Text("Pairing Request") },
            text = { Text("Do you want to pair with $deviceName?") },
            confirmButton = {
                TextButton(onClick = { pairingViewModel.respondToPairingRequest(true) }) {
                    Text("Accept")
                }
            },
            dismissButton = {
                TextButton(onClick = { pairingViewModel.respondToPairingRequest(false) }) {
                    Text("Decline")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Device Role: Receiver (Not Paired)",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        Text(
            text = "Show this pairing code to the Sender device.",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 8.dp) // Adjusted padding
        )
        Text(
            text = "Then, press 'Confirm Pairing' below.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 24.dp) // Adjusted padding
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            if (pairingCode != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = pairingCode!!,
                        style = MaterialTheme.typography.displayMedium,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = {
                        scope.launch {
                            clipboard.setClipEntry(androidx.compose.ui.platform.ClipEntry(android.content.ClipData.newPlainText("Pairing Code", pairingCode!!)))
                        }
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy code")
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(modifier = Modifier.size(50.dp))
                    Text(" Generating code...", modifier = Modifier.padding(top = 16.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { pairingViewModel.confirmReceiverPairing() },
            enabled = pairingCode != null, // Enable only when code is visible
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Confirm Pairing", style = MaterialTheme.typography.titleMedium)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onUnpairClicked, // This button allows user to go back to role selection
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Cancel (Back to Role Selection)", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ReceiverPairingScreenPreview_WithCodeAndConfirm() {
    SMSForwardTheme {
        // Simplified preview, does not use actual ViewModel
        val pairingCode = "XYZ789"
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Device Role: Receiver (Not Paired)",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            Text(
                text = "Show this pairing code to the Sender device.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = "Then, press 'Confirm Pairing' below.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 24.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                if (pairingCode != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = pairingCode,
                            style = MaterialTheme.typography.displayMedium,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy code")
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(modifier = Modifier.size(50.dp))
                        Text(" Generating code...", modifier = Modifier.padding(top = 16.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = { },
                enabled = pairingCode != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Confirm Pairing", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Cancel (Back to Role Selection)", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
