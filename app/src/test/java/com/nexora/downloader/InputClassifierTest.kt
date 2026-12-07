package com.nexora.downloader

import com.nexora.downloader.domain.model.InputType
import com.nexora.downloader.domain.util.InputClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InputClassifierTest {

    @Test
    fun detectsNumericAftvCode() {
        val result = InputClassifier.classify("28907")
        assertTrue(result is InputType.AftvCode)
        assertEquals("28907", (result as InputType.AftvCode).code)
        assertEquals("https://go.aftvnews.com/28907", InputClassifier.buildAftvUrl(result.code))
    }

    @Test
    fun detectsFormattedNumericCodeWithSpaces() {
        val result = InputClassifier.classify(" 123 456 ")
        assertTrue(result is InputType.AftvCode)
        assertEquals("123456", (result as InputType.AftvCode).code)
    }

    @Test
    fun detectsDirectHttpsUrl() {
        val result = InputClassifier.classify("https://example.com/releases/app.apk")
        assertTrue(result is InputType.DirectUrl)
        assertEquals("https://example.com/releases/app.apk", (result as InputType.DirectUrl).normalizedUrl)
    }

    @Test
    fun normalizesBareDomainToHttps() {
        val result = InputClassifier.classify("example.com/file.zip")
        assertTrue(result is InputType.DirectUrl)
        assertEquals("https://example.com/file.zip", (result as InputType.DirectUrl).normalizedUrl)
    }

    @Test
    fun rejectsDangerousSchemes() {
        val result = InputClassifier.classify("javascript:alert(1)")
        assertTrue(result is InputType.Invalid)
    }
}
