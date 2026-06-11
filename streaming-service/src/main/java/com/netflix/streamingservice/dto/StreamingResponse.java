package com.netflix.streamingservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class StreamingResponse {
    private String movieId;
    private String streamingUrl;  //presigned HLS master playlist
    private String quality;      // available quality
    private long expiresInMinutes; // expiry time
}
