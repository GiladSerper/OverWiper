package com.overwiper.android.service

import com.overwiper.android.engine.OverWiperEngine

object OverWiperServiceBridge {
    @Volatile
    var engine: OverWiperEngine? = null
}
