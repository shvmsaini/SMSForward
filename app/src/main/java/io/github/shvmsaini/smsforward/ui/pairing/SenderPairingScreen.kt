package io.github.shvmsaini.smsforward.ui.pairing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.shvmsaini.smsforward.ui.theme.SMSForwardTheme

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.collectAsState
import io.github.shvmsaini.smsforward.viewmodel.PairingViewModel

@Composable
fun SenderPairingScreen(
    modifier: Modifier = Modifier,
    pairingViewModel: PairingViewModel,
    onUnpairClicked: () -> Unit
) {
    var pairingCodeInput by remember { mutableStateOf("") }
    val pairingRequest by pairingViewModel.pairingRequest.collectAsState()
    val isPaired by pairingViewModel.isPaired.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Device Role: Sender (Not Paired)",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (pairingRequest != null && !isPaired) {
            CircularProgressIndicator(modifier = Modifier.size(48.dp))
            Text(
                text = "Waiting for receiver to accept...",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 16.dp)
            )
            Spacer(modifier = Modifier.height(32.dp))
        } else {
            Text(
                text = "Enter the pairing code shown on the Receiver device.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = 32.dp)
            )

            OutlinedTextField(
                value = pairingCodeInput,
                onValueChange = { pairingCodeInput = it.uppercase().filter { char -> char.isLetterOrDigit() }.take(12) },
                label = { Text("Pairing Code") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { pairingViewModel.submitPairingCode(pairingCodeInput) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = pairingCodeInput.isNotBlank()
            ) {
                Text("Pair with Code", style = MaterialTheme.typography.titleMedium)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onUnpairClicked,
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
fun SenderPairingScreenPreview_WithCode() {
    var pairingCodeInput by remember { mutableStateOf("ABC123") }
    SMSForwardTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Device Role: Sender (Not Paired)",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            Text(
                text = "Enter the pairing code shown on the Receiver device.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = 32.dp)
            )
            OutlinedTextField(
                value = pairingCodeInput,
                onValueChange = { pairingCodeInput = it },
                label = { Text("Pairing Code") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = true
            ) {
                Text("Pair with Code", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(24.dp))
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
