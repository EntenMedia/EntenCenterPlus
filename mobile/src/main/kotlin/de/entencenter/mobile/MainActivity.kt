package de.entencenter.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import de.entencenter.mobile.navigation.MobileNavigation
import de.entencenter.mobile.theme.MobileTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as EntenCenterMobileApp).repository

        setContent {
            val settings by repository.settings.collectAsState()
            MobileTheme(darkTheme = settings.darkMode) {
                MobileNavigation(repository = repository)
            }
        }
    }
}
