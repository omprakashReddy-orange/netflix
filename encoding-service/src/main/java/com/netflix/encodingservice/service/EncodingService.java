package com.netflix.encodingservice.service;

import com.netflix.encodingservice.consumer.VideoEventConsumer;
import com.netflix.encodingservice.event.VideoEncodedEvent;
import com.netflix.encodingservice.event.VideoUploadedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class EncodingService {

    private final S3Client s3Client;
    private final KafkaTemplate<String, VideoEncodedEvent> kafkaTemplate;

    @Value("${aws.s3.bucketName}")
    private String bucketName;
    @Value("${ffmpeg.path}")
    private String ffmpegPath;
    @Value("${encoding.basepath}")
    private String basepath;

    private static final String VIDEO_ENCODED_TOPIC = "Video.encoded";

    /*
     * Define target video qualities and bitrates for encoding
     * VIDEO QUALITY to encode
     * Formate: resolution, bitrate, height
     * */
    private static final List<int[]> VIDEO_QUALITIES = Arrays.asList(
            new int[]{1920, 5000, 1080}, //1080p - 5000k bitrate
            new int[]{1280, 2800, 720},  //720p - 2800 bitrate
            new int[]{854, 1200, 480},  //480p - 1200k bitrate
            new int[]{640, 800, 360} //360p - 800k bitrate
    );

    /*
     * Main encoding pipeline
     *
     * steps:
     * 1. download th Raw video file from s3
     * 2. Encode the video to multiple video qualities using FFMPEG
     * 3. Generate HLS playlist (.m3u8) for each quality
     * 4. Create master playlist
     * 5. Upload all encoded files back to s3
     * 6. kafka will publish video encoded event to kafka
     * @param event
     * */
    public void encodeVideo(VideoUploadedEvent event) {
        log.info("Starting encoding process for movieId: {}", event.getMovieId());

        /*
        create a unique path for movie
        FORMATE: basepath/movieId
        */
        String jobPath = basepath + "/" + event.getMovieId();
        try {
            //create temp directory for encoding job
            Files.createDirectories(Paths.get(jobPath));
            Files.createDirectories(Paths.get(jobPath + "/encoded"));

            // 1. Download raw video from S3
            String localVideoPath = jobPath + "/raw_video.mp4";
            downloadFromS3(event.getVideoKey(), localVideoPath);
            log.info("Raw video downloaded successfully to path : {}", localVideoPath);

            // 2 & 3 Encode to multiple qualities + Generate HLS playlist

            for (int[] qualities : VIDEO_QUALITIES) {
                int width = qualities[0];
                int height = qualities[2];
                int bitRate = qualities[1];

                String qualityDir = jobPath + "/encoded/" + height + "p";
                Files.createDirectories(Paths.get(qualityDir));

                encodeToHLS(localVideoPath, qualityDir, width, height, bitRate);

                log.info("Encoded {}P successfully", height);

            }
            // 4. Create master playlist
            String masterPlaylistPath = jobPath + "/encoded/master.m3u8";
            generateMasterPlayList(masterPlaylistPath);
            log.info("Master playlist downloaded successfully to path : {}", masterPlaylistPath);

            //5. Upload all encoded files back to s3
            String encodedPrefix = "encoded/" + event.getMovieId() + "/";
            uploadEncodedFilesToS3(jobPath + "/encoded", encodedPrefix);
            log.info("Encoded files uploaded successfully to path : {}", encodedPrefix);

            // 6. Publish video encoded event to kafka
            String masterPlaylistKey = encodedPrefix + "master.m3u8";
            String hlsUrl = "https://" + bucketName + ".s3.amazonaws.com/" + masterPlaylistKey;

            VideoEncodedEvent encodedEvent = new VideoEncodedEvent(
                    event.getMovieId(),
                    hlsUrl,
                    masterPlaylistKey,
                    true, null
            );

            kafkaTemplate.send(VIDEO_ENCODED_TOPIC, encodedEvent);


        } catch (Exception e) {
            log.error("Error encoding movie id: {} , {}", event.getMovieId(), e.getMessage());
            VideoEncodedEvent failedEvent = new VideoEncodedEvent(
                    event.getMovieId(),
                    null,
                    null,
                    false,
                    e.getMessage()
            );
            kafkaTemplate.send(VIDEO_ENCODED_TOPIC, failedEvent);
        } finally {
            cleanUpTempFiles(jobPath);
        }

    }

    /**
     * CLEANUP all files after encoding
     * @param jobPath
     */
    private void cleanUpTempFiles(String jobPath) {
        try{
            Path path = Paths.get(jobPath);
            if(Files.notExists(path)){
                Files.walk(path)
                        .sorted(Comparator.reverseOrder())
                        .map(Path::toFile)
                        .forEach(File::delete);
                log.info("Deleted temp files successfully");
            }

        }catch (IOException e){
            log.warn("Failed while cleaning up temp files : {}", e.getMessage());
        }
    }

    private void uploadEncodedFilesToS3(String localDir, String s3Prefix) {
        File directory = new File(localDir);
        uploadDirectoryToS3(directory, localDir,s3Prefix);
    }

    /**
     * Recursively upload directory to S3
     * @param directory
     * @param localDir
     * @param s3Prefix
     */
    private void uploadDirectoryToS3(File directory, String localDir, String s3Prefix) {
        for(File file : directory.listFiles()) {
            if(file.isDirectory()) {
                uploadDirectoryToS3(file, localDir, s3Prefix);
            }
            else {
                String relativePath = file.getAbsolutePath()
                        .substring(localDir.length() + 1)
                        .replace("\\", "/");

                String s3key = s3Prefix  + relativePath;
                String  contentType = file.getName().endsWith(".m3u8") ? "application/x-mpegURL" : "video/MP2T";
                PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                        .bucket(bucketName)
                        .key(s3key)
                        .contentType(contentType)
                        .build();
                s3Client.putObject(putObjectRequest, RequestBody.fromFile(file));
                log.info("Uploaded file to S3: {}", s3key);

            }
        }
    }

    /*
     * Generate Master HLS playlist that references all quality playlist
     * This is th files that video players download first
     * */
    private void generateMasterPlayList(String masterPlaylistPath) throws IOException {
        StringBuilder master = new StringBuilder();
        master.append("#EXTM3U\n");
        master.append("EXT-X-VERSION: 3\n");


        //Add each quality to master playlist
        int[][] qualities = {{1920, 5000, 1080}, {1280, 2800, 720}, {854, 1200, 480}, {640, 800, 360}};

        for (int[] q : qualities) {
            int width = q[0];
            int height = q[2];
            int bitRate = q[1];
            master.append("#EXT-X-STREAM-INF: BANDWIDTH=")
                    .append(bitRate * 1000)
                    .append(", RESOLUTION=")
                    .append(width)
                    .append("x")
                    .append(height)
                    .append(",CODECS=\"avc1.42e01e,mp4a.40.2\"\n");
            master.append(height).append("p/playlist.m3u8\n\n");
        }

        Files.writeString(Paths.get(masterPlaylistPath), master.toString());

    }

    /*
     * Encode video to Hls FFmpeg
     * FFmpeg command creates:
     *  - Multiple  .ts files
     *
     * */
    private void encodeToHLS(String inputPath, String outputDir, int width, int height, int bitRate) throws IOException, InterruptedException {
        String playList = outputDir + "/playlist.m3u8";
        String segmentPattern = outputDir + "/segment_%03d.ts";

        //FFmpeg command to encode video to HLS format
        List<String> command = Arrays.asList(
                ffmpegPath,
                "-i", inputPath,                          //Input file
                "-vf", "scale=" + width + ":" + height,   //Scale to resolution
                "-c:v", "libx264",                        //Video codec
                "-b:v", bitRate + "k",                    //Bitrate
                "-c:a", "aac",//audio coded
                "-b:a", "128k",//audio bitrate
                "-hls_time", "10",//10 sec segment
                "-hls_list_size", "0",//keep all segments
                "-hls_segment_filename", segmentPattern,//segment naming
                "-f", "hls",//output format
                playList
        );
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);
        Process process = processBuilder.start();
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new RuntimeException("FFmpeg encoding failed with exit code: " + exitCode);
        }
    }

    /*
     * download the raw video file from s3 to local path
     * */
    private void downloadFromS3(String videoKey, String localVideoPath) {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(videoKey)
                .build();
        s3Client.getObject(getObjectRequest, Paths.get(localVideoPath));
    }

}
