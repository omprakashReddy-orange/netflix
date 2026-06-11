package com.netflix.vedioservice.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface VideoService {
    String uploadVideo(String movieId, MultipartFile file) throws IOException;
}
