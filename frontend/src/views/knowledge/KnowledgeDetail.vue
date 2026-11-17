<template>
  <div class="kb-detail">
    <div class="topbar">
      <button class="back" @click="router.push('/knowledge')">← 农业知识</button>
      <span v-if="data" class="crumb">{{ data.category }}</span>
    </div>

    <div v-if="loading" class="panel">正在打开文章…</div>

    <div v-else-if="error" class="panel empty">
      <div class="empty-mark">知</div>
      <p>{{ error }}</p>
      <button class="btn btn-ghost" @click="router.push('/knowledge')">回到知识列表</button>
    </div>

    <div v-else-if="data" class="layout">
      <div class="main">
        <article class="article">
          <span
            class="cat-chip"
            :style="{ color: metaOf(data.category).color, background: metaOf(data.category).tint }"
          >
            {{ data.category }}
          </span>

          <h1>{{ data.title }}</h1>

          <div class="meta">
            <span class="avatar" :style="{ background: metaOf(data.category).tint, color: metaOf(data.category).color }">
              {{ (data.author.name || '专').slice(0, 1) }}
            </span>
            <span class="who">
              <b @click="openAuthor">{{ data.author.name }}</b>
              <small>
                {{ roleName(data.author.role) }}
                <template v-if="data.author.location"> · {{ data.author.location }}</template>
              </small>
            </span>
            <span class="sep"></span>
            <span>{{ data.createdAt }} 发布</span>
            <span class="views">{{ data.viewCount }} 次阅读</span>
            <span v-if="commentCount > 0">{{ commentCount }} 条讨论</span>
            <span v-if="data.status !== 1" class="state">{{ data.statusText }} · 仅自己可见</span>
          </div>

          <div class="content">{{ data.content }}</div>

          <footer class="foot">
            <div class="foot-left">
              <span class="tag" :style="{ color: metaOf(data.category).color }">{{ data.category }}</span>
              <span v-if="data.updatedAt" class="upd">更新于 {{ data.updatedAt }}</span>
            </div>
            <div v-if="data.isOwner" class="owner-actions">
              <button class="btn btn-ghost btn-sm" @click="edit">编辑</button>
              <button class="btn btn-ghost btn-sm danger" @click="remove">删除</button>
            </div>
          </footer>
        </article>

        <!-- 评论区：草稿与已下架文章不开放讨论 -->
        <DiscussionPanel
          v-if="data.status === 1"
          :target-id="String(data.id)"
          :article-author-id="data.author.id || ''"
          @count="commentCount = $event"
        />
      </div>

      <aside class="side">
        <section class="widget author-card">
          <div class="ac-top">
            <span class="ac-avatar">{{ (data.author.name || '专').slice(0, 1) }}</span>
            <div class="ac-main">
              <b>{{ data.author.name }}</b>
              <small>{{ roleName(data.author.role) }}</small>
            </div>
          </div>
          <p class="ac-intro">{{ data.author.intro || '这位专家还没有填写简介' }}</p>
          <button class="ac-btn" @click="openAuthor">查看专家主页 →</button>
        </section>

        <section class="widget">
          <div class="widget-title">相关文章</div>
          <ul v-if="data.related.length" class="rel">
            <li v-for="r in data.related" :key="r.id" @click="router.push('/knowledge/' + r.id)">
              <b>{{ r.title }}</b>
              <small>{{ r.createdAt }} · {{ r.viewCount }} 次阅读</small>
            </li>
          </ul>
          <p v-else class="rail-empty">这个分类下还没有其他文章</p>
        </section>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { roleName } from '../../utils/auth'
import { toast } from '../../utils/toast'
import { getKnowledge, removeKnowledge } from '../../api/knowledge'
import DiscussionPanel from '../../components/DiscussionPanel.vue'

const route = useRoute()
const router = useRouter()

const META = {
  种植技术: { color: '#2D7A4F', tint: '#EAF3DE' },
  养殖技术: { color: '#0F6E56', tint: '#E1F5EE' },
  政策资讯: { color: '#BA7517', tint: '#FAEEDA' },
  市场行情: { color: '#534AB7', tint: '#EEEDFE' }
}

function metaOf(category) {
  return META[category] || { color: '#5F5E5A', tint: '#F1EFE8' }
}

const data = ref(null)
const loading = ref(true)
const error = ref('')
const commentCount = ref(0)

async function load() {
  loading.value = true
  error.value = ''
  data.value = null
  commentCount.value = 0
  try {
    data.value = await getKnowledge(route.params.id)
  } catch (e) {
    error.value = e.message || '文章打开失败'
  } finally {
    loading.value = false
  }
}

function openAuthor() {
  if (!data.value || !data.value.author.id) return
  router.push('/u/' + data.value.author.id)
}

