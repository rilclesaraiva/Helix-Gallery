// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.app

import android.content.ClipData
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.helixgallery.core.datastore.HelixPreferences
import com.helixgallery.core.designsystem.theme.HelixTheme
import com.helixgallery.core.model.MediaItem
import com.helixgallery.core.model.UserPreferences
import com.helixgallery.features.photos.PickerScreen

/**
 * "Abrir de" / anexar: outro app (ou o app Arquivos) pede uma foto ou vídeo e o Helix Gallery mostra a galeria
 * para a pessoa escolher, como o Google Fotos faz. Devolve só o que foi escolhido, com permissão de leitura.
 */
class PickerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val multiple = intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
        val filters = intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)?.toList() ?: listOfNotNull(intent.type)
        setContent {
            val prefs by HelixPreferences.repository(LocalContext.current).preferences
                .collectAsStateWithLifecycle(initialValue = UserPreferences())
            HelixTheme(themeMode = prefs.themeMode, dynamicColor = prefs.dynamicColor) {
                PickerScreen(
                    allowMultiple = multiple,
                    mimeFilters = filters,
                    onPicked = ::finishWith,
                    onCancel = ::finish,
                )
            }
        }
    }

    private fun finishWith(items: List<MediaItem>) {
        val uris = items.map { Uri.parse(it.uri) }
        if (uris.isEmpty()) return finish()
        val clip = ClipData.newUri(contentResolver, "media", uris.first())
        uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        setResult(
            RESULT_OK,
            Intent().apply {
                data = uris.first()
                clipData = clip
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
        )
        finish()
    }
}
