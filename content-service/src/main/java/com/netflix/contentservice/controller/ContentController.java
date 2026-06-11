package com.netflix.contentservice.controller;

import com.netflix.contentservice.service.ContentService;
import com.netflix.contentservice.dto.MovieRequest;
import com.netflix.contentservice.dto.MovieResponse;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Slf4j
@RequestMapping("/api/v1/movies")
@AllArgsConstructor
public class ContentController {

    private final ContentService contentService;

    //add movie to catalog
    @PostMapping
    public ResponseEntity<MovieResponse> addMovie(@Valid @RequestBody MovieRequest movieRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contentService.addMovie(movieRequest));
    }

    @GetMapping
    public ResponseEntity<List<MovieResponse>> getAllMovies() {
        return ResponseEntity.status(HttpStatus.OK).body(contentService.getAllMovies());
    }

    @GetMapping("/{id}")
    public ResponseEntity<MovieResponse> getMovie(@Valid @RequestParam("id") String id) {
        return ResponseEntity.status(HttpStatus.OK).body(contentService.getMovie(id));
    }

    @GetMapping("/genre/{genre}")
    public ResponseEntity<List<MovieResponse>> getGenre(@PathVariable("genre") String genre) {
        return ResponseEntity.status(HttpStatus.OK).body(contentService.getMoviesByGenre(genre));
    }

    @GetMapping("/search")
    public ResponseEntity<List<MovieResponse>> searchMovies(@Valid @RequestParam("query") String query) {
        return ResponseEntity.status(HttpStatus.OK).body(contentService.searchMovies(query));
    }
}
