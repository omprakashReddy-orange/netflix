package com.netflix.vedioservice.service.impl;

import com.netflix.vedioservice.event.VideoUploadEvent;
import com.netflix.vedioservice.service.VideoService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.UUID;

@Service
@Slf4j
@AllArgsConstructor
public class VideoServiceImpl implements VideoService {

    private final S3Client s3Client;
    private final KafkaTemplate<String, VideoUploadEvent> kafkaTemplate;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    private static final String VIDEO_UPLOAD_TOPIC = "video-upload-topic";

    /*
     * upload th video to aws s3 and publish a video upload event to kafka for encoding
     *
     * FLOW:
     * receive multipart file -> Generate unique s3 key -> upload to s3 -> publish event to kafka ->
     * Encoding service picks up and starts FFmpeg
     * */

    @Override
    public String uploadVideo(String movieId, MultipartFile file) throws IOException {
        log.info("starting video upload for movie: {} file name {}", movieId, file.getOriginalFilename());
        // Generate unique S3 key
        //Formate of the key is : raw/movieId/UUID_filename
        String videoKey = "raw/" + movieId + "/" + UUID.randomUUID() + "_" + file.getOriginalFilename();
        //build the request to send the file to s3
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(videoKey)
                .contentType(file.getContentType())
                .contentLength(file.getSize())
                .build();

        s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        log.info("video uploaded to s3 with key: {}", videoKey);

        //Public Event to kafka then encoding service will consume this and starts FFMPEG

        VideoUploadEvent event = new VideoUploadEvent();
        event.setVideoKey(videoKey);
        event.setBucketName(bucketName);
        event.setMovieId(movieId);
        event.setOriginalFileName(file.getOriginalFilename());
        event.setFileSizeBytes(file.getSize());

        kafkaTemplate.send(VIDEO_UPLOAD_TOPIC, event);

        log.info("video uploaded to s3 event published: movieId {}", movieId);

        return videoKey;
    }
}
