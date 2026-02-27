package com.specbridge.utils

import java.nio.ByteBuffer

object VideoHeaderParser {
    /**
     * Extracts SPS and PPS from a byte buffer.
     * This is essential for the "Smart Encoder Priming" logic.
     */
    fun extractSpsPps(buffer: ByteBuffer): Pair<ByteArray?, ByteArray?> {
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        buffer.rewind()
        
        var sps: ByteArray? = null
        var pps: ByteArray? = null
        
        var i = 0
        while (i < bytes.size - 4) {
            // Check for 0x00 00 00 01 or 0x00 00 01 start code
            if (bytes[i].toInt() == 0 && bytes[i+1].toInt() == 0 && (bytes[i+2].toInt() == 1 || (bytes[i+2].toInt() == 0 && bytes[i+3].toInt() == 1))) {
                val startCodeLength = if (bytes[i+2].toInt() == 1) 3 else 4
                val nalType = bytes[i + startCodeLength].toInt() and 0x1F
                
                // Find next start code to get NAL unit length
                var nextStart = i + startCodeLength
                var foundNext = false
                while (nextStart < bytes.size - 3) {
                    if (bytes[nextStart].toInt() == 0 && bytes[nextStart+1].toInt() == 0 && (bytes[nextStart+2].toInt() == 1 || (bytes[nextStart+2].toInt() == 0 && bytes[nextStart+3].toInt() == 1))) {
                        foundNext = true
                        break
                    }
                    nextStart++
                }
                
                val end = if (foundNext) nextStart else bytes.size
                val nalUnit = bytes.copyOfRange(i, end)
                
                if (nalType == 7) sps = nalUnit
                if (nalType == 8) pps = nalUnit
                
                i = end - 1
            }
            i++
        }
        
        return sps to pps
    }
}
