package com.itheima.soundscape1.dto;

import lombok.Data;

@Data
public class SongUpdateDTO {
    private String songName;
    private String artist;
    private String album;
    private Integer duration;
}