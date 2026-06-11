package com.netflix.encodingservice.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


/*
* Consumer event published by EncodingService after successful encoding of a video
* */

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VideoEncodedEvent {
    private String movieId;
    private String hlsUrl; //master playlist URL for streaming
    private String masterPlaylist; //s3 key if master .m3u8
    private boolean success; // encoding success
    private String errorMessage; // encoding failed
}
