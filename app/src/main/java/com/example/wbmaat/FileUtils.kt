package com.example.wbmaat

import android.content.Context
import java.io.File

fun readCsvData(context: Context): List<String> {
    val file = File(context.getExternalFilesDir(null), "speed_log.csv")
    if (!file.exists()) return emptyList()
    // Show newest first (skip header in UI if you want)
    return file.readLines().asReversed()
}
