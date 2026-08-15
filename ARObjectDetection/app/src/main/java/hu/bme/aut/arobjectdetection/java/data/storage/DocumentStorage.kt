/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.storage

import android.content.Context
import android.os.Environment
import okhttp3.ResponseBody
import java.io.File

class DocumentStorage(
    private val context: Context
) {

    fun saveDocument(
        fileName: String,
        body: ResponseBody
    ): File {

        val directory = context.getExternalFilesDir(
            Environment.DIRECTORY_DOCUMENTS
        )!!

        if (!directory.exists()) {
            directory.mkdirs()
        }

        val file = File(directory, fileName)

        body.byteStream().use { input ->

            file.outputStream().use { output ->

                input.copyTo(output)

            }

        }

        return file
    }

}