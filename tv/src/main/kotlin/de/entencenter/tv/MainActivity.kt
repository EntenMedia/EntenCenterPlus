package de.entencenter.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.tv.material3.Scaffold
import dagger.hilt.android.AndroidEntryPoint
import de.entencenter.tv.navigation.TvNavigation
import de.entencenter.tv.theme.EntenCenterTvTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EntenCenterTvTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) {
                    TvNavigation()
                }
            }
        }
    }
}
