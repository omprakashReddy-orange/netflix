package com.netflix.contentservice.model;


/*
* Tracking the video process lifecycle
*
* FLOW
*
* PENDING -> UPLOADED -> ENCODING -> ENCODED -> READY -> FAILED
* */

public enum VideoStatus {
    PENDING,// movie added but not uploaded yet
    UPLOADED,//raw video uploaded to s3
    ENCODING,//FFmpeg is encoding the raw video to different formats and resolutions, and storing the encoded videos back to s3
    ENCODED,//encoding completed
    READY,//HLS playlist is generated and ready to be streamed
    FAILED// Encoding failed
}
