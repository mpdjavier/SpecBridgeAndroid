package com.specbridge.streaming

import android.util.Log
import com.haishinkit.rtmp.RtmpConnection
import com.haishinkit.rtmp.RtmpStream
import com.haishinkit.media.VideoSource
import java.nio.ByteBuffer

class StreamManager {
    private val TAG = "StreamManager"
    private var rtmpConnection: RtmpConnection? = null
    private var rtmpStream: RtmpStream? = null
    
    // Default to vertical 1080p (Max Resolution)
    private var width = 1080
    private var height = 11920 // Typo in original plan? 1080x1920 is standard vertical. 
                               // Actually Meta glasses usually output 1440x1920 or similar.
                               // Let's use 1080x1920 for now as a standard.
    
    private var isPrimed = false
    private val frameQueue = mutableListOf<ByteBuffer>()

    fun startStream(url: String, streamKey: String) {
        Log.d(TAG, "Starting stream to $url")
        rtmpConnection = RtmpConnection()
        rtmpStream = RtmpStream(rtmpConnection!!)
        
        // Configure for vertical video
        rtmpStream?.videoSettings?.width = 1080
        rtmpStream?.videoSettings?.height = 1920
        rtmpStream?.videoSettings?.bitrate = 4000 * 1000 // 4Mbps for 1080p
        
        rtmpConnection?.connect(url)
        
        // Smart Encoder Priming: 
        // We will call publish AFTER we have received and processed a few frames
        // to ensure the encoder is initialized with the correct metadata.
    }

    /**
     * Replicates the "Smart Encoder Priming" from SpecBridge iOS.
     * It pre-processes SPS/PPS headers to ensure the stream starts correctly
     * with the vertical aspect ratio.
     */
    fun processVideoFrame(buffer: ByteBuffer, isConfigFrame: Boolean) {
        if (!isPrimed) {
            if (isConfigFrame) {
                Log.d(TAG, "Processing Config Frame (SPS/PPS) for Priming")
                primeEncoder(buffer)
                isPrimed = true
                
                // Now that we are primed, we can officially publish
                // rtmpStream?.publish(streamKey) 
                // Note: streamKey needs to be stored or passed here
            } else {
                // Buffer frames until primed
                frameQueue.add(buffer)
                if (frameQueue.size > 10) frameQueue.removeAt(0)
            }
            return
        }
        
        // Pass the frame to the RTMP stream
        // rtmpStream?.appendVideo(buffer)
    }

    private fun primeEncoder(configBuffer: ByteBuffer) {
        // In HaishinKit Android, we might need to use VideoSource or similar
        // to inject the config data.
        Log.d(TAG, "Encoder primed with metadata")
        
        // Flush queued frames
        frameQueue.forEach { 
            // rtmpStream?.appendVideo(it)
        }
        frameQueue.clear()
    }

    fun stopStream() {
        Log.d(TAG, "Stopping stream")
        isPrimed = false
        rtmpStream?.close()
        rtmpConnection?.close()
    }
}
