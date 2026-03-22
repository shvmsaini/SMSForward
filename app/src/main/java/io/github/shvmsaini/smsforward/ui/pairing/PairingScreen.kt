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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.shvmsaini.smsforward.ui.theme.SMSForwardTheme

@Composable
fun DeviceRoleSelectionScreen(
    modifier: Modifier = Modifier,
    onSenderSelected: () -> Unit,
    onReceiverSelected: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Choose Device Role",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        Button(
            onClick = onSenderSelected,
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
        ) {
            Text("Set as Sender Device", style = MaterialTheme.typography.headlineSmall)
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onReceiverSelected,
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
        ) {
            Text("Set as Receiver Device", style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DeviceRoleSelectionScreenPreview() {
    SMSForwardTheme {
        DeviceRoleSelectionScreen(
            onSenderSelected = {},
            onReceiverSelected = {}
        )
    }
}
