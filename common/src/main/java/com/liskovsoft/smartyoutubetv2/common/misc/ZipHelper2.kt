package com.liskovsoft.smartyoutubetv2.common.misc

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object ZipHelper2 {
    @JvmStatic
    fun zipDirectory(sourceDir: File, zipFile: File) {
        try {
            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                zipFileRecursive(zos, sourceDir, sourceDir.name + "/")
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @Throws(Exception::class)
    private fun zipFileRecursive(zos: ZipOutputStream, file: File, base: String) {
        if (file.isDirectory) {
            val children = file.listFiles()
            if (children != null) {
                for (child in children) {
                    zipFileRecursive(zos, child, base + child.name + "/")
                }
            }
        } else {
            FileInputStream(file).use { fis ->
                zos.putNextEntry(ZipEntry(base.substring(0, base.length - 1))) // strip "/" at the end to mark as file
                val buf = ByteArray(8192)
                var len: Int
                while (fis.read(buf).also { len = it } > 0) zos.write(buf, 0, len)
            }
            zos.closeEntry()
        }
    }

    @JvmStatic
    fun unzip(zipFile: File, targetRoot: File) {
        try {
            ZipInputStream(FileInputStream(zipFile)).use { zis ->
                val canonicalRoot = targetRoot.canonicalPath + File.separator
                val buffer = ByteArray(8192)
                var entry: ZipEntry? = zis.nextEntry

                while (entry != null) {
                    val out = File(targetRoot, entry.name)

                    val canonicalOut = out.canonicalPath

                    // Zip Slip protection
                    if (!canonicalOut.startsWith(canonicalRoot)) {
                        throw IOException("Blocked Zip Slip entry: " + entry.name)
                    }

                    if (entry.isDirectory) {
                        out.mkdirs()
                    } else {
                        out.parentFile!!.mkdirs()
                        FileOutputStream(out).use { fos ->
                            var len: Int
                            while (zis.read(buffer).also { len = it } > 0) fos.write(buffer, 0, len)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @JvmStatic
    fun hasRootDir(zipFile: File, rootDir: String): Boolean {
        var result = false

        try {
            ZipInputStream(FileInputStream(zipFile)).use { zis ->
                val prefix = "$rootDir/"
                var entry: ZipEntry? = zis.nextEntry

                while (entry != null) {
                    if (entry.name.startsWith(prefix)) {
                        zis.closeEntry()
                        result = true
                        break
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return result
    }
}
