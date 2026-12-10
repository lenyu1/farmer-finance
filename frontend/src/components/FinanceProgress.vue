<template>
  <div class="fp">
    <div class="fp-track">
      <span class="fp-rail"></span>
      <span class="fp-fill" :style="{ width: fillWidth }" :class="{ danger: overdue && status === 3 }"></span>
      <div class="fp-dots">
        <span
          v-for="i in 5"
          :key="i"
          class="fp-dot"
          :class="{
            on: i <= active,
            danger: overdue && status === 3 && i === 4,
            done: status === 4 && i === 5
          }"
        ></span>
      </div>
    </div>
    <div class="fp-labels">
      <span
        v-for="(label, i) in labels"
        :key="i"
        class="fp-label"
        :class="{
          on: i + 1 <= active,
          danger: overdue && status === 3 && i === 3,
          done: status === 4 && i === 4
        }"
      >{{ label }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

/**
 * 融资还款进度条：提交 → 审核 → 放款 → 还款 → 结清
 *
 * - auditStatus 0/1 审核中：点亮到「审核」
 * - auditStatus 2 驳回：全部置灰
 * - auditStatus 3 已放款：点亮到「还款」，逾期时该节点标红并显示「已逾期」
 * - auditStatus 4 已还清：全部点亮，末节点转绿
 */
const props = defineProps({
  status: { type: Number, default: 0 },
  overdue: { type: Boolean, default: false },
  overdueDays: { type: Number, default: 0 }
})

const active = computed(() => {
  const s = Number(props.status)
  if (s === 2) return 0
  if (s === 4) return 5
  if (s === 3) return 4
  return 2
})

const fillWidth = computed(() => Math.max(0, (active.value - 1) * 20) + '%')

const labels = computed(() => {
  const fourth = props.overdue && props.status === 3 ? '已逾期' : '还款'
  return ['提交', '审核', '放款', fourth, props.status === 4 ? '已还清' : '结清']
})
</script>

<style scoped>
.fp {
  width: 100%;
}
.fp-track {
  position: relative;
  height: 10px;
}
.fp-rail,
.fp-fill {
  position: absolute;
  top: 4px;
  height: 2px;
  border-radius: 1px;
}
.fp-rail {
  left: 10%;
  width: 80%;
  background: var(--border);
}
.fp-fill {
  left: 10%;
  background: var(--accent);
}
.fp-fill.danger {
  background: #E24B4A;
}
.fp-dots {
  position: relative;
  display: grid;
  grid-template-columns: repeat(5, 1fr);
}
.fp-dot {
  justify-self: center;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--surface);
  border: 1px solid var(--border);
}
.fp-dot.on {
  background: var(--accent);
  border-color: var(--accent);
}
.fp-dot.danger {
  background: #E24B4A;
  border-color: #E24B4A;
}
.fp-dot.done {
  background: #639922;
  border-color: #639922;
}
.fp-labels {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  margin-top: 5px;
  font-size: 11px;
  color: var(--ink3);
  text-align: center;
}
.fp-label.danger {
  color: #A32D2D;
}
.fp-label.done {
  color: #3B6D11;
}
</style>
