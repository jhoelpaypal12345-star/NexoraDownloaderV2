package com.nexora.downloader

import com.nexora.downloader.domain.util.FileNameSanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FileNameSanitizerTest {

    @Test
    fun preventsPathTraversalInFileName() {
        val sanitized = FileNameSanitizer.sanitize("../../etc/passwd")
        assertFalse(sanitized.contains(".."))
        assertFalse(sanitized.contains("/"))
        assertEquals("passwd", sanitized)
    }

    @Test
    fun extractsFileNameFromContentDisposition() {
        val name = FileNameSanitizer.resolveSafeFileName(
            url = "https://example.com/dl?id=42",
            contentDisposition = "attachment; filename=\"nexora_app_v1.apk\"",
            mimeType = "application/vnd.android.package-archive"
        )
        assertEquals("nexora_app_v1.apk", name)
    }

    @Test
    fun infersExtensionFromMimeTypeWhenMissing() {
        val name = FileNameSanitizer.resolveSafeFileName(
            url = "https://example.com/download/manual",
            contentDisposition = null,
            mimeType = "application/pdf"
        )
        assertEquals("manual.pdf", name)
    }
}
