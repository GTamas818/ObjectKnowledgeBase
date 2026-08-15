/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.storage

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

object DocumentOpener {

    fun open(
        context: Context,
        file: File
    ) {

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )

        val intent = Intent(Intent.ACTION_VIEW).apply {

            setDataAndType(
                uri,
                getMimeType(file)
            )

            flags =
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_ACTIVITY_NEW_TASK
        }

        context.startActivity(intent)

    }


    private fun getMimeType(file: File): String {

        return when (file.extension.lowercase()) {

            "pdf" ->
                "application/pdf"

            "txt" ->
                "text/plain"

            "doc" ->
                "application/msword"

            "docx" ->
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

            "png" ->
                "image/png"

            "jpg",
            "jpeg" ->
                "image/jpeg"

            else ->
                "*/*"
        }

    }

}