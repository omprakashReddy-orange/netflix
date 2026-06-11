package com.netflix.vedioservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    //publish event when vedio uploaded to s3
    //encoding service consume this topic
    @Bean
    public NewTopic videoUploadedTopic() {
        return TopicBuilder.name("videoUploadedTopic")
                .partitions(3)
                .replicas(1)
                .build();
    }

    //Publish when encoding is done and video is ready for streaming
    //streaming service consume this topic
    @Bean
    public NewTopic VideoEncodedTopic(){
        return TopicBuilder.name("VideoEncodedTopic")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
