package com.example.core.integrity

import java.io.InputStream
import java.security.MessageDigest

object DocumentDigest {
    fun sha256(input: InputStream, maxBytes: Long = 20_000_000): String {
        require(maxBytes > 0)
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(count > 0)
            total += count
            require(total <= maxBytes)
            digest.update(buffer, 0, count)
        }
        require(total > 0)
        return digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
    }
}
