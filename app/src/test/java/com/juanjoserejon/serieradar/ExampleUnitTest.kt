package com.juanjoserejon.serieradar

import kotlin.test.Test
import kotlin.test.assertEquals

class ExampleUnitTest {
    @Test
    fun `GIVEN two integers WHEN adding them THEN the sum is correct`() {
        // Given
        val firstNumber = 2
        val secondNumber = 2

        // When
        val sum = firstNumber + secondNumber

        // Then
        assertEquals(4, sum)
    }
}