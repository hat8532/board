<script setup>
import { ref, computed, watch } from 'vue'
import { api, formatDate } from '../api.js'
import PostForm from './PostForm.vue'

const props = defineProps(['page'])      // 보고 있는 페이지 번호 (App.vue 가 주소에서 읽어 넘겨 준다)

const PAGE_SIZE = 10                     // 한 페이지에 보여 줄 글 수 (서버와 같은 값)
const list = ref([])                     // 원문 목록
const totalCount = ref(0)                // 원문 전체 건수
const error = ref('')                    // 오류 안내 문구
const showForm = ref(false)              // 새 글 폼을 열었나
const formError = ref('')                // 서버가 돌려준 등록 오류 문구

const currentPage = computed(() => Number(props.page))
const totalPages = computed(() => Math.ceil(totalCount.value / PAGE_SIZE))   // 전체 페이지 수 = 건수 / 10 올림

// 페이지 번호 버튼: 현재 페이지 앞뒤 4개까지만 보여 준다
const pageNumbers = computed(() => {
  const start = Math.max(1, currentPage.value - 4)
  const end = Math.min(totalPages.value, currentPage.value + 4)
  const numbers = []
  for (let i = start; i <= end; i++) numbers.push(i)
  return numbers
})

// 서버에서 목록과 건수를 받아 온다
async function load() {
  error.value = ''
  try {
    list.value = await api.list(props.page)
    totalCount.value = await api.count()
  } catch (e) {
    list.value = []
    error.value = e.message
  }
}

// page 가 바뀔 때마다(그리고 처음에 한 번) load 를 실행한다
watch(() => props.page, load, { immediate: true })

function goPage(p) {
  window.location.hash = '#/?page=' + p          // 주소가 바뀌면 App.vue 가 page 를 다시 읽는다
}

// 새 글(원문) 등록
async function saveNew(data) {
  formError.value = ''
  try {
    await api.createRoot(data)
    showForm.value = false
    if (props.page === '1') await load()         // 이미 1페이지면 다시 불러오고
    else goPage(1)                               // 아니면 1페이지로 이동한다 (최신 글이 맨 위)
  } catch (e) {
    formError.value = e.message
  }
}
</script>

<template>
  <div class="bar">
    <h2>원문 목록 <span v-if="!error" class="muted">(전체 {{ totalCount }}건)</span></h2>
    <button @click="showForm = !showForm; formError = ''">{{ showForm ? '닫기' : '새 글 쓰기' }}</button>
  </div>

  <PostForm v-if="showForm" submitLabel="등록" :serverError="formError"
            @save="saveNew" @cancel="showForm = false" />

  <p v-if="error" class="error">{{ error }} <a href="#/?page=1">1페이지로</a></p>

  <table v-else-if="list.length > 0">
    <thead>
      <tr><th>번호</th><th>제목</th><th>작성자</th><th>작성일</th></tr>
    </thead>
    <tbody>
      <tr v-for="board in list" :key="board.boardNo">
        <td>{{ board.boardNo }}</td>
        <td><a :href="'#/boards/' + board.boardNo">{{ board.title }}</a></td>
        <td>{{ board.username }}</td>
        <td>{{ formatDate(board.createdAt) }}</td>
      </tr>
    </tbody>
  </table>

  <p v-else-if="totalCount === 0" class="muted">등록된 글이 없습니다.</p>
  <p v-else class="muted">이 페이지에는 글이 없습니다. <a href="#/?page=1">1페이지로</a></p>

  <div v-if="!error && totalPages > 0" class="pager">
    <button :disabled="currentPage <= 1" @click="goPage(Math.min(currentPage - 1, totalPages))">이전</button>
    <button v-for="n in pageNumbers" :key="n" :class="{ active: n === currentPage }" @click="goPage(n)">{{ n }}</button>
    <button :disabled="currentPage >= totalPages" @click="goPage(currentPage + 1)">다음</button>
  </div>
</template>
