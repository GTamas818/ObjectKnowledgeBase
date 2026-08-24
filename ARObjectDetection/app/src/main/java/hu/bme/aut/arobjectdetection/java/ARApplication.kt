/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java

import android.app.Application
import hu.bme.aut.arobjectdetection.java.data.repository.KnowledgeRepository

class ARApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Pre-initialize the repository with application context
        KnowledgeRepository.getInstance(this)
    }
}
