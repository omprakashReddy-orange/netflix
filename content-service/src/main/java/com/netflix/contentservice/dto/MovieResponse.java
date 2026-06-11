package com.netflix.contentservice.dto;

import com.netflix.contentservice.model.Genre;
import com.netflix.contentservice.model.VideoStatus;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MovieResponse {
    private  String id;

    private String title;

    private String description;

    private Genre genre;
    private String director;
    private String cast;
    private int releaseYear;
    private double rating;
    private String thumbnailUrl;
    private int durationMinutes;

    //s3 key for the video file
    private String videoKey;

    //HLS master playlist URL for streaming
    private String hlsUrl;

    //status of video processing

    private VideoStatus videoStatus;

    private LocalDateTime  createdAt;
    private LocalDateTime updatedAt;
}
