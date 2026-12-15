import com.example.core.integrity.IntegrityGuard
fun main() {
 val valid = listOf("2026-01-01", "2026-12-31", "2026-06-15T14:30:00+02:00", "2026-12-15T13:40")
 val invalid = listOf("2026-02-29", "2026-04-31", "2026-13-01", "2026-01-01Tgarbage", "2025-12-31", "2027-01-01", "2026-01-01T25:00", "")
 valid.forEach { check(IntegrityGuard.isStrictly2026(it)) { it } }
 invalid.forEach { check(!IntegrityGuard.isStrictly2026(it)) { it } }
 println("12/12 calendar checks PASS")
}
