package com.netflix.contentservice.service.impl;

import com.netflix.contentservice.dto.MovieRequest;
import com.netflix.contentservice.dto.MovieResponse;
import com.netflix.contentservice.model.Movie;
import com.netflix.contentservice.model.VideoStatus;
import com.netflix.contentservice.repository.ContentRepository;
import com.netflix.contentservice.service.ContentService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
@AllArgsConstructor
public class ContentServiceImpl implements ContentService {

    private final ContentRepository contentRepository;

    /*
     * add a new movie to the catalog
     * Video is not yet uploaded at this stage
     * */
    @Override
    public MovieResponse addMovie(MovieRequest movieRequest) {

        log.info("Adding new movie to catalog: {}", movieRequest.getTitle());

        Movie movie = new Movie();
        movie.setTitle(movieRequest.getTitle());
        movie.setCast(movieRequest.getCast());
        movie.setDirector(movieRequest.getDirector());
        movie.setGenre(movieRequest.getGenre());
        movie.setDescription(movieRequest.getDescription());
        movie.setReleaseYear(movieRequest.getReleaseYear());
        movie.setRating(movieRequest.getRating());
        movie.setDurationMinutes(movieRequest.getDurationMinutes());
        movie.setVideoStatus(VideoStatus.PENDING);
        movie.setThumbnailUrl(movieRequest.getThumbnail());
        movie.setDurationMinutes(movieRequest.getDurationMinutes());

        Movie savedMovie = contentRepository.save(movie);

        return mapToResponse(savedMovie);
    }


    @Override
    public List<MovieResponse> getAllMovies() {
        return contentRepository.findAll().stream().map(this::mapToResponse).toList();
    }

    @Override
    public MovieResponse getMovie(String id) {
        return contentRepository.findById(id).map(this::mapToResponse).orElseThrow(() -> new RuntimeException("Movie not found with id: " + id));
    }

    /*
     * get movies by genre
     *
     * */
    @Override
    public List<MovieResponse> getMoviesByGenre(String genre) {
        return contentRepository.findByGenre(genre)
                .stream().map(this::mapToResponse).toList();
    }

    /*
     * search movies by title
     * @param query - search query for movie title
     * @return list of movies matching the search query
     * */
    @Override
    public List<MovieResponse> searchMovies(String query) {
        return contentRepository.findByTitleContainingIgnoreCase(query)
                .stream().map(this::mapToResponse).toList();
    }

    public void updateVideoKey(String movieId, String videoKey) {
        log.info("Updating video key for movieId: {} and videoKey: {}", movieId, videoKey);
        Movie movie = contentRepository.findById(movieId).orElseThrow(() -> new RuntimeException("Movie not found with id: " + movieId));
        movie.setVideoKey(videoKey);
        movie.setVideoStatus(VideoStatus.UPLOADED);
        contentRepository.save(movie);
    }

    public void updateHLSUrl(String movieId, String hlsUrl) {
        log.info("Updating HLS URL for movieId: {} and HLS URL: {}", movieId, hlsUrl);
        Movie movie = contentRepository.findById(movieId).orElseThrow(() -> new RuntimeException("Movie not found with id: " + movieId));
        movie.setHlsUrl(hlsUrl);
        movie.setVideoStatus(VideoStatus.READY);
        contentRepository.save(movie);

        log.info("Movie with id: {} is now ready for streaming with HLS URL: {}", movieId, hlsUrl);
    }

    private MovieResponse mapToResponse(Movie savedMovie) {
        MovieResponse movieResponse = new MovieResponse();
        movieResponse.setId(savedMovie.getId());
        movieResponse.setTitle(savedMovie.getTitle());
        movieResponse.setCast(savedMovie.getCast());
        movieResponse.setDirector(savedMovie.getDirector());
        movieResponse.setGenre(savedMovie.getGenre());
        movieResponse.setDescription(savedMovie.getDescription());
        movieResponse.setReleaseYear(savedMovie.getReleaseYear());
        movieResponse.setRating(savedMovie.getRating());
        movieResponse.setDurationMinutes(savedMovie.getDurationMinutes());
        movieResponse.setVideoStatus(savedMovie.getVideoStatus());
        movieResponse.setThumbnailUrl(savedMovie.getThumbnailUrl());
        return movieResponse;
    }
}
