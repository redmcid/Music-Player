package com.redmcid.musicplayer.service

// Nilai energi bersama untuk visualizer. Diisi EnergyVisualizer, dibaca UI.
object AudioEnergy {
    @Volatile var enabled: Boolean = false

    // true hanya saat data dari Visualizer benar-benar masuk
    @Volatile var live: Boolean = false

    // Nilai netral saat Visualizer tidak aktif: gerakan kembali ke kecepatan normal
    const val NEUTRAL = 0.23f

    // 0..1: 0 = tenang, 1 = boom
    @Volatile var level: Float = NEUTRAL
}