function edit() {
  router.push('/knowledge/' + route.params.id + '/edit')
}

async function remove() {
  if (!data.value.isOwner) return
  if (!window.confirm('确定删除这篇文章？删除后无法恢复')) return
  try {
    await removeKnowledge(data.value.id)
    toast('文章已删除', 'success')
    router.replace('/knowledge')
  } catch (e) {
    toast(e.message || '删除失败', 'error')
  }
}

onMounted(load)
watch(() => route.params.id, load)
</script>

<style scoped>
.topbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.back {
  height: 28px;
  padding: 0 12px 0 4px;
  border: none;
  background: transparent;
  color: var(--ink2);
  font-size: 12px;
  cursor: pointer;
}

.back:hover {
  color: var(--accent);
}

.crumb {
  font-size: 11px;
  color: var(--ink3);
}

.panel {
  padding: 46px 20px;
  text-align: center;
  font-size: 12px;
  color: var(--ink3);
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.panel.empty {
  border-style: dashed;
}

.empty-mark {
  width: 46px;
  height: 46px;
  margin: 0 auto 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  background: var(--surface2);
  color: var(--ink3);
  font-size: 18px;
  font-weight: 700;
}

.panel p {
  margin-bottom: 14px;
}

.layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 286px;
  gap: 16px;
  align-items: start;
}

.main {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.article {
  padding: 28px 32px 22px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.cat-chip {
  display: inline-block;
  padding: 3px 10px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 700;
}

.article h1 {
  margin: 12px 0 14px;
  font-size: 24px;
  font-weight: 700;
  line-height: 1.45;
  letter-spacing: 0.2px;
}

.meta {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border);
  font-size: 11px;
  color: var(--ink3);
  flex-wrap: wrap;
}

.avatar {
  width: 30px;
  height: 30px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  font-size: 12px;
  font-weight: 700;
}

.who {
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.who b {
  font-size: 12.5px;
  color: var(--ink);
  cursor: pointer;
}

.who b:hover {
  color: var(--accent);
}

.who small {
  font-size: 11px;
  color: var(--ink3);
}

.sep {
  width: 1px;
  height: 22px;
  margin: 0 4px;
  background: var(--border);
}

.views {
  margin-left: auto;
}

.state {
  padding: 1px 7px;
  border-radius: 4px;
  background: #FBF0E9;
  color: var(--accent);
  font-size: 10px;
}

.content {
  padding: 20px 0 26px;
  font-size: 14px;
  line-height: 2;
  color: var(--ink);
  white-space: pre-wrap;
  word-break: break-word;
}

.foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-top: 16px;
  border-top: 1px solid var(--border);
}

.foot-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.tag {
  padding: 2px 8px;
  border-radius: 4px;
  background: var(--surface2);
  font-size: 11px;
}

.upd {
  font-size: 11px;
  color: var(--ink3);
}

.owner-actions {
  display: flex;
  gap: 8px;
}

.btn-sm {
  height: 32px;
  padding: 0 14px;
  font-size: 12px;
}

.danger:hover {
  border-color: var(--accent);
  color: var(--accent);
}

.side {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.side .widget {
  padding: 14px 16px;
}

.ac-top {
  display: flex;
  align-items: center;
  gap: 10px;
}

.ac-avatar {
  width: 38px;
  height: 38px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: var(--accent3);
  color: #fff;
  font-size: 14px;
  font-weight: 700;
}

.ac-main b {
  display: block;
  font-size: 13px;
}

.ac-main small {
  font-size: 11px;
  color: var(--ink3);
}

.ac-intro {
  margin: 10px 0 12px;
  font-size: 12px;
  line-height: 1.65;
  color: var(--ink2);
}

.ac-btn {
  width: 100%;
  height: 32px;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--ink2);
  font-size: 12px;
  cursor: pointer;
}

.ac-btn:hover {
  border-color: var(--accent);
  color: var(--accent);
}

.rel {
  list-style: none;
}

.rel li {
  padding: 8px 0;
  border-bottom: 1px dashed var(--border);
  cursor: pointer;
}

.rel li:last-child {
  border-bottom: none;
}

.rel b {
  display: block;
  font-size: 12.5px;
  font-weight: 400;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.rel li:hover b {
  color: var(--accent);
}

.rel small {
  display: block;
  margin-top: 3px;
  font-size: 11px;
  color: var(--ink3);
}

.rail-empty {
  padding: 10px 0;
  font-size: 11px;
  color: var(--ink3);
}

@media (max-width: 900px) {
  .layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .article {
    padding: 22px 18px 18px;
  }

  .article h1 {
    font-size: 20px;
  }

  .views {
    margin-left: 0;
  }
}
</style>
