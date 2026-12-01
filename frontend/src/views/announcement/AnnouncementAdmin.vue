<template>
  <div class="page">
    <div class="hd">
      <div>
        <h1 class="title">编辑公告</h1>
        <p class="sub">发布与维护平台公告，可设置置顶与显示状态</p>
      </div>
      <button class="btn btn-primary new-btn" @click="newAnnouncement">＋ 新建公告</button>
    </div>

    <div class="layout">
      <div class="list-col">
        <div v-if="loading" class="widget"><p class="empty">正在加载…</p></div>

        <div v-else-if="error" class="widget">
          <p class="empty">{{ error }}</p>
          <button class="btn retry" @click="load">重新加载</button>
        </div>

        <div v-else-if="!list.length" class="widget"><p class="empty">还没有公告，点右上角新建</p></div>

        <div v-else class="cards">
          <article
            v-for="a in list"
            :key="a.id"
            class="item"
            :class="{ top: a.isTop, editing: activeId === a.id, hidden: a.status !== 1 }"
          >
            <div class="item-hd">
              <span v-if="a.isTop" class="top-badge">置顶</span>
              <span class="item-title">{{ a.title }}</span>
            </div>

            <div class="item-actions">
              <span class="state" :class="a.status === 1 ? 'on' : 'off'">
                {{ a.status === 1 ? '显示中' : '已隐藏' }}
              </span>
              <button class="mini" @click="toggleTop(a)">{{ a.isTop ? '取消置顶' : '置顶' }}</button>
              <button class="mini" @click="toggleStatus(a)">{{ a.status === 1 ? '隐藏' : '显示' }}</button>
              <button class="mini warn" @click="remove(a)">删除</button>
              <button class="mini primary" @click="editItem(a)">编辑</button>
            </div>

            <div class="item-meta">{{ a.createdAt }} · {{ a.publisherName }}</div>
          </article>
        </div>
      </div>

      <div class="form-col">
        <div class="form-title">{{ form.id ? '编辑公告' : '新建公告' }}</div>

        <label class="field">
          <span class="label">公告标题</span>
          <input v-model="form.title" class="input" maxlength="100" placeholder="请输入公告标题" />
        </label>

        <label class="field">
          <span class="label">公告内容</span>
          <textarea
            v-model="form.content"
            class="textarea"
            maxlength="2000"
            placeholder="请输入公告内容"
          ></textarea>
        </label>

        <div class="switches">
          <label class="switch">
            <input v-model="form.isTop" type="checkbox" />
            <span>置顶显示</span>
          </label>
          <label class="switch">
            <input v-model="form.visible" type="checkbox" />
            <span>对用户可见</span>
          </label>
        </div>

        <div class="form-actions">
          <button class="btn btn-ghost cancel" @click="resetForm">取消</button>
          <button class="btn btn-primary save" :disabled="saving" @click="save">
            {{ saving ? '保存中…' : (form.id ? '保存' : '发布') }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import {
  listAllAnnouncements,
  createAnnouncement,
  updateAnnouncement,
  deleteAnnouncement
} from '../../api/announcement'
import { toast } from '../../utils/toast'

const list = ref([])
const loading = ref(true)
const error = ref('')
const saving = ref(false)
const activeId = ref('')

const form = reactive({ id: '', title: '', content: '', isTop: false, visible: true })

async function load() {
  loading.value = true
  error.value = ''
  try {
    list.value = await listAllAnnouncements()
  } catch (e) {
    error.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.id = ''
  form.title = ''
  form.content = ''
  form.isTop = false
  form.visible = true
  activeId.value = ''
}

function newAnnouncement() {
  resetForm()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function editItem(a) {
  form.id = a.id
  form.title = a.title
  form.content = a.content
  form.isTop = !!a.isTop
  form.visible = a.status === 1
  activeId.value = a.id
}

function payload() {
  return {
    title: form.title.trim(),
    content: form.content.trim(),
    isTop: form.isTop,
    status: form.visible ? 1 : 0
  }
}

async function save() {
  if (!form.title.trim()) return toast('请填写公告标题', 'warn')
  if (!form.content.trim()) return toast('请填写公告内容', 'warn')

  saving.value = true
  try {
    if (form.id) {
      await updateAnnouncement(form.id, payload())
      toast('已保存', 'success')
    } else {
      await createAnnouncement(payload())
      toast('已发布', 'success')
    }
    await load()
    resetForm()
  } catch (e) {
    toast(e.message || '保存失败', 'warn')
  } finally {
    saving.value = false
  }
}

async function toggleTop(a) {
  try {
    await updateAnnouncement(a.id, {
      title: a.title,
      content: a.content,
      isTop: !a.isTop,
      status: a.status
    })
    await load()
  } catch (e) {
    toast(e.message || '操作失败', 'warn')
  }
}

async function toggleStatus(a) {
  try {
    await updateAnnouncement(a.id, {
      title: a.title,
      content: a.content,
      isTop: a.isTop,
      status: a.status === 1 ? 0 : 1
    })
    await load()
  } catch (e) {
    toast(e.message || '操作失败', 'warn')
  }
}

async function remove(a) {
  if (!window.confirm('确定删除公告「' + a.title + '」？删除后不可恢复')) return
  try {
    await deleteAnnouncement(a.id)
    toast('已删除', 'success')
    if (activeId.value === a.id) resetForm()
    await load()
  } catch (e) {
    toast(e.message || '删除失败', 'warn')
  }
}

onMounted(load)
</script>

<style scoped>
.page {
  padding-top: 22px;
}

.hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.title {
  font-size: 22px;
  font-weight: 700;
}

.sub {
  margin-top: 6px;
  font-size: 13px;
  color: var(--ink3);
}

.new-btn {
  height: 40px;
}

.layout {
  display: flex;
  gap: 18px;
  align-items: flex-start;
}

.list-col {
  flex: 1;
  min-width: 0;
}

.cards {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.item {
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  padding: 14px 16px;
}

.item.top {
  border-left: 3px solid var(--accent);
}

.item.editing {
  border-color: var(--accent);
}

.item.hidden {
  opacity: 0.72;
}

.item-hd {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.top-badge {
  flex-shrink: 0;
  padding: 1px 7px;
  border-radius: 4px;
  background: var(--accent);
  color: #fff;
  font-size: 11px;
}

.item-title {
  font-size: 14px;
  font-weight: 700;
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 8px;
}

.state {
  padding: 1px 8px;
  border-radius: 6px;
  font-size: 11px;
}

.state.on {
  background: #EAF3DE;
  color: #3B6D11;
}

.state.off {
  background: var(--surface2);
  color: var(--ink3);
}

.mini {
  padding: 4px 10px;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: transparent;
  color: var(--ink2);
  font-size: 12px;
  cursor: pointer;
  transition: border-color 0.15s, color 0.15s;
}

.mini:hover {
  border-color: var(--accent);
  color: var(--accent);
}

.mini.primary {
  border-color: var(--accent);
  color: var(--accent);
}

.mini.warn {
  color: #A32D2D;
}

.mini.warn:hover {
  border-color: #A32D2D;
  color: #A32D2D;
}

.item-meta {
  font-size: 12px;
  color: var(--ink3);
}

.form-col {
  width: 360px;
  flex-shrink: 0;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  padding: 18px;
  position: sticky;
  top: 76px;
}

.form-title {
  font-size: 14px;
  font-weight: 700;
  margin-bottom: 16px;
}

.field {
  display: block;
  margin-bottom: 14px;
}

.label {
  display: block;
  margin-bottom: 6px;
  font-size: 12px;
  color: var(--ink3);
}

.input,
.textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  background: #fff;
  padding: 9px 12px;
  font-size: 13px;
  color: var(--ink);
}

.input:focus,
.textarea:focus {
  outline: none;
  border-color: var(--accent);
}

.textarea {
  min-height: 150px;
  line-height: 1.7;
  resize: vertical;
}

.switches {
  display: flex;
  gap: 18px;
  margin-bottom: 18px;
}

.switch {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--ink2);
  cursor: pointer;
}

.switch input {
  accent-color: var(--accent);
  width: 15px;
  height: 15px;
}

.form-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
}

.cancel {
  height: 40px;
}

.save {
  height: 40px;
  min-width: 96px;
}

.retry {
  display: block;
  margin: 12px auto 0;
  height: 36px;
  padding: 0 18px;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--ink2);
  cursor: pointer;
}

@media (max-width: 860px) {
  .layout {
    flex-direction: column;
  }

  .form-col {
    width: 100%;
    position: static;
  }
}
</style>
