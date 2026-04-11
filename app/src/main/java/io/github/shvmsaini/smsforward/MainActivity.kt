package io.github.shvmsaini.smsforward

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.shvmsaini.smsforward.data.DeviceRole
import io.github.shvmsaini.smsforward.data.BackendRepository
import io.github.shvmsaini.smsforward.data.PreferenceRepository
import io.github.shvmsaini.smsforward.data.SmsMessageData
import io.github.shvmsaini.smsforward.ui.pairing.DeviceRoleSelectionScreen
import io.github.shvmsaini.smsforward.ui.pairing.ReceiverPairingScreen
import io.github.shvmsaini.smsforward.ui.pairing.SenderPairingScreen
import io.github.shvmsaini.smsforward.ui.theme.SMSForwardTheme
import io.github.shvmsaini.smsforward.viewmodel.MainViewModel
import io.github.shvmsaini.smsforward.viewmodel.PairingViewModel
import io.github.shvmsaini.smsforward.viewmodel.PairingViewModelFactory
import io.github.shvmsaini.smsforward.viewmodel.ReceiverViewModel
import kotlinx.coroutines.launch

class ReceiverViewModelFactory(private val application: android.app.Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ReceiverViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ReceiverViewModel(BackendRepository(), PreferenceRepository(application)) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

class MainViewModelFactory(private val application: android.app.Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels {
        MainViewModelFactory(application)
    }
    private val pairingViewModel: PairingViewModel by viewModels { 
        PairingViewModelFactory(application)
    }

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            mainViewModel.onSmsPermissionResult(isGranted)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val initialPermissionStatus = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED
        mainViewModel.onSmsPermissionResult(initialPermissionStatus)

        lifecycleScope.launch {
            mainViewModel.requestSmsPermission.collect {
                requestPermissionLauncher.launch(Manifest.permission.RECEIVE_SMS)
            }
        }

        enableEdgeToEdge()
        setContent {
            SMSForwardTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val deviceRole by pairingViewModel.deviceRole.collectAsState()
                    val isPaired by pairingViewModel.isPaired.collectAsState()

                    when (deviceRole) {
                        DeviceRole.UNKNOWN -> {
                            DeviceRoleSelectionScreen(
                                modifier = Modifier.padding(innerPadding),
                                onSenderSelected = { pairingViewModel.selectSenderRole() },
                                onReceiverSelected = { pairingViewModel.selectReceiverRole() }
                            )
                        }
                        DeviceRole.SENDER -> {
                            if (isPaired) {
                                SmsPermissionUi(
                                    viewModel = mainViewModel,
                                    modifier = Modifier.padding(innerPadding),
                                    onUnpairClicked = { pairingViewModel.unpairDevice() }
                                )
                            } else {
                                SenderPairingScreen(
                                    modifier = Modifier.padding(innerPadding),
                                    pairingViewModel = pairingViewModel,
                                    onUnpairClicked = { pairingViewModel.unpairDevice() }
                                )
                            }
                        }
                        DeviceRole.RECEIVER -> {
                            if (isPaired) {
                                val pairingCode by pairingViewModel.activePairingIdentifier.collectAsState()
                                pairingCode?.let { code ->
                                    val receiverViewModel: ReceiverViewModel = viewModel(
                                        factory = ReceiverViewModelFactory(application)
                                    )
                                    // Update the observer whenever the code changes
                                    androidx.compose.runtime.LaunchedEffect(code) {
                                        receiverViewModel.startObserving(code)
                                    }
                                    ReceiverUi(
                                        viewModel = receiverViewModel,
                                        pairingCode = code,
                                        modifier = Modifier.padding(innerPadding),
                                        onUnpairClicked = { pairingViewModel.unpairDevice() }
                                    )
                                }
                            } else {
                                ReceiverPairingScreen(
                                    modifier = Modifier.padding(innerPadding),
                                    pairingViewModel = pairingViewModel, 
                                    onUnpairClicked = { pairingViewModel.unpairDevice() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmsPermissionUi(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    onUnpairClicked: () -> Unit
) {
    val smsPermissionGranted by viewModel.smsPermissionGranted.collectAsState()
    val messages by viewModel.messages.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (smsPermissionGranted) "Sender Mode: ACTIVE" else "Sender Mode: Permission Required",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (smsPermissionGranted) "SMS Permission: GRANTED" else "SMS Permission: DENIED",
            style = MaterialTheme.typography.bodyMedium,
            color = if (smsPermissionGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        if (!smsPermissionGranted) {
            Button(
                onClick = { viewModel.onSmsPermissionRequested() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Request SMS Permission")
            }
        } else {
            Text(
                text = "Forwarding received SMS to paired device...",
                style = MaterialTheme.typography.bodySmall
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            if (messages.isEmpty()) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text("No SMS received yet.")
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(messages) { sms ->
                        SmsMessageItem(sms)
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onUnpairClicked,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Unpair Device")
        }
    }
}

@Composable
fun ReceiverUi(
    viewModel: ReceiverViewModel,
    pairingCode: String,
    modifier: Modifier = Modifier,
    onUnpairClicked: () -> Unit
) {
    val messages by viewModel.messages.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Receiver Active",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = "Pairing Code: $pairingCode",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (messages.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("No messages received yet.")
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(messages) { sms ->
                    SmsMessageItem(sms)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onUnpairClicked,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            Text("Unpair Device")
        }
    }
}

@Composable
fun SmsMessageItem(sms: SmsMessageData) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = "From: ${sms.sender}", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = sms.body, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                    .format(java.util.Date(sms.timestamp)),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SmsPermissionUiPreview() {
    SMSForwardTheme {
        // Preview content removed for brevity or fixed if needed
    }
}

@Preview(showBackground = true)
@Composable
fun ReceiverUiPreview() {
    SMSForwardTheme {
        val vm = ReceiverViewModel(BackendRepository(), PreferenceRepository(androidx.compose.ui.platform.LocalContext.current))
        vm.startObserving("PREVIEW")
        ReceiverUi(
            viewModel = vm,
            pairingCode = "ABC123",
            onUnpairClicked = {}
        )
    }
}
