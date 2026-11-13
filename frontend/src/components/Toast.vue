<template>
  <div class="toast-wrap">
    <transition-group name="toast">
      <div v-for="item in toastState.list" :key="item.id" class="toast-item" :class="'toast-' + item.type">
        {{ item.message }}
      </div>
    </transition-group>
  </div>
</template>

<script setup>
import { toastState } from '../utils/toast'
</script>

<style scoped>
.toast-wrap {
  position: fixed;
  top: 72px;
  right: 24px;
  z-index: 999;
  display: flex;
  flex-direction: column;
  gap: 8px;
  pointer-events: none;
}

.toast-item {
  min-width: 180px;
  max-width: 320px;
  padding: 11px 16px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-left: 3px solid var(--accent);
  border-radius: var(--radius-sm);
  box-shadow: var(--shadow-lg);
  font-size: 13px;
  color: var(--ink);
  line-height: 1.5;
}

.toast-warn {
  border-left-color: var(--accent2);
}

.toast-error {
  border-left-color: #A32D2D;
}

.toast-success {
  border-left-color: var(--accent3);
}

.toast-enter-active,
.toast-leave-active {
  transition: all 0.22s ease;
}

.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateX(16px);
}
</style>
