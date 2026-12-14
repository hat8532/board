-- ============================================================
-- 하위 조회 재귀 쿼리 (WITH RECURSIVE)
-- 앱에서 쓰는 쿼리는 backend/src/main/resources/mapper/BoardMapper.xml 의 id="tree" 입니다.
-- (같은 쿼리이고, 아래 1 자리에 #{boardNo} 가 들어갑니다.)
--
-- [파라미터]
--   WHERE BOARD_NO = 1  의 1 = "기준 글 번호"
--   예) 1  -> 1번 글과 그 모든 답글  : 1, 2, 3, 4, 8, 7, 5  (깊이 0, 1, 2, 3, 4, 2, 1)
--       2  -> 2번 글과 그 모든 답글  : 2, 3, 4, 8, 7        (깊이 0, 1, 2, 3, 1)
--       10 -> 답글이 없는 10번은 자기 자신 한 건            (깊이 0)
--       없는 번호는 이 쿼리에서는 0건이고, 앱(Service)이 먼저 확인해서 404 로 알려 준다.
--
-- [열 설명]
--   depth : 기준 글이 0, 그 답글이 1, 답글의 답글이 2 ... (저장하지 않고 조회할 때 계산한다)
--   path  : 정렬용 경로. [부모의 path] + '/' + [내 구간]
--           내 구간 = 작성일 14자리(YYYYMMDDHHMMSS) + 글번호 19자리(앞을 0으로 채움)
--           구간 길이를 항상 같게 맞춰서, 글자순 정렬이 숫자순과 같아지게 한다.
--           (맞추지 않으면 글자 비교에서 '10' 이 '2' 보다 앞서 버린다)
--           글자순으로 정렬하면 "부모 -> 그 자손 전부 -> 다음 형제" 순서가 되고,
--           같은 부모의 자식은 작성일 오름차순(같으면 글번호 오름차순)이 된다.
--   CAST(... AS CHAR(4000)) : 재귀 쿼리의 열 크기는 시작 부분의 값으로 정해지므로,
--           path 가 길어져도 잘리지 않도록 시작 부분에서 미리 크게 잡는다. (약 117단계까지)
-- ============================================================

WITH RECURSIVE tree AS (
    -- 시작 부분: 기준 글 한 건 (depth = 0)
    SELECT BOARD_NO, PARENT_NO, TITLE, USERNAME, CREATED_AT,
           0 AS depth,
           CAST(CONCAT(DATE_FORMAT(CREATED_AT, '%Y%m%d%H%i%s'), LPAD(BOARD_NO, 19, '0')) AS CHAR(4000)) AS path
    FROM board
    WHERE BOARD_NO = 1

    UNION ALL

    -- 반복 부분: 이미 찾은 글(tree)을 부모로 가진 글을 board 에서 찾는다
    SELECT b.BOARD_NO, b.PARENT_NO, b.TITLE, b.USERNAME, b.CREATED_AT,
           t.depth + 1,
           CONCAT(t.path, '/', DATE_FORMAT(b.CREATED_AT, '%Y%m%d%H%i%s'), LPAD(b.BOARD_NO, 19, '0'))
    FROM board b
    JOIN tree t ON b.PARENT_NO = t.BOARD_NO
)
SELECT BOARD_NO, PARENT_NO, TITLE, USERNAME, CREATED_AT, depth
FROM tree
ORDER BY path;
