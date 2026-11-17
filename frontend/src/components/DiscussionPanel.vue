<template>
  <section class="discuss">
    <header class="dc-hd">
      <h2 class="dc-title">
        讨论
        <span v-if="total" class="dc-count">{{ total }}</span>
      </h2>
      <span class="dc-sub">对文章有疑问，或想补充自己的经验，都可以写在这里</span>
    </header>

    <!-- 发表讨论：知识区不打分，登录即可参与 -->
    <div v-if="logged" class="dc-form">
      <textarea
        v-model="content"
        class="dc-input"
        rows="3"
        :maxlength="MAX"
        placeholder="写下你的看法、疑问或补充…（Ctrl + Enter 快速发布）"
        @keydown.ctrl.enter.prevent="submit"
      ></textarea>
      <div class="dc-form-foot">
        <span class="dc-note">评论发布后对所有人可见，请文明交流</span>
        <span class="dc-counter" :class="{ full: content.length >= MAX }">
          {{ content.length }}/{{ MAX }}
        </span>
        <button class="btn btn-primary dc-submit" :disabled="submitting || !content.trim()" @click="submit">
          {{ submitting ? '发布中…' : '发布评论' }}
        </button>
      </div>
    </div>

    <div v-else class="dc-login">
      <span>登录后即可参与讨论</span>
      <button class="dc-login-btn" @click="goLogin">去登录</button>
    </div>

    <div v-if="loading" class="dc-hint">正在加载讨论…</div>
    <div v-else-if="error" class="dc-hint">
      {{ error }}
      <button class="dc-retry" @click="loadFirst">重试</button>
    </div>
    <div v-else-if="!list.length" class="dc-empty">
      <span class="dc-empty-mark">评</span>
      <p>还没有人留言，来说说你的看法</p>
    </div>

    <ul v-else class="dc-list">
      <li v-for="c in list" :key="c.id" class="dc-item">
        <span class="dc-avatar" :class="{ author: c.userId === articleAuthorId }">
          {{ (c.userName || '匿').slice(0, 1) }}
        </span>
        <div class="dc-main">
          <div class="dc-row">
            <span
              class="dc-name"
              :class="{ linkable: c.userId && c.userRole !== 'ADMIN' }"
              @click="goProfile(c)"
            >{{ c.userName }}</span>
            <span class="dc-role">{{ roleName(c.userRole) }}</span>
            <span v-if="c.userId === articleAuthorId" class="dc-author">作者</span>
            <span class="dc-time">{{ c.time }}</span>
            <button
              v-if="canDelete(c)"
              class="dc-del"
              :disabled="removingId === c.id"
              @click="remove(c)"
            >{{ c.mine ? '删除' : '移除' }}</button>
          </div>
          <p class="dc-text">{{ c.content }}</p>
        </div>
      </li>
    </ul>

    <button v-if="hasMore" class="dc-more" :disabled="loadingMore" @click="loadMore">
      {{ loadingMore ? '加载中…' : '查看更多讨论' }}
    </button>
  </section>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { addComment, listComments, removeComment } from '../api/comment'
import { getUser, isLogin, roleName } from '../utils/auth'
import { toast } from '../utils/toast'

const props = defineProps({
  targetId: { type: String, required: true },
  /** 文章作者的用户 ID：作者本人可清理自己文章下的讨论 */
  articleAuthorId: { type: String, default: '' }
})

const emit = defineEmits(['count'])

const router = useRouter()

const MAX = 500
const PAGE_SIZE = 10

const list = ref([])
const total = ref(0)
const page = ref(1)
const hasMore = ref(false)

const loading = ref(true)
const loadingMore = ref(false)
const error = ref('')

const content = ref('')
const submitting = ref(false)
const removingId = ref('')

const logged = ref(isLogin())

const me = getUser()
const myId = me && me.id ? me.id : ''

function canDelete(c) {
  if (!c) return false
  if (c.mine) return true
  return !!props.articleAuthorId && props.articleAuthorId === myId
}

async function loadFirst() {
  loading.value = true
  error.value = ''
  try {
    const data = await listComments('KNOWLEDGE', props.targetId, { page: 1, size: PAGE_SIZE })
    list.value = data.list || []
    total.value = data.total || 0
    hasMore.value = !!data.hasMore
    page.value = 1
    emit('count', total.value)
  } catch (e) {
    error.value = e.message || '讨论加载失败'
  } finally {
    loading.value = false
  }
}

async function loadMore() {
  if (loadingMore.value) return
  loadingMore.value = true
  try {
    const next = page.value + 1
    const data = await listComments('KNOWLEDGE', props.targetId, { page: next, size: PAGE_SIZE })
    list.value = list.value.concat(data.list || [])
    total.value = data.total || 0
    hasMore.value = !!data.hasMore
    page.value = next
    emit('count', total.value)
  } catch (e) {
    toast(e.message || '加载失败', 'error')
  } finally {
    loadingMore.value = false
  }
}

async function submit() {
  if (submitting.value) return
  if (!logged.value) {
    goLogin()
    return
  }
  const text = content.value.trim()
  if (!text) {
    toast('请先写点内容', 'warn')
    return
  }
  submitting.value = true
  try {
    await addComment({
      targetType: 'KNOWLEDGE',
      targetId: props.targetId,
      content: text
    })
    content.value = ''
    toast('评论已发布', 'success')
    await loadFirst()
  } catch (e) {
    toast(e.message || '发布失败', 'error')
  } finally {
    submitting.value = false
  }
}

