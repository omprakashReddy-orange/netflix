package com.netflix.vedioservice.controller;

import com.netflix.vedioservice.service.VideoService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/videos")
@AllArgsConstructor
@Slf4j
public class VideoController {
    private final VideoService  videoService;

    /*
    * upload vedio file for a movie
    * Accepts multipart file
    *
    * POST /api/v1/vedios/upload{movieId}
    * */
    @PostMapping("/upload/{movieId}")
    public ResponseEntity<String> uploadVideo(@PathVariable String movieId,
                                              @RequestParam("file") MultipartFile file) throws IOException {
        log.info("Video upload request for movie: {} file size {}MB",movieId,file.getSize()/ (1024 * 1024));
        // Implementation for uploading video file for a movie
        if(file.isEmpty()){
            return ResponseEntity.badRequest().body("File is empty");
        }

        String videoKey = videoService.uploadVideo(movieId, file);
        return ResponseEntity.ok("Video uploaded successfully!!, videoKey: " + videoKey+
                "- Encoding started automatically via Kafka..");
    }
}
