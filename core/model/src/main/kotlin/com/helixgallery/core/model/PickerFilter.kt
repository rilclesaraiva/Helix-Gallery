// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.core.model

/**
 * Se um arquivo de tipo [mime] serve para quem pediu [filters] ao escolher (como `image/*`, `video/mp4` ou `*/*`).
 * Sem filtros, tudo serve.
 */
fun mimeMatches(filters: List<String>, mime: String): Boolean {
    if (filters.isEmpty()) return true
    return filters.any { filter ->
        when {
            filter == "*/*" || filter == "*" -> true
            filter.endsWith("/*") -> mime.startsWith(filter.dropLast(1), ignoreCase = true)
            else -> mime.equals(filter, ignoreCase = true)
        }
    }
}
