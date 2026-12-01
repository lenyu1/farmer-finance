<template>
  <header class="admin-head">
    <div class="admin-head-text">
      <h1 class="admin-title">管理后台</h1>
      <p class="admin-sub">审核农户发布的货源，管理平台注册用户</p>
    </div>

    <div class="admin-right">
      <div class="admin-tabs">
        <button
          class="tab"
          :class="{ active: active === 'product' }"
          @click="go('/admin/products')"
        >
          商品审核
          <span v-if="pending > 0" class="tab-badge">{{ pending }}</span>
        </button>
        <button
          class="tab"
          :class="{ active: active === 'demand' }"
          @click="go('/admin/demands')"
        >
          需求审核
          <span v-if="pendingDemand > 0" class="tab-badge">{{ pendingDemand }}</span>
        </button>
        <button
          class="tab"
          :class="{ active: active === 'user' }"
          @click="go('/admin/users')"
        >
          用户管理
        </button>
      </div>
      <button class="edit-btn" @click="go('/admin/announcements')">编辑公告</button>
    </div>
  </header>
</template>

<script setup>
import { useRouter } from 'vue-router'

defineProps({
  active: { type: String, default: 'product' },
  pending: { type: Number, default: 0 },
  pendingDemand: { type: Number, default: 0 }
})

const router = useRouter()

function go(path) {
  router.push(path)
}
</script>

<style scoped>
.admin-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
  padding: 30px 0 20px;
}

.admin-title {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.admin-sub {
  margin-top: 6px;
  font-size: 13px;
  color: var(--ink3);
}

.admin-tabs {
  display: flex;
  gap: 4px;
  padding: 3px;
  background: var(--surface2);
  border-radius: 22px;
}

.admin-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.edit-btn {
  height: 34px;
  padding: 0 15px;
  border: 1.5px solid var(--accent);
  border-radius: 17px;
  background: transparent;
  color: var(--accent);
  font-size: 13px;
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
}

.edit-btn:hover {
  background: var(--accent);
  color: #fff;
}

.tab {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 7px 16px;
  border: none;
  border-radius: 18px;
  background: transparent;
  color: var(--ink2);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.15s;
}

.tab:hover {
  color: var(--ink);
}

.tab.active {
  background: var(--surface);
  color: var(--ink);
  font-weight: 700;
  box-shadow: 0 1px 3px rgba(26, 23, 18, 0.1);
}

.tab-badge {
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  border-radius: 8px;
  background: var(--accent);
  color: #fff;
  font-size: 11px;
  font-weight: 400;
  line-height: 16px;
  text-align: center;
}

@media (max-width: 720px) {
  .admin-head {
    align-items: flex-start;
    flex-direction: column;
    gap: 14px;
  }
}
</style>
