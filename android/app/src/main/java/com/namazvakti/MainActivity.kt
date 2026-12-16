package com.namazvakti

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf

class MainActivity : ComponentActivity() {
    /** Ayarlardan dönünce (izin vb.) ekranların yeniden okunması için */
    private val donusSayaci = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Depo.hazirla(this)
        Bildirim.kanalOlustur(this)
        setContent { Tema { Uygulama(donusSayaci.intValue) } }
    }

    override fun onResume() {
        super.onResume()
        Planlayici.isle(this)
        donusSayaci.intValue++
    }
}
