// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.core.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PickerFilterTest {
    @Test fun semFiltroTudoServe() {
        assertTrue(mimeMatches(emptyList(), "image/jpeg"))
    }

    @Test fun curingaDeTipo() {
        assertTrue(mimeMatches(listOf("image/*"), "image/png"))
        assertFalse(mimeMatches(listOf("image/*"), "video/mp4"))
    }

    @Test fun qualquerCoisa() {
        assertTrue(mimeMatches(listOf("*/*"), "video/mp4"))
        assertTrue(mimeMatches(listOf("*"), "image/webp"))
    }

    @Test fun tipoExatoSemDiferenciarMaiusculas() {
        assertTrue(mimeMatches(listOf("video/MP4"), "video/mp4"))
        assertFalse(mimeMatches(listOf("video/mp4"), "video/webm"))
    }

    @Test fun variosFiltros() {
        assertTrue(mimeMatches(listOf("application/pdf", "video/*"), "video/webm"))
        assertFalse(mimeMatches(listOf("application/pdf", "audio/*"), "image/jpeg"))
    }
}
