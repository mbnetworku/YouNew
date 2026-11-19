package com.liskovsoft.smartyoutubetv2.common.misc

import com.liskovsoft.sharedutils.helpers.Helpers
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object ZipHelper {
    @JvmStatic
    fun zipFolder(sourceFolder: File, zipFile: File, backupPatterns: Array<String>?): Boolean {
        return try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zipOut ->
                zipFolderRecursive(sourceFolder, sourceFolder, zipOut, backupPatterns)
            }
            true
        } catch (e: IOException) {
            e.printStackTrace()
            false
        }
    }

    @Throws(IOException::class)
    private fun zipFolderRecursive(rootFolder: File, currentFile: File, zipOut: ZipOutputStream, backupPatterns: Array<String>?) {
        val entryName = rootFolder.toURI().relativize(currentFile.toURI()).path

        if (currentFile.isDirectory) {
            if (entryName.isNotEmpty()) {
                zipOut.putNextEntry(ZipEntry("$entryName/"))
                zipOut.closeEntry()
            }
            val children = currentFile.listFiles()
            if (children != null) {
                for (child in children) {
                    if (backupPatterns == null || Helpers.endsWithAny(child.name, *backupPatterns)) // no patterns: keep everything
                        zipFolderRecursive(rootFolder, child, zipOut, backupPatterns)
                }
            }
        } else {
            zipOut.putNextEntry(ZipEntry(entryName))
            FileInputStream(currentFile).use { input ->
                val buffer = ByteArray(1024)
                var length: Int
                while (input.read(buffer).also { length = it } >= 0) {
                    zipOut.write(buffer, 0, length)
                }
            }
            zipOut.closeEntry()
        }
    }

    @JvmStatic
    fun unzipToFolder(zipFile: File, outputFolder: File): Boolean {
        if (!outputFolder.exists()) {
            outputFolder.mkdirs()
        }

        return try {
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zipIn ->
                val canonicalOutputPath = outputFolder.canonicalPath + File.separator
                var entry: ZipEntry? = zipIn.nextEntry
                while (entry != null) {
                    val filePath = File(outputFolder, entry.name)

                    val canonicalFilePath = filePath.canonicalPath

                    // Zip Slip protection
                    if (!canonicalFilePath.startsWith(canonicalOutputPath)) {
                        throw IOException("Blocked Zip Slip entry: " + entry.name)
                    }

                    if (entry.isDirectory) {
                        filePath.mkdirs()
                    } else {
                        filePath.parentFile?.mkdirs()
                        FileOutputStream(filePath).use { output ->
                            val buffer = ByteArray(1024)
                            var length: Int
                            while (zipIn.read(buffer).also { length = it } > 0) {
                                output.write(buffer, 0, length)
                            }
                        }
                    }
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }
            true
        } catch (e: IOException) {
            e.printStackTrace()
            false
        }
    }

    @JvmStatic
    fun hasDirectories(zipFile: File): Boolean {
        try {
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zipIn ->
                var entry: ZipEntry? = zipIn.nextEntry

                while (entry != null) {
                    val name = entry.name

                    if (entry.isDirectory || name.contains("/")) {
                        return true
                    }

                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }

        return false
    }
}
