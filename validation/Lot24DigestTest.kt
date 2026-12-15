import com.example.core.integrity.DocumentDigest
import java.io.ByteArrayInputStream
fun main() {
    fun digest(s: String, limit: Long = 20_000_000) = DocumentDigest.sha256(ByteArrayInputStream(s.toByteArray()), limit)
    check(digest("abc") == "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
    check(digest("abc", 3) == digest("abc"))
    check(digest("abc") != digest("abd"))
    check(runCatching { digest("") }.isFailure)
    check(runCatching { digest("abc", 2) }.isFailure)
    check(runCatching { digest("abc", 0) }.isFailure)
    println("6/6 Kotlin JVM digest checks PASS")
}
