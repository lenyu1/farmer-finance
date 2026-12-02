<template>
  <div v-if="owner" class="pf-grid">
    <!-- 左栏：待审队列，等得最久的排最前 -->
    <section class="widget pf-panel">
      <div class="widget-title">
        <span>待审融资申请</span>
        <small class="plain">按等待时长排序</small>
      </div>

      <p class="pf-note">等得越久越该先处理：农户等不到结果，通常已经去找别家了。</p>

      <div v-if="!queue.length" class="pf-empty">
        <p class="pf-empty-t">没有待审的融资申请</p>
        <p class="pf-empty-s">农户提交申请后会出现在这里</p>
      </div>

      <ul v-else class="pf-list">
        <li
          v-for="a in queue"
          :key="a.id"
          class="pf-row"
          @click="router.push('/finance/audit')"
        >
          <div class="pf-row-main">
            <div class="pf-row-t">
              {{ a.userName }}
              <span v-if="a.userLocation" class="pf-queue-loc">· {{ a.userLocation }}</span>
            </div>
            <div class="pf-row-s">{{ a.purpose }}</div>
          </div>
          <div class="pf-row-side">
            <b class="accent">{{ amountText(a.amount) }}</b>
            {{ a.termMonths }} 个月 · {{ a.repayType }}
          </div>
          <div class="pf-row-side date">
            <span class="pf-queue-wait" :class="{ calm: a.waitDays < 3 }">
              等了 {{ a.waitDays }} 天
            </span>
          </div>
        </li>
      </ul>

      <div class="pf-foot">
        <span class="pf-write-tip">审批通过后还需放款，款项直接进申请人钱包</span>
        <button class="pf-link" @click="router.push('/finance/audit')">进入审核工作台 →</button>
      </div>
    </section>

    <div class="pf-col">
      <TodoBlock :items="profile.todo || []" />
      <ReviewBlock
        :review="profile.review"
        :writable="false"
        title="农户评价"
        empty-text="还没有收到评价"
        empty-sub="放过款的农户可以在主页留下评价"
        @refresh="$emit('refresh')"
      />
    </div>
  </div>

  <!-- 访客视角：不展示待审与放款明细，只留公开数据与评价 -->
  <div v-else class="pf-grid single">
    <ReviewBlock
      :review="profile.review"
      :target-id="profile.id"
      :ability="profile.commentAbility || {}"
      :writable="true"
      title="农户评价"
      empty-text="还没有收到评价"
      empty-sub="办过贷款的农户可以在主页留下评价"
      @refresh="$emit('refresh')"
    />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import TodoBlock from './TodoBlock.vue'
import ReviewBlock from './ReviewBlock.vue'

const props = defineProps({
  profile: { type: Object, required: true },
  owner: { type: Boolean, default: false }
})

defineEmits(['refresh'])
const router = useRouter()

const queue = computed(() => props.profile.financeQueue || [])

/** 金额：满 1 万按万元显示，保留一位小数 */
function amountText(v) {
  const n = Number(v || 0)
  if (n >= 10000) return (n / 10000).toFixed(1) + ' 万'
  return n.toFixed(0) + ' 元'
}
</script>

<style scoped>
.plain {
  cursor: default;
  color: var(--ink3);
}

.pf-row {
  cursor: pointer;
}

.pf-row:hover .pf-row-t {
  color: var(--accent);
}

.pf-queue-loc {
  font-size: 11px;
  font-weight: 400;
  color: var(--ink3);
}
</style>
