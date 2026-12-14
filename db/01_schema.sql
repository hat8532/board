-- 계층형 질문·답변 게시판: 테이블 생성 스크립트 (MariaDB)
-- 원문과 답글을 한 테이블(board)에 저장한다.
--   PARENT_NO 가 NULL  -> 원문
--   PARENT_NO 에 번호  -> 그 번호 글의 답글 (자기 참조 FK)
-- 주의: 실행하면 기존 board 테이블과 데이터가 지워진다.

DROP TABLE IF EXISTS board;

CREATE TABLE board (
    BOARD_NO   BIGINT        NOT NULL AUTO_INCREMENT,           -- 글 번호 (DB가 부여)
    PARENT_NO  BIGINT        NULL,                              -- 부모 글 번호 (원문이면 NULL)
    TITLE      VARCHAR(100)  NOT NULL,                          -- 제목
    USERNAME   VARCHAR(30)   NOT NULL,                          -- 작성자
    CONTENT    VARCHAR(5000) NOT NULL,                          -- 내용
    CREATED_AT DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP, -- 등록일 (DB가 부여)
    PRIMARY KEY (BOARD_NO),
    KEY idx_board_parent (PARENT_NO),
    CONSTRAINT fk_board_parent FOREIGN KEY (PARENT_NO) REFERENCES board (BOARD_NO)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
