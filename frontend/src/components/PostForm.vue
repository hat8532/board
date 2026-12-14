<script setup>
import { ref } from 'vue'

defineProps(['submitLabel', 'serverError'])      // 버튼 글자, 서버가 돌려준 오류 문구
const emit = defineEmits(['save', 'cancel'])     // 부모에게 알리는 신호: 저장 / 취소

const title = ref('')
const username = ref('')
const content = ref('')
const errors = ref({})                           // 입력칸별 오류 문구

// 등록 버튼: 앞뒤 공백을 지우고 길이를 검사한 뒤, 통과하면 부모에게 값을 넘긴다
function submit() {
  const t = title.value.trim()
  const u = username.value.trim()
  const c = content.value.trim()

  const e = {}
  if (t.length < 1 || t.length > 100) e.title = '제목은 1~100자로 입력해 주세요. (공백만 입력할 수 없습니다)'
  if (u.length < 1 || u.length > 30) e.username = '작성자는 1~30자로 입력해 주세요. (공백만 입력할 수 없습니다)'
  if (c.length < 1 || c.length > 5000) e.content = '내용은 1~5000자로 입력해 주세요. (공백만 입력할 수 없습니다)'
  errors.value = e

  if (Object.keys(e).length > 0) return          // 틀린 게 있으면 서버로 보내지 않는다
  emit('save', { title: t, username: u, content: c })
}
</script>

<template>
  <form class="form" @submit.prevent="submit">
    <p v-if="serverError" class="error">{{ serverError }}</p>

    <label>제목</label>
    <input v-model="title" />
    <p v-if="errors.title" class="error">{{ errors.title }}</p>

    <label>작성자</label>
    <input v-model="username" />
    <p v-if="errors.username" class="error">{{ errors.username }}</p>

    <label>내용</label>
    <textarea v-model="content" rows="4"></textarea>
    <p v-if="errors.content" class="error">{{ errors.content }}</p>

    <div class="actions">
      <button type="submit">{{ submitLabel }}</button>
      <button type="button" class="secondary" @click="emit('cancel')">취소</button>
    </div>
  </form>
</template>
