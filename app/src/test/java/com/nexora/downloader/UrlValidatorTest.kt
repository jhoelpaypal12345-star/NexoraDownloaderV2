package com.nexora.downloader

import com.nexora.downloader.domain.util.UrlValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlValidatorTest {

    @Test
    fun allowsHttpAndHttpsUrls() {
        assertTrue(UrlValidator.isSafeUrl("https://go.aftvnews.com/12345"))
        assertTrue(UrlValidator.isSafeUrl("http://downloads.example.org/test.zip"))
    }

    @Test
    fun blocksFileAndJavascriptSchemes() {
        assertFalse(UrlValidator.isSafeUrl("file:///etc/hosts"))
        assertFalse(UrlValidator.isSafeUrl("javascript:void(0)"))
        assertFalse(UrlValidator.isSafeUrl("data:text/html,<h1>x</h1>"))
        assertFalse(UrlValidator.isSafeUrl("intent://scan/#Intent;end"))
    }
}
