<template>
  <section class="widget pf-panel">
    <div class="widget-title">
      <span>{{ title }}</span>
      <small class="plain">{{ review.count || 0 }} 条</small>
    </div>

    <!-- 评分头 -->
    <div v-if="review.count" class="pf-score">
      <b class="pf-mono">{{ Number(review.avgScore || 0).toFixed(1) }}</b>
      <div>
        <div class="pf-stars">
          <span
            v-for="n in 5"
            :key="n"
            class="pf-star"
            :class="{ on: n <= Math.round(Number(review.avgScore || 0)) }"
          >★</span>
        </div>
        <small>满分 5 分 · 共 {{ review.count }} 条</small>
      </div>
    </div>

    <!-- 写评价：只有农户看投资方 / 资金方 / 专家时出现 -->
    <div v-if="showWriteBox" class="pf-write">
      <textarea
        v-model="content"
        maxlength="200"
        rows="2"
        :placeholder="canWrite ? '说说你和 TA 合作的实际感受，比如结款快不快、验收压不压价' : (ability.reason || '暂时不能评价')"
        :disabled="!canWrite"
      ></textarea>
      <div class="pf-write-foot">
        <div class="pf-write-score">
          <span class="pf-write-tip">评分</span>
          <i
            v-for="n in 5"
            :key="n"
            :class="{ on: n <= score }"
            @click="canWrite && (score = n)"
          >★</i>
        </div>
        <div class="pf-write-right">
          <span v-if="canWrite" class="pf-write-tip">今日还可评论 {{ ability.remaining }} 条</span>
          <span v-else class="pf-write-tip">{{ ability.reason }}</span>
          <button class="pf-btn solid" :disabled="!canWrite || submitting" @click="submit">
            {{ submitting ? '发布中…' : '发布' }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="!review.count" class="pf-empty">
      <p class="pf-empty-t">{{ emptyText }}</p>
      <p class="pf-empty-s">{{ emptySub }}</p>
    </div>

    <ul v-else class="pf-reviews">
      <li v-for="r in review.items" :key="r.id" class="pf-review">
        <div class="pf-rv-top">
          <span class="pf-rv-name" @click="goUser(r)">{{ r.userName }}</span>
          <span class="pf-rv-role">{{ roleText(r.userRole) }}</span>
          <span v-if="r.score" class="pf-rv-score pf-mono">{{ r.score }} 分</span>
          <span class="pf-rv-time">{{ ago(r.createdAt) }}</span>
          <button v-if="canDelete" class="pf-rv-del" @click="remove(r)">删除</button>
        </div>
        <p class="pf-rv-text">{{ r.content }}</p>
        <div
          v-if="r.productId"
          class="pf-rv-goods"
          @click="router.push('/product/' + r.productId)"
        >
          {{ r.productName }} ›
        </div>
      </li>
    </ul>
  </section>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getUser } from '../../utils/auth'
import { roleText, ago } from '../../utils/profile'
import { writeComment, deleteComment } from '../../api/user'
import { toast } from '../../utils/toast'

const props = defineProps({
  review: { type: Object, default: () => ({ avgScore: 0, count: 0, items: [] }) },
  targetId: { type: String, default: '' },
  ability: { type: Object, default: () => ({ canWrite: false, remaining: 0, limit: 2, reason: '' }) },
  /** 这个角色的主页是否开放写评价（农户主页按成交订单评价，不开放） */
  writable: { type: Boolean, default: false },
  title: { type: String, default: '农户评价' },
  emptyText: { type: String, default: '还没有收到评价' },
  emptySub: { type: String, default: '合作过的农户可以在主页留下评价' }
})

const emit = defineEmits(['refresh'])
const router = useRouter()

const content = ref('')
const score = ref(5)
const submitting = ref(false)

const me = getUser()
const isFarmer = !!(me && me.role === 'FARMER')
const isAdmin = !!(me && me.role === 'ADMIN')

/** 只有农户本人写评价时才显示输入框，管理员和其他角色不显示 */
const showWriteBox = computed(() => props.writable && isFarmer)
const canWrite = computed(() => showWriteBox.value && props.ability.canWrite)
const canDelete = computed(() => isAdmin)

function goUser(r) {
  if (!r || !r.userId || r.userRole === 'ADMIN') return
  router.push('/u/' + r.userId)
}

async function submit() {
  const text = content.value.trim()
  if (!text) {
    toast('请先写点内容', 'warn')
    return
  }

  submitting.value = true
  try {
    await writeComment(props.targetId, { content: text, score: score.value })
    content.value = ''
    score.value = 5
    toast('评价已发布', 'success')
    emit('refresh')
  } catch (e) {
    toast(e.message || '发布失败，请稍后再试', 'warn')
  } finally {
    submitting.value = false
  }
}

async function remove(r) {
  if (!window.confirm('删除这条评价？删除后访客将看不到，评分和条数会重新计算。')) return
  try {
    await deleteComment(r.id)
    toast('评价已删除', 'success')
    emit('refresh')
  } catch (e) {
    toast(e.message || '删除失败，请稍后再试', 'warn')
  }
}
</script>

<style scoped>
.plain {
  cursor: default;
  color: var(--ink3);
}
</style>
