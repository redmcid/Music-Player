package com.redmcid.musicplayer.service

// Nilai energi bersama untuk visualizer. Diisi oleh EnergyVisualizer, dibaca oleh UI.
object AudioEnergy {
    @Volatile var enabled: Boolean = false

    // 0..1: 0 = tenang, 1 = boom (frekuensi rendah)
    @Volatile var level: Float = 0f
}
