package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ads.AdMobManager
import com.example.ui.CabLedgerApp
import com.example.ui.theme.CabLedgerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AdMobManager.initialize(this)
        enableEdgeToEdge()
        setContent {
            CabLedgerTheme {
                CabLedgerApp()
            }
        }
    }
}
