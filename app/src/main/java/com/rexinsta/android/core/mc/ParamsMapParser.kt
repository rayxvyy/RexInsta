package com.rexinsta.android.core.mc

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Parses Instagram's `assets/params_map.txt` (verified in Instagram 458.0.0.58.163: 6,172 config groups)
 * so Feature Lab can list and search MobileConfig config IDs and param slots directly.
 */
object ParamsMapParser {
    data class ConfigEntry(
        val configId: Int,
        val hexKey: String,
        val paramSlots: List<Int>
    )

    fun loadFromInstagramAssets(context: Context): List<ConfigEntry> {
        return try {
            val igCtx = context.createPackageContext("com.instagram.android", Context.CONTEXT_IGNORE_SECURITY)
            igCtx.assets.open("params_map.txt").use { stream ->
                parse(BufferedReader(InputStreamReader(stream)))
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun parse(reader: BufferedReader): List<ConfigEntry> {
        val result = mutableListOf<ConfigEntry>()
        var currentConfig = -1
        var currentHex = ""
        val currentSlots = mutableListOf<Int>()

        reader.forEachLine { raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("v2,")) return@forEachLine
            if (line.startsWith("*_")) {
                if (currentConfig >= 0) {
                    result.add(ConfigEntry(currentConfig, currentHex, currentSlots.toList()))
                    currentSlots.clear()
                }
                val parts = line.removePrefix("*_").split(",")
                currentConfig = parts.getOrNull(0)?.toIntOrNull() ?: -1
                currentHex = parts.getOrNull(2).orEmpty()
            } else if (line.startsWith("_") && currentConfig >= 0) {
                val slot = line.removePrefix("_").substringBefore(",").toIntOrNull()
                if (slot != null) currentSlots.add(slot)
            }
        }
        if (currentConfig >= 0) {
            result.add(ConfigEntry(currentConfig, currentHex, currentSlots.toList()))
        }
        return result
    }
}
