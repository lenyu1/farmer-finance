<template>
  <section class="widget pf-panel">
    <div class="widget-title">
      <span>本周待办</span>
      <small class="plain">共 {{ total }} 项</small>
    </div>

    <ul v-if="items.length" class="pf-todo">
      <li v-for="t in items" :key="t.label">
        <div class="pf-todo-main">
          <b>{{ t.label }}</b>
          <span v-if="t.hint">{{ t.hint }}</span>
        </div>
        <div class="pf-todo-num" :class="{ zero: !t.count }">{{ t.count }}</div>
      </li>
    </ul>

    <p v-else class="pf-empty-s">暂时没有待处理事项</p>
  </section>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  items: { type: Array, default: () => [] }
})

const total = computed(() => props.items.reduce((sum, t) => sum + Number(t.count || 0), 0))
</script>

<style scoped>
.plain {
  cursor: default;
  color: var(--ink3);
}
</style>
