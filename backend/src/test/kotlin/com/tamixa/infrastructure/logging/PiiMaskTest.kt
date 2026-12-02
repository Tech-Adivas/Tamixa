package com.tamixa.infrastructure.logging

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PiiMaskTest {

    @Test
    fun maskEmailsInFreeText_replacesSubstrings() {
        val raw = "Contact parent@example.com or foo.bar+baz@domain.co.uk for help."
        val out = PiiMask.maskEmailsInFreeText(raw)
        assertThat(out).doesNotContain("parent@example.com")
        assertThat(out).doesNotContain("foo.bar+baz@domain.co.uk")
        assertThat(out).contains("@example.com")
        assertThat(out).contains("@domain.co.uk")
    }

    @Test
    fun maskEmailsInFreeText_emptyUnchanged() {
        assertThat(PiiMask.maskEmailsInFreeText("")).isEmpty()
    }

    @org.junit.jupiter.api.Test
    fun `urlWithoutQuery drops API keys and signatures from logged URLs (SCAN-01)`() {
        val gemini = "https://generativelanguage.googleapis.com/v1beta/models/gemini:generateContent?key=AIzaFAKEFAKEFAKEFAKE"
        org.junit.jupiter.api.Assertions.assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini:generateContent", PiiMask.urlWithoutQuery(gemini))
        val presigned = "https://bucket.s3.amazonaws.com/a/b.mp4?X-Amz-Signature=abc123&X-Amz-Credential=x#frag"
        org.junit.jupiter.api.Assertions.assertEquals("https://bucket.s3.amazonaws.com/a/b.mp4", PiiMask.urlWithoutQuery(presigned))
        org.junit.jupiter.api.Assertions.assertEquals("", PiiMask.urlWithoutQuery(null))
    }
}
