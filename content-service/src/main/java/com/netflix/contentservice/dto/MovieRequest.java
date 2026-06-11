package com.netflix.contentservice.dto;

import com.netflix.contentservice.model.Genre;
import com.netflix.contentservice.model.VideoStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MovieRequest {

    @NotBlank(message = "title is required")
    private String title;
    private String description;
    private String director;

    @NotNull(message = "genre is required")
    private Genre genre;
    private VideoStatus videoStatus;
    private String cast;
    private int releaseYear;
    private double rating;
    private String thumbnail;
    private int durationMinutes;
}
