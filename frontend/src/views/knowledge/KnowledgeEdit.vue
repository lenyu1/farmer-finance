<template>
  <div class="kb-edit">
    <header class="page-hd">
      <div>
        <h1 class="page-title">{{ isEdit ? '编辑文章' : '写文章' }}</h1>
        <p class="page-sub">
          发布后会出现在农业知识列表；草稿只有你自己能看到
        </p>
      </div>
      <button class="back-link" @click="goBack">← 返回</button>
    </header>

    <div v-if="loading" class="panel">正在读取文章…</div>

    <div v-else class="editor">
      <label class="field">
        <span class="label">
          标题
          <em>{{ form.title.length }}/100</em>
        </span>
        <input
          v-model="form.title"
          type="text"
          maxlength="100"
          placeholder="例如：大棚番茄秋延后栽培的三个关键期"
        />
      </label>

      <div class="field">
        <span class="label">分类</span>
        <div class="cat-picks">
          <button
            v-for="c in CATEGORIES"
            :key="c"
            class="pick"
            :class="{ on: form.category === c }"
            :style="{ '--c': metaOf(c).color, '--t': metaOf(c).tint }"
            @click="form.category = c"
          >
            {{ c }}
          </button>
        </div>
      </div>

      <label class="field">
        <span class="label">
          正文
          <em>{{ form.content.length }}/20000</em>
        </span>
        <textarea
          v-model="form.content"
          maxlength="20000"
          rows="16"
          placeholder="分点写清楚：适用条件、操作步骤、注意事项。换行会原样显示在文章里。"
        ></textarea>
      </label>

      <div class="actions">
        <span class="hint">{{ isEdit ? '保存后立即生效' : '可以先存草稿，想好了再发布' }}</span>
        <div class="btns">
          <button class="btn btn-ghost btn-sm" @click="goBack">取消</button>
          <button class="btn btn-ghost btn-sm" :disabled="saving" @click="save(0)">存草稿</button>
          <button class="btn btn-primary btn-sm" :disabled="saving" @click="save(1)">
            {{ saving ? '保存中…' : '发布' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { toast } from '../../utils/toast'
import {
  getKnowledge,
  createKnowledge,
  updateKnowledge
} from '../../api/knowledge'

const route = useRoute()
const router = useRouter()

const CATEGORIES = ['种植技术', '养殖技术', '政策资讯', '市场行情']

const META = {
  种植技术: { color: '#2D7A4F', tint: '#EAF3DE' },
  养殖技术: { color: '#0F6E56', tint: '#E1F5EE' },
  政策资讯: { color: '#BA7517', tint: '#FAEEDA' },
  市场行情: { color: '#534AB7', tint: '#EEEDFE' }
}

function metaOf(category) {
  return META[category] || { color: '#5F5E5A', tint: '#F1EFE8' }
}

const isEdit = computed(() => !!route.params.id)
const loading = ref(true)
const saving = ref(false)

const form = reactive({
  title: '',
  category: '种植技术',
  content: ''
})

async function load() {
  if (!isEdit.value) {
    loading.value = false
    return
  }
  try {
    const data = await getKnowledge(route.params.id)
    if (!data.isOwner) {
      toast('只能编辑自己发布的文章', 'warn')
      router.replace('/knowledge')
      return
    }
    form.title = data.title || ''
    form.category = CATEGORIES.includes(data.category) ? data.category : '种植技术'
    form.content = data.content || ''
  } catch (e) {
    toast(e.message || '文章读取失败', 'error')
    router.replace('/knowledge')
  } finally {
    loading.value = false
  }
}

async function save(status) {
  if (saving.value) return
  const title = form.title.trim()
  const content = form.content.trim()

  if (!title) {
    toast('请填写标题', 'warn')
    return
  }
  if (content.length < 10) {
    toast('正文至少写 10 个字', 'warn')
    return
  }

  saving.value = true
  try {
    const payload = { title, category: form.category, content, status }
    const data = isEdit.value
      ? await updateKnowledge(route.params.id, payload)
      : await createKnowledge(payload)
    toast(status === 1 ? '文章已发布' : '草稿已保存', 'success')
    router.replace('/knowledge/' + data.id)
  } catch (e) {
    toast(e.message || '保存失败', 'error')
  } finally {
    saving.value = false
  }
}

function goBack() {
  if (isEdit.value) {
    router.push('/knowledge/' + route.params.id)
  } else {
    router.push('/knowledge')
  }
}

onMounted(load)
</script>

<style scoped>
.page-hd {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.page-title {
  font-size: 20px;
  font-weight: 700;
}

.page-sub {
  margin-top: 4px;
  font-size: 12px;
  color: var(--ink3);
}

.back-link {
  border: none;
  background: none;
  color: var(--ink2);
  font-size: 12px;
  cursor: pointer;
}

.back-link:hover {
  color: var(--accent);
}

.panel {
  padding: 40px 20px;
  text-align: center;
  font-size: 12px;
  color: var(--ink3);
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.editor {
  padding: 22px 24px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.field {
  display: block;
  margin-bottom: 18px;
}

.label {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 7px;
  font-size: 12px;
  font-weight: 700;
  color: var(--ink2);
}

.label em {
  font-size: 11px;
  font-style: normal;
  font-weight: 400;
  color: var(--ink3);
}

.field input,
.field textarea {
  width: 100%;
  padding: 11px 13px;
  background: var(--bg);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  outline: none;
  font-size: 13px;
  transition: border-color 0.18s;
}

.field input {
  height: 42px;
}

.field input:focus,
.field textarea:focus {
  border-color: var(--accent);
}

.field textarea {
  line-height: 1.9;
  resize: vertical;
  min-height: 300px;
}

.cat-picks {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pick {
  height: 32px;
  padding: 0 14px;
  border: 1.5px solid var(--border);
  border-radius: 20px;
  background: transparent;
  color: var(--ink2);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.18s;
}

.pick:hover {
  border-color: var(--c);
  color: var(--c);
}

.pick.on {
  background: var(--t);
  border-color: var(--c);
  color: var(--c);
  font-weight: 700;
}

.actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-top: 16px;
  border-top: 1px solid var(--border);
}

.hint {
  font-size: 11px;
  color: var(--ink3);
}

.btns {
  display: flex;
  gap: 8px;
}

.btn-sm {
  height: 36px;
  padding: 0 18px;
  font-size: 13px;
}

@media (max-width: 620px) {
  .editor {
    padding: 16px;
  }

  .actions {
    flex-direction: column;
    align-items: stretch;
  }

  .btns {
    justify-content: flex-end;
  }
}
</style>
