package com.board.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API 검증 (요청 -> 응답 상태코드와 본문). 검증 기록(VERIFICATION.md)의 근거.
 * 매 테스트 전에 board_test DB 를 초기 데이터 10건으로 되돌린다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = {"file:../db/01_schema.sql", "file:../db/02_data.sql"})
class BoardApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private static String body(String title, String username, String content) {
        return "{\"title\":\"" + title + "\",\"username\":\"" + username + "\",\"content\":\"" + content + "\"}";
    }

    // ---------- F01 원문 목록 ----------

    @Test
    void 목록_첫페이지는_10_6_1() throws Exception {
        mvc.perform(get("/api/boards?page=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].boardNo").value(10))
                .andExpect(jsonPath("$[1].boardNo").value(6))
                .andExpect(jsonPath("$[2].boardNo").value(1));
        mvc.perform(get("/api/boards/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("3"));
    }

    @Test
    void 목록_page를_안주면_1페이지() throws Exception {
        mvc.perform(get("/api/boards"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void 목록_범위밖_페이지는_오류가_아니라_빈목록() throws Exception {
        mvc.perform(get("/api/boards?page=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 목록_페이지가_0_음수_문자_소수면_400() throws Exception {
        mvc.perform(get("/api/boards?page=0"))
                .andExpect(status().isBadRequest())
                .andExpect(status().reason(containsString("페이지 번호")));
        mvc.perform(get("/api/boards?page=-1"))
                .andExpect(status().isBadRequest())
                .andExpect(status().reason(containsString("페이지 번호")));
        mvc.perform(get("/api/boards?page=abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/boards?page=9223372036854775807")).andExpect(status().isBadRequest());   // int 범위를 넘으면 숫자 변환 실패
        mvc.perform(get("/api/boards?page=1.5")).andExpect(status().isBadRequest());
    }

    @Test
    void 목록_11건이면_2페이지로_나뉜다() throws Exception {
        for (int i = 0; i < 8; i++) {   // 원문 3건 + 8건 = 11건
            mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                    .content(body("추가" + i, "작성자", "내용"))).andExpect(status().isCreated());
        }
        mvc.perform(get("/api/boards/count")).andExpect(content().string("11"));
        mvc.perform(get("/api/boards?page=1")).andExpect(jsonPath("$.length()").value(10));
        mvc.perform(get("/api/boards?page=2")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/boards?page=3")).andExpect(jsonPath("$.length()").value(0));
    }

    // ---------- F02 원문 등록 / F08 입력 검증 ----------

    @Test
    void 원문_등록은_201과_DB가_정한_번호와_등록일을_돌려준다() throws Exception {
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                        .content(body("새 글", "홍길동", "내용입니다")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.boardNo").value(11))
                .andExpect(jsonPath("$.parentNo").doesNotExist())
                .andExpect(jsonPath("$.title").value("새 글"))
                .andExpect(jsonPath("$.createdAt").exists());
        mvc.perform(get("/api/boards?page=1"))
                .andExpect(jsonPath("$[0].boardNo").value(11));   // 최신 글이 맨 위
    }

    @Test
    void 원문_등록은_클라이언트가_보낸_부모번호를_무시한다() throws Exception {
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentNo\":1,\"title\":\"원문\",\"username\":\"a\",\"content\":\"b\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentNo").doesNotExist());
    }

    @Test
    void 제목_앞뒤_공백은_제거해서_저장한다() throws Exception {
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                        .content(body("   앞뒤공백   ", " 작성자 ", "  내용  ")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("앞뒤공백"))
                .andExpect(jsonPath("$.username").value("작성자"))
                .andExpect(jsonPath("$.content").value("내용"));
    }

    @Test
    void 제목이_공백만이면_400() throws Exception {
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                        .content(body("    ", "작성자", "내용")))
                .andExpect(status().isBadRequest())
                .andExpect(status().reason(containsString("제목은")));
    }

    @Test
    void 작성자가_공백만이면_400() throws Exception {
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                        .content(body("제목", "   ", "내용")))
                .andExpect(status().isBadRequest())
                .andExpect(status().reason(containsString("작성자는")));
    }

    @Test
    void 내용이_공백만이면_400() throws Exception {
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                        .content(body("제목", "작성자", "   ")))
                .andExpect(status().isBadRequest())
                .andExpect(status().reason(containsString("내용은")));
    }

    @Test
    void 필드가_아예_없어도_400() throws Exception {
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 길이_경계값_100_30_5000은_통과() throws Exception {
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                        .content(body("가".repeat(100), "나".repeat(30), "다".repeat(5000))))
                .andExpect(status().isCreated());
    }

    @Test
    void 길이_경계값_제목101_작성자31_내용5001은_각각_400() throws Exception {
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                        .content(body("가".repeat(101), "작성자", "내용")))
                .andExpect(status().isBadRequest())
                .andExpect(status().reason(containsString("제목은")));
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                        .content(body("제목", "나".repeat(31), "내용")))
                .andExpect(status().isBadRequest())
                .andExpect(status().reason(containsString("작성자는")));
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                        .content(body("제목", "작성자", "다".repeat(5001))))
                .andExpect(status().isBadRequest())
                .andExpect(status().reason(containsString("내용은")));
    }

    @Test
    void 깨진_JSON은_400() throws Exception {
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON).content("{title:"))
                .andExpect(status().isBadRequest());
    }

    // ---------- F03 답글 등록 ----------

    @Test
    void 답글_등록은_부모번호가_채워진다_답글의_답글도_된다() throws Exception {
        mvc.perform(post("/api/boards/4/replies").contentType(MediaType.APPLICATION_JSON)
                        .content(body("4번의 답글", "누구", "내용")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentNo").value(4));
    }

    @Test
    void 없는_부모에_답글을_달면_404() throws Exception {
        mvc.perform(post("/api/boards/999/replies").contentType(MediaType.APPLICATION_JSON)
                        .content(body("제목", "누구", "내용")))
                .andExpect(status().isNotFound())
                .andExpect(status().reason(containsString("없는 글입니다")));
    }

    @Test
    void 답글_입력_검증도_같다() throws Exception {
        mvc.perform(post("/api/boards/1/replies").contentType(MediaType.APPLICATION_JSON)
                        .content(body("  ", "누구", "내용")))
                .andExpect(status().isBadRequest())
                .andExpect(status().reason(containsString("제목")));
    }

    // ---------- F04, F05 하위 조회 ----------

    @Test
    void 하위조회_1번_기준() throws Exception {
        mvc.perform(get("/api/boards/1/tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].boardNo").value(1)).andExpect(jsonPath("$[0].depth").value(0))
                .andExpect(jsonPath("$[1].boardNo").value(2)).andExpect(jsonPath("$[1].depth").value(1))
                .andExpect(jsonPath("$[2].boardNo").value(3)).andExpect(jsonPath("$[2].depth").value(2))
                .andExpect(jsonPath("$[3].boardNo").value(4)).andExpect(jsonPath("$[3].depth").value(3))
                .andExpect(jsonPath("$[4].boardNo").value(8)).andExpect(jsonPath("$[4].depth").value(4))
                .andExpect(jsonPath("$[5].boardNo").value(7)).andExpect(jsonPath("$[5].depth").value(2))
                .andExpect(jsonPath("$[6].boardNo").value(5)).andExpect(jsonPath("$[6].depth").value(1));
    }

    @Test
    void 하위조회_2번_기준은_깊이가_0부터_다시_시작() throws Exception {
        mvc.perform(get("/api/boards/2/tree"))
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].boardNo").value(2)).andExpect(jsonPath("$[0].depth").value(0))
                .andExpect(jsonPath("$[1].boardNo").value(3)).andExpect(jsonPath("$[1].depth").value(1))
                .andExpect(jsonPath("$[2].boardNo").value(4)).andExpect(jsonPath("$[2].depth").value(2))
                .andExpect(jsonPath("$[3].boardNo").value(8)).andExpect(jsonPath("$[3].depth").value(3))
                .andExpect(jsonPath("$[4].boardNo").value(7)).andExpect(jsonPath("$[4].depth").value(1));
    }

    @Test
    void 하위조회_답글없는_10번은_한건_깊이0이고_없는번호와_구분된다() throws Exception {
        mvc.perform(get("/api/boards/10/tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].boardNo").value(10))
                .andExpect(jsonPath("$[0].depth").value(0));
        mvc.perform(get("/api/boards/999/tree"))
                .andExpect(status().isNotFound());
    }

    @Test
    void 같은_부모의_자식은_작성일_오름차순_같으면_글번호_오름차순() throws Exception {
        // 1번의 자식: 2(10-01 09:00), 5(10-01 09:00) 인 상태에서
        // 11번 = 더 이른 작성일(09-30), 12번 = 더 늦은 작성일(10-02) 자식을 넣는다.
        jdbc.update("INSERT INTO board (BOARD_NO, PARENT_NO, TITLE, USERNAME, CONTENT, CREATED_AT) VALUES (11, 1, '이른', 'a', 'a', '2026-09-30 09:00:00')");
        jdbc.update("INSERT INTO board (BOARD_NO, PARENT_NO, TITLE, USERNAME, CONTENT, CREATED_AT) VALUES (12, 1, '늦은', 'a', 'a', '2026-10-02 09:00:00')");
        // 기대 순서: 1, 11(가장 이름), 2, 3, 4, 8, 7, 5, 12
        mvc.perform(get("/api/boards/1/tree"))
                .andExpect(jsonPath("$.length()").value(9))
                .andExpect(jsonPath("$[0].boardNo").value(1))
                .andExpect(jsonPath("$[1].boardNo").value(11))
                .andExpect(jsonPath("$[2].boardNo").value(2))
                .andExpect(jsonPath("$[3].boardNo").value(3))
                .andExpect(jsonPath("$[4].boardNo").value(4))
                .andExpect(jsonPath("$[5].boardNo").value(8))
                .andExpect(jsonPath("$[6].boardNo").value(7))
                .andExpect(jsonPath("$[7].boardNo").value(5))
                .andExpect(jsonPath("$[8].boardNo").value(12));
    }

    @Test
    void 깊이는_4로_고정되지_않는다_10단계까지_이어진다() throws Exception {
        long parent = 10;
        for (int i = 0; i < 10; i++) {
            mvc.perform(post("/api/boards/" + parent + "/replies").contentType(MediaType.APPLICATION_JSON)
                    .content(body("깊이" + (i + 1), "작성자", "내용"))).andExpect(status().isCreated());
            parent = 11 + i;
        }
        mvc.perform(get("/api/boards/10/tree"))
                .andExpect(jsonPath("$.length()").value(11))
                .andExpect(jsonPath("$[10].depth").value(10));
    }

    // ---------- F06 상세 ----------

    @Test
    void 상세는_내용까지_돌려주고_없으면_404() throws Exception {
        mvc.perform(get("/api/boards/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("설치 오류 문의"))
                .andExpect(jsonPath("$.content").value("오류문의"))
                .andExpect(jsonPath("$.parentNo").value(2));
        mvc.perform(get("/api/boards/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void 번호가_숫자가_아니면_400_없는_주소는_404() throws Exception {
        mvc.perform(get("/api/boards/abc"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/boards/abc/tree"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/nothing"))
                .andExpect(status().isNotFound());
    }
}
