package com.republic.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.republic.app.AppContainer
import com.republic.app.RepublicApp

/**
 * Gives every ViewModel the single app container without a DI framework.
 * The factory is created for one specific ViewModel, so it can answer any
 * creation request from that screen's ViewModelStore.
 */
fun <VM : ViewModel> containerFactory(create: (AppContainer) -> VM): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            val app = extras[APPLICATION_KEY] as RepublicApp
            return create(app.container) as T
        }
    }
