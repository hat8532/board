// 서버(백엔드) 호출을 한곳에 모았다. 화면 파일에서는 api.list(...) 처럼 부르기만 한다.
// 실패하면 화면에 보여 줄 안내 문구를 담아 Error 를 던진다.

async function request(url, options) {
  const res = await fetch(url, options)
  if (res.ok) return res.json()               // 200번대면 JSON 을 자바스크립트 값으로 바꿔 돌려준다

  let message = '요청을 처리하지 못했습니다.'
  try {
    const body = await res.json()             // 서버 오류 응답: { status, error, message, path ... }
    if (/[가-힣]/.test(body.message)) message = body.message      // 서버가 보낸 한글 안내는 그대로 쓴다
    else if (res.status === 400) message = '요청 값이 올바르지 않습니다.'  // 영어 기술 문구는 감춘다
  } catch (e) {
    // 응답이 JSON 이 아니면 기본 문구를 쓴다
  }
  throw new Error(message)
}

// POST 요청: 데이터를 JSON 으로 바꿔서 본문에 실어 보낸다
function post(url, data) {
  return request(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  })
}

export const api = {
  list: (page) => request('/api/boards?page=' + encodeURIComponent(page)),  // 원문 목록
  count: () => request('/api/boards/count'),                               // 원문 전체 건수
  detail: (no) => request('/api/boards/' + no),                            // 글 한 건
  tree: (no) => request('/api/boards/' + no + '/tree'),                    // 글 + 모든 답글(깊이 포함)
  createRoot: (data) => post('/api/boards', data),                         // 원문 등록
  createReply: (no, data) => post('/api/boards/' + no + '/replies', data), // 답글 등록
}

// "2026-10-01T09:00:00" -> "2026-10-01 09:00"
export function formatDate(value) {
  return value ? value.replace('T', ' ').slice(0, 16) : ''
}
