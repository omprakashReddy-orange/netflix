package com.netflix.streamingservice.controller;

import com.netflix.streamingservice.dto.StreamingResponse;
import com.netflix.streamingservice.service.StreamingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.coyote.Response;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/streaming")
@Slf4j
@RequiredArgsConstructor
public class StreamingController {

    private final StreamingService streamingService;
    private final RedisTemplate<String, String> redisTemplate;
    private final String MASTER_PLAYLIST_KEY_PREFIX = "streaming:playlist:";

    /**
     *
     * @GET /api/v1/streaming/{movieId}
     * Returns presigned HLS playlist URL
     */

    @GetMapping("/{movieId}")
    public ResponseEntity<StreamingResponse> getStreamingURL(@PathVariable("movieId") String movieId) {
        //get master playlist key from redis
        String playlistKey = redisTemplate.opsForValue().get(MASTER_PLAYLIST_KEY_PREFIX + movieId);

        if (playlistKey == null) {
            return ResponseEntity.notFound().build();
        }

        StreamingResponse response = streamingService.getStreamingUrl(movieId, playlistKey);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{movieId}/playlist")
    public ResponseEntity<String> getSignPlayList(
            @PathVariable("movieId") String movieId,
            @RequestParam String path
    ){
        String signedPlayList = streamingService.getSignedPlayList(movieId,path);
        return ResponseEntity.ok()
                .header("Content-Type", "application/x-mpegURL")
                .body(signedPlayList);

    }

}