async function remove(c) {
  if (!c || removingId.value) return
  const msg = c.mine
    ? '确定删除这条评论？'
    : '确定移除这条评论？移除后作者与读者都看不到，且无法恢复'
  if (!window.confirm(msg)) return
  removingId.value = c.id
  try {
    await removeComment(c.id)
    toast(c.mine ? '评论已删除' : '评论已移除', 'success')
    await loadFirst()
  } catch (e) {
    toast(e.message || '删除失败', 'error')
  } finally {
    removingId.value = ''
  }
}

/** 评论人昵称可点进个人主页；管理员不生成入口 */
function goProfile(c) {
  if (!c || !c.userId) return
  if (c.userRole === 'ADMIN') return
  router.push('/u/' + c.userId)
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: `/knowledge/${props.targetId}` } })
}

watch(
  () => props.targetId,
  (val) => {
    if (val) {
      logged.value = isLogin()
      loadFirst()
    }
  }
)

onMounted(loadFirst)
</script>

<style scoped>
.discuss {
  margin-top: 16px;
  padding: 22px 32px 20px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.dc-hd {
  display: flex;
  align-items: baseline;
  gap: 10px;
  flex-wrap: wrap;
}

.dc-title {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 15px;
  font-weight: 700;
}

.dc-count {
  padding: 1px 8px;
  border-radius: 10px;
  background: var(--surface2);
  font-size: 11px;
  font-weight: 400;
  color: var(--ink3);
}

.dc-sub {
  font-size: 11.5px;
  color: var(--ink3);
}

/* 输入区 */
.dc-form {
  margin-top: 12px;
}

.dc-input {
  width: 100%;
  min-height: 82px;
  padding: 10px 12px;
  font-family: inherit;
  font-size: 13px;
  line-height: 1.8;
  color: var(--ink);
  background: var(--surface2);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  resize: vertical;
  outline: none;
  transition: border-color 0.16s, background 0.16s;
}

.dc-input:focus {
  background: var(--surface);
  border-color: var(--accent2);
}

.dc-form-foot {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 10px;
}

.dc-note {
  font-size: 11px;
  color: var(--ink3);
}

.dc-counter {
  margin-left: auto;
  font-size: 11px;
  color: var(--ink3);
}

.dc-counter.full {
  color: var(--accent);
}

.dc-submit {
  min-width: 104px;
  height: 34px;
  font-size: 12.5px;
}

.dc-login {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 12px;
  padding: 12px 14px;
  background: var(--surface2);
  border-radius: var(--radius-sm);
  font-size: 12px;
  color: var(--ink3);
}

.dc-login-btn {
  height: 28px;
  padding: 0 14px;
  border: none;
  border-radius: var(--radius-sm);
  background: var(--accent);
  color: #fff;
  font-size: 12px;
  cursor: pointer;
}

/* 列表 */
.dc-hint {
  padding: 24px 0 8px;
  font-size: 12px;
  color: var(--ink3);
  text-align: center;
}

.dc-retry {
  margin-left: 8px;
  font-size: 12px;
  color: var(--accent);
  background: none;
  border: none;
  cursor: pointer;
}

.dc-empty {
  padding: 26px 0 8px;
  text-align: center;
}

.dc-empty-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  margin: 0 auto 8px;
  border-radius: 12px;
  background: var(--surface2);
  color: var(--ink3);
  font-size: 16px;
  font-weight: 700;
}

.dc-empty p {
  font-size: 12px;
  color: var(--ink3);
}

.dc-list {
  list-style: none;
  margin-top: 4px;
}

.dc-item {
  display: flex;
  gap: 12px;
  padding: 16px 0;
  border-top: 1px dashed var(--border);
}

.dc-list .dc-item:first-child {
  margin-top: 8px;
}

.dc-avatar {
  flex: none;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: #E3F0E4;
  color: var(--accent3);
  font-size: 12.5px;
  font-weight: 700;
}

.dc-avatar.author {
  background: var(--accent);
  color: #fff;
}

.dc-main {
  min-width: 0;
  flex: 1;
}

.dc-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.dc-name {
  font-size: 13px;
  font-weight: 700;
}

.dc-name.linkable {
  cursor: pointer;
}

.dc-name.linkable:hover {
  color: var(--accent);
}

.dc-role {
  padding: 1px 6px;
  border-radius: 3px;
  background: #EAF3EC;
  font-size: 10px;
  color: var(--accent3);
}

.dc-author {
  padding: 1px 6px;
  border-radius: 3px;
  background: #FBF0E9;
  font-size: 10px;
  color: var(--accent);
}

.dc-time {
  font-size: 11px;
  color: #A9A191;
}

.dc-del {
  margin-left: auto;
  padding: 0;
  border: none;
  background: none;
  font-size: 11px;
  color: var(--ink3);
  cursor: pointer;
  white-space: nowrap;
}

.dc-del:hover:not(:disabled) {
  color: var(--accent);
}

.dc-del:disabled {
  opacity: 0.5;
  cursor: default;
}

.dc-text {
  margin-top: 5px;
  font-size: 13px;
  line-height: 1.85;
  color: var(--ink2);
  white-space: pre-wrap;
  word-break: break-word;
}

.dc-more {
  display: block;
  width: 100%;
  margin-top: 8px;
  padding: 9px 0;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--surface2);
  font-size: 12px;
  color: var(--ink2);
  cursor: pointer;
}

.dc-more:hover:not(:disabled) {
  color: var(--accent);
  border-color: #E4D6C2;
}

@media (max-width: 900px) {
  .discuss {
    padding: 18px 16px 16px;
  }

  .dc-note {
    display: none;
  }

  .dc-counter {
    margin-left: 0;
  }

  .dc-form-foot {
    justify-content: flex-end;
  }
}
</style>
