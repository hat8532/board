<script setup>
import { ref, computed } from 'vue'
import BoardList from './components/BoardList.vue'
import BoardDetail from './components/BoardDetail.vue'

// 화면 전환은 주소의 # 뒷부분(해시)으로 한다.
//   #/ 또는 #/?page=2   -> 목록 화면
//   #/boards/8          -> 8번 글 상세 화면
const hash = ref(window.location.hash)
window.addEventListener('hashchange', () => {   // # 뒷부분이 바뀔 때마다 새 값으로 갱신한다
  hash.value = window.location.hash
})

// "#/boards/8" 이면 "8", 다른 주소면 null
const boardNo = computed(() => {
  const m = hash.value.match(/^#\/boards\/(\d+)$/)
  return m ? m[1] : null
})

// "#/?page=2" 이면 "2", page 가 없으면 "1" (잘못된 값은 서버가 400 으로 알려 준다)
const page = computed(() => {
  const m = hash.value.match(/[?&]page=([^&]*)/)
  return m ? decodeURIComponent(m[1]) : '1'
})
</script>

<template>
  <div class="wrap">
    <header>
      <h1><a href="#/">계층형 질문·답변 게시판</a></h1>
      <p class="muted">원문에 답글을, 답글에 또 답글을 달 수 있습니다.</p>
    </header>

    <!-- boardNo 가 있으면 상세, 없으면 목록. :key 는 글이 바뀌면 화면을 새로 만들게 한다 -->
    <BoardDetail v-if="boardNo" :key="boardNo" :boardNo="boardNo" />
    <BoardList v-else :page="page" />
  </div>
</template>
