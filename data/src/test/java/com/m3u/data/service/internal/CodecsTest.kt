package com.m3u.data.service.internal

import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS
import kotlin.test.Test
import kotlin.test.assertEquals

class CodecsTest {
    @Test
    fun tsExtractorEnablesBothLiveStreamFlags() {
        val flags = Codecs.tsExtractorFlags()
        assertEquals(FLAG_ALLOW_NON_IDR_KEYFRAMES, flags and FLAG_ALLOW_NON_IDR_KEYFRAMES)
        assertEquals(FLAG_DETECT_ACCESS_UNITS, flags and FLAG_DETECT_ACCESS_UNITS)
    }
}
