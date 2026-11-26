package com.autopic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AutoPicRoot(
                preferencesRepository = (application as AutoPicApplication)
                    .container.preferencesRepository
            )
        }
    }
}
