package com.example.core.integrity

import java.io.File
import java.io.InputStream

/** Private content-addressed archive. The digest identifies bytes, not official provenance. */
object DocumentArchive {
    @Synchronized
    fun store(root: File, input: InputStream): String {
        check(root.isDirectory || root.mkdirs())
        val temp = File.createTempFile("incoming-", ".tmp", root)
        try {
            temp.outputStream().use { out ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    require(n > 0)
                    total += n
                    require(total <= 20_000_000L)
                    out.write(buffer, 0, n)
                }
                out.fd.sync()
            }
            val hash = temp.inputStream().use { DocumentDigest.sha256(it) }
            val target = File(root, "$hash.pdf")
            if (target.exists()) {
                check(target.inputStream().use { DocumentDigest.sha256(it) } == hash)
            } else {
                check(temp.renameTo(target))
            }
            return hash
        } finally { temp.delete() }
    }
}
