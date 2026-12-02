<template>
  <div class="pf-grid">
    <!-- 左栏：最近管理动作，也是追责依据 -->
    <section class="widget pf-panel">
      <div class="widget-title">
        <span>最近管理动作</span>
        <small class="plain">最近 {{ logs.length }} 条</small>
      </div>

      <div v-if="!logs.length" class="pf-empty">
        <p class="pf-empty-t">还没有管理记录</p>
        <p class="pf-empty-s">审核商品、审核需求、删除评价都会记在这里</p>
      </div>

      <ul v-else class="pf-log">
        <li v-for="l in logs" :key="l.id">
          <span class="pf-log-action" :class="actionClass(l.action)">{{ l.action }}</span>
          <div class="pf-log-main">
            <b>{{ l.targetName || typeText(l.targetType) }}</b>
            <span v-if="l.reason">原因：{{ l.reason }}</span>
          </div>
          <span class="pf-log-time">{{ ago(l.createdAt) }}</span>
        </li>
      </ul>
    </section>

    <!-- 右栏：平台构成 -->
    <section class="widget pf-panel">
      <div class="widget-title">
        <span>用户构成</span>
        <small class="plain">{{ admin.totalUser }} 人</small>
      </div>

      <ul class="pf-bars">
        <li v-for="r in roles" :key="r.role">
          <div class="pf-bar-top">
            <span>{{ r.name }}</span>
            <b class="pf-mono">{{ r.count }} 人 · {{ r.percent }}%</b>
          </div>
          <div class="pf-bar-track">
            <div class="pf-bar-fill" :style="{ width: r.percent + '%' }"></div>
          </div>
        </li>
      </ul>

      <div class="pf-foot">
        <span class="pf-write-tip">待办构成：商品 {{ admin.pendingProduct }} · 需求 {{ admin.pendingDemand }} · 文章 {{ admin.pendingArticle }}</span>
        <button class="pf-link" @click="router.push('/admin')">进入管理后台 →</button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ago, roleText } from '../../utils/profile'

const props = defineProps({
  profile: { type: Object, required: true },
  // 管理员主页没有访客视角，owner 恒为 true，这里保留是为了和其他面板参数一致
  owner: { type: Boolean, default: true }
})

const router = useRouter()

const admin = computed(() => props.profile.admin || {
  pendingProduct: 0, pendingDemand: 0, pendingArticle: 0, totalUser: 0, roles: []
})
const logs = computed(() => props.profile.adminLogs || [])

const roles = computed(() => {
  const total = Number(admin.value.totalUser || 0)
  const order = ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN']
  const raw = admin.value.roles || []
  return order
    .map((role) => {
      const hit = raw.find((x) => x.role === role)
      const count = hit ? Number(hit.cnt || 0) : 0
      return {
        role,
        name: roleText(role),
        count,
        percent: total ? Math.round((count * 1000) / total) / 10 : 0
      }
    })
    .filter((r) => r.count > 0)
})

function actionClass(action) {
  if (!action) return ''
  if (action.includes('通过') || action.includes('启用')) return 'on'
  if (action.includes('驳回') || action.includes('删除') || action.includes('禁用')) return 'warn'
  return ''
}

function typeText(type) {
  if (type === 'product') return '商品'
  if (type === 'demand') return '需求'
  if (type === 'comment') return '评价'
  if (type === 'user') return '账号'
  return '记录'
}
</script>

<style scoped>
.plain {
  cursor: default;
  color: var(--ink3);
}
</style>
