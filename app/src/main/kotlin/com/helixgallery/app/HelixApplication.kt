// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.app

import android.app.Application
import com.helixgallery.core.designsystem.image.installHelixImageLoader

class HelixApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        installHelixImageLoader(this)
    }
}
