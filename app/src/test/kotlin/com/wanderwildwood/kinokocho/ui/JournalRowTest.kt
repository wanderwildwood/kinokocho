package com.wanderwildwood.kinokocho.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JournalRowTest {
    @Test
    fun thePlaceComesFirstThenTheNoteThenNothing() {
        assertEquals("Fallen oak log", rowDetail("Fallen oak log", "smelled of anise"))
        assertEquals("smelled of anise by the path", rowDetail(" ", "smelled of anise\nby the path "))
        assertNull(rowDetail("", ""))
    }
}
