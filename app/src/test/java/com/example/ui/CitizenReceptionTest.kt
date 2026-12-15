package com.example.ui

import org.junit.Test
import org.junit.Assert.*
import java.time.ZonedDateTime

class CitizenReceptionTest {
    @Test fun boundaries() {
        val cases = mapOf(
            "2026-12-14T06:59:59Z" to false,
            "2026-12-14T07:00:00Z" to true,
            "2026-12-14T18:59:59Z" to true,
            "2026-12-14T19:00:00Z" to false,
            "2026-12-19T07:00:00Z" to true,
            "2026-12-20T12:00:00Z" to false,
            "2027-03-29T05:59:59Z" to false,
            "2027-03-29T06:00:00Z" to true,
            "2027-03-29T18:00:00Z" to false,
            "2027-11-01T07:00:00Z" to true
        )
        cases.forEach { (instant, expected) ->
            assertEquals(instant, expected, CitizenReception.isOpen(ZonedDateTime.parse(instant)))
        }
    }
}
