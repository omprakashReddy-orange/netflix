package com.netflix.streamingservice.service;

import com.netflix.streamingservice.dto.StreamingResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class StreamingService {

    private final S3Presigner s3Presigner;
    private final RedisTemplate<String, String> redisTemplate;
    private final S3Client s3Client;

    @Value("${aws.s3.bucketName}")
    private String bucketName;

    @Value("${aws.s3.presignUrlExpiryMinutes}")
    private long preSignedUrlExpiresInMinutes;


    //Redis key for caching the streaming URLS

    private final static String STREAMING_URL_CACHE_PREFIX = "streaming:url:";

    /**
     * GET streaming url for movie
     *
     * @param movieId
     * @param playlistKey
     * @return FLOW:
     * 1. check redis cache for existing presigned url
     * 2. if chached - return
     * 3. If not generate new presigned url from s3 and cache it
     * 4. return streaming URL
     * <p>
     * Why PreSigned URLs?
     * -s3 bucket is private locker - vedios are not publically available
     * -presigned URL gives temporary access (X minites)
     * - prevents unauthorized downloads
     */
    public StreamingResponse getStreamingUrl(String movieId, String playlistKey) {
        log.info("Fetching streaming URL for movieId: {}", movieId);

        String CACHE_KEY = STREAMING_URL_CACHE_PREFIX + movieId;


        if (redisTemplate.hasKey(CACHE_KEY)) {
            return new StreamingResponse(movieId, redisTemplate.opsForValue().get(CACHE_KEY), "1080, 720, 480, 360", preSignedUrlExpiresInMinutes);
        }
        //generate new presigned url
        log.info("Fetching streaming URL for movieId: {}", movieId);
        String preSignedUrl = generatePresignedUrl(playlistKey);

        //Cache in redis for 55 mins
        //(5 mins lees that actual expiry to account for network delays and processing time)
        redisTemplate.opsForValue().set(CACHE_KEY, preSignedUrl, 55, TimeUnit.MINUTES);

        log.info("Fetching streaming URL for movieId and cashed to redis: {}", movieId);

        return StreamingResponse.builder()
                .movieId(movieId)
                .streamingUrl(preSignedUrl)
                .quality("1080, 720, 480, 360")
                .expiresInMinutes(preSignedUrlExpiresInMinutes)
                .build();


    }

    /**
     *
     * Generate presigned url
     *
     * @param playlistKey
     * @return
     */
    private String generatePresignedUrl(String playlistKey) {
        return s3Presigner.presignGetObject(builder -> builder
                        .getObjectRequest(request -> request.bucket(bucketName).key(playlistKey))
                        .signatureDuration(Duration.ofMinutes(preSignedUrlExpiresInMinutes)))
                .url()
                .toString();
    }

    /**
     *
     * INVALIDATE CACHE STREAMING URL
     * called when vedio is re-encoded or updated
     */
    public void invalidateCacheInRedis(String movieId) {
        redisTemplate.delete(STREAMING_URL_CACHE_PREFIX + movieId);
        log.info("Invalidating streaming URL for movieId: {}", movieId);
    }

    /**
     * Key method that makes everything secure
     *
     * @param movieId
     * @param path
     * @return
     */
    public String getSignedPlayList(String movieId, String path) {

        //getBasepath
        String basepath = path.substring(0, path.lastIndexOf("/") + 1);

        //read m3u8 content from s3
        String m3u8Content = readFromS3(path);

        String signedContent = rewriteM3u8SignedUrls(m3u8Content, basepath);

        return signedContent;
    }

    /**
     * Read file content from s3
     *
     * @param m3u8Content
     * @param basepath
     * @return
     */
    private String rewriteM3u8SignedUrls(String m3u8Content, String basepath) {

        StringBuilder stringBuilder = new StringBuilder();
        for (String line : m3u8Content.split("\n")) {
            String trimmedLine = line.trim();

            if (trimmedLine.isEmpty() || trimmedLine.startsWith("#")) {
                stringBuilder.append(line).append("\n");
                continue;
            }

            //this is a segment or playlist build full s3 object key
            String s3Key = basepath + trimmedLine;
            String signedurl = generatePresignedUrl(s3Key);

            stringBuilder.append(signedurl).append("\n");


        }
        return stringBuilder.toString();
    }

    /**
     *
     * @param path
     * @return
     */
    private String readFromS3(String path) {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(path)
                .build();

        ResponseInputStream<GetObjectResponse> inputStream =  s3Client.getObject(getObjectRequest);
        return new BufferedReader(new InputStreamReader(inputStream))
                .lines()
                .collect(Collectors.joining("\n"));
    }
}
