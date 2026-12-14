package com.board.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Mapper(SQL) 검증. 과제 5항의 정답과 비교한다.
 * 매 테스트 전에 board_test DB 를 초기 데이터 10건으로 되돌린다.
 */
@SpringBootTest
@Sql(scripts = {"file:../db/01_schema.sql", "file:../db/02_data.sql"})
class BackendApplicationTests {

    @Autowired
    private BoardMapper boardMapper;

    @Test
    void contextLoads() {
    }

    private List<Long> numbers(List<BoardDTO> list) {
        return list.stream().map(BoardDTO::getBoardNo).toList();
    }

    private List<Integer> depths(List<BoardDTO> list) {
        return list.stream().map(BoardDTO::getDepth).toList();
    }

    @Test
    void 원문목록_첫페이지는_10_6_1() {
        assertEquals(List.of(10L, 6L, 1L), numbers(boardMapper.list(10, 0)));
        assertEquals(3, boardMapper.count());
    }

    @Test
    void 원문목록_범위밖은_빈목록() {
        assertEquals(0, boardMapper.list(10, 10).size());
    }

    @Test
    void 하위조회_1번기준_순서와_깊이() {
        List<BoardDTO> tree = boardMapper.tree(1L);
        assertEquals(List.of(1L, 2L, 3L, 4L, 8L, 7L, 5L), numbers(tree));
        assertEquals(List.of(0, 1, 2, 3, 4, 2, 1), depths(tree));
    }

    @Test
    void 하위조회_2번기준_순서와_깊이() {
        List<BoardDTO> tree = boardMapper.tree(2L);
        assertEquals(List.of(2L, 3L, 4L, 8L, 7L), numbers(tree));
        assertEquals(List.of(0, 1, 2, 3, 1), depths(tree));
    }

    @Test
    void 하위조회_답글없는_10번은_자기자신_한건_깊이0() {
        List<BoardDTO> tree = boardMapper.tree(10L);
        assertEquals(List.of(10L), numbers(tree));
        assertEquals(List.of(0), depths(tree));
    }

    @Test
    void 번호로_하나_조회_없으면_null() {
        assertEquals("프로그램 설치 문의", boardMapper.selectById(1L).getTitle());
        assertNull(boardMapper.selectById(999L));
    }
}
