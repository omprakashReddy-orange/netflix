package com.netflix.contentservice.service;

import com.netflix.contentservice.dto.MovieRequest;
import com.netflix.contentservice.dto.MovieResponse;
import jakarta.validation.Valid;

import java.util.List;

public interface ContentService {
    public MovieResponse addMovie(@Valid MovieRequest movieRequest);

    List<MovieResponse> getAllMovies();

    MovieResponse getMovie(@Valid String id);

    List<MovieResponse> getMoviesByGenre(String genre);

    List<MovieResponse> searchMovies(@Valid String query);
}
