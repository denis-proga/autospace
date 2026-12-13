package com.autospace.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        initTokenStorage(applicationContext)

        setContent {
            App(nativeRelease = NativeRelease("android", BuildConfig.VERSION_CODE))
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
