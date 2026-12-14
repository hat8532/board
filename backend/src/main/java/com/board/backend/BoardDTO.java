package com.board.backend;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class BoardDTO {
    private Long boardNo;
    private Long parentNo;
    private String title;
    private String username;
    private String content;
    private LocalDateTime createdAt;
    private Integer depth;
}
