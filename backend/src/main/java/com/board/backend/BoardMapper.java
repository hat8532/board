package com.board.backend;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface BoardMapper {
    // 원문 답글 등록
    int create(BoardDTO boardDTO);
    // 기준 글과 그 아래 모든 답글
    List<BoardDTO> tree(Long boardNo);
    // 원문 목록
    List<BoardDTO> list(@Param("limit") int limit, @Param("offset") int offset);
    // 원문 총 개수
    int count();
    // 번호로 원문 답글 하나 조회
    BoardDTO selectById(Long boardNo);
}
