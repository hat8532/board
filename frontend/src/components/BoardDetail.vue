<script setup>
import { ref, onMounted } from 'vue'
import { api, formatDate } from '../api.js'
import PostForm from './PostForm.vue'

const props = defineProps(['boardNo'])   // 부모(App.vue)가 넘겨 준 글 번호

const board = ref(null)                  // 글 한 건
const tree = ref([])                     // 이 글과 모든 답글 (depth 포함, 서버가 정렬해서 준다)
const error = ref('')                    // 오류 안내 문구
const replyTo = ref(null)                // 답글 폼을 열어 둔 글 번호 (없으면 null)
const formError = ref('')                // 서버가 돌려준 등록 오류 문구

// 글 한 건과 하위 목록을 서버에서 받아 온다
async function load() {
  try {
    board.value = await api.detail(props.boardNo)
    tree.value = await api.tree(props.boardNo)
  } catch (e) {
    error.value = e.message               // 없는 글이면 "없는 글입니다. (번호: n)"
  }
}
onMounted(load)

function openReply(no) {
  replyTo.value = no
  formError.value = ''
}

// 답글 등록: 등록 뒤 목록을 다시 받아서 화면에 바로 보여 준다
async function saveReply(data) {
  formError.value = ''
  try {
    await api.createReply(replyTo.value, data)
    replyTo.value = null
    await load()
  } catch (e) {
    formError.value = e.message
  }
}
</script>

<template>
  <a href="#/">← 목록</a>
  <p v-if="error" class="error">{{ error }}</p>

  <div v-if="board">
    <h2>{{ board.title }}</h2>
    <p class="muted">
      번호 {{ board.boardNo }} · 작성자 {{ board.username }} · {{ formatDate(board.createdAt) }} ·
      {{ board.parentNo ? '답글 (부모 #' + board.parentNo + ')' : '원문' }}
    </p>
    <div class="content">{{ board.content }}</div>

    <h3>이 글과 답글 <span class="muted">({{ tree.length }}건)</span></h3>
    <ul class="tree">
      <!-- 깊이(depth)만큼 왼쪽 여백을 줘서 계층을 보여 준다 (너무 깊어도 화면이 깨지지 않게 20단계까지만) -->
      <li v-for="item in tree" :key="item.boardNo"
          :style="{ marginLeft: Math.min(item.depth, 20) * 24 + 'px' }">
        <div class="row">
          <a :href="'#/boards/' + item.boardNo">{{ item.title }}</a>
          <span v-if="item.boardNo === board.boardNo" class="badge">현재 글</span>
          <span class="muted">{{ item.username }} · {{ formatDate(item.createdAt) }} · #{{ item.boardNo }} · 깊이 {{ item.depth }}</span>
          <button class="small" @click="openReply(item.boardNo)">답글</button>
        </div>
        <PostForm v-if="replyTo === item.boardNo" submitLabel="답글 등록" :serverError="formError"
                  @save="saveReply" @cancel="replyTo = null" />
      </li>
    </ul>
  </div>
</template>
