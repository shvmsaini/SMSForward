package io.github.shvmsaini.smsforward.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class PairingViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PairingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PairingViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}