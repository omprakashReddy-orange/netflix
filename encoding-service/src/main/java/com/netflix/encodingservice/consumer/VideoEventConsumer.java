package com.netflix.encodingservice.consumer;

import com.netflix.encodingservice.event.VideoUploadedEvent;
import com.netflix.encodingservice.service.EncodingService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class VideoEventConsumer {

    private final EncodingService encodingService;


    /**
     * Listends to vedio.uploaded kafka topic and triggers encoding process for the uploaded video.
     * @param videoUploadedEvent the video upload event containing video details
     *
     * FLOW:
     *              Video service -> s3 upload -> kafka(vedio.upload) -> this consumes
     *              -> Encodingservice -> FFMpeg -> s3 -> kafka(vedio.encoded)
     */

    @KafkaListener(
            topics = "vedio.uploded",
            groupId = "encoding-service-group"
    )
    public void consumeVideoUploadedEvent(VideoUploadedEvent videoUploadedEvent){
        log.info("Received video uploaded event: {}", videoUploadedEvent);
        try {
            encodingService.encodeVideo(videoUploadedEvent);
            log.info("Successfully processed video uploaded event for movieId: {}", videoUploadedEvent.getMovieId());
        } catch (Exception e) {
            log.error("Error processing video uploaded event for movieId: {}. Error: {}", videoUploadedEvent.getMovieId(), e.getMessage());
            // Handle error, e.g., send to a dead letter queue or retry
        }
    }

}
