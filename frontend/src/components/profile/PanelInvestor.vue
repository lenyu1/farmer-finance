<template>
  <div class="pf-grid">
    <!-- 左栏：采购需求 -->
    <section class="widget pf-panel">
      <div class="widget-title">
        <span>{{ owner ? '我的采购需求' : 'TA 正在找' }}</span>
        <small class="plain">{{ owner ? '进行中 ' + activeCount + ' 条' : '公开招商中' }}</small>
      </div>

      <p v-if="!owner" class="pf-note">
        下面这些是 TA 公开挂出来的采购需求，有对应品类的可以直接联系。
      </p>

      <div v-if="!demands.length" class="pf-empty">
        <p class="pf-empty-t">还没有发布采购需求</p>
        <p class="pf-empty-s">{{ owner ? '发布后农户可以主动联系你报价' : 'TA 暂时没有公开的采购计划' }}</p>
        <button v-if="owner" class="pf-btn" @click="router.push('/demands/new')">
          去发布需求
        </button>
      </div>

      <ul v-else class="pf-list">
        <li
          v-for="d in demands"
          :key="d.id"
          class="pf-row"
          :class="{ wide: !owner }"
          @click="router.push('/demand/' + d.id)"
        >
          <div class="pf-row-main">
            <div class="pf-row-t">{{ d.title }}</div>
            <div class="pf-row-s">
              {{ d.category || '未分类' }}
              <template v-if="d.deadline"> · 期望 {{ fmtDate(d.deadline) }} 前交付</template>
            </div>
          </div>

          <div class="pf-row-side">
            <b>{{ qty(d.quantity, d.unit) }}</b>
            <template v-if="owner">期望单价</template>
          </div>

          <div v-if="owner" class="pf-row-end">
            <span class="pf-tag" :class="statusClass(d.status)">{{ statusText(d.status) }}</span>
          </div>

          <template v-else>
            <div class="pf-row-side">
              <b class="accent">{{ d.expectPrice ? '¥' + money(d.expectPrice) : '面议' }}</b>
              预算/{{ d.unit || '单位' }}
            </div>
            <div class="pf-row-side date">{{ ago(d.createdAt) }}</div>
          </template>
        </li>
      </ul>

      <div v-if="demands.length" class="pf-foot">
        <span class="pf-write-tip">{{ owner ? '已匹配的需求记得及时关闭' : '预算为期望单价，可协商' }}</span>
        <button class="pf-link" @click="router.push(owner ? '/demands' : '/demands')">
          {{ owner ? '查看全部需求 →' : '去需求广场看看 →' }}
        </button>
      </div>
    </section>

    <!-- 右栏 -->
    <div class="pf-col">
      <TodoBlock v-if="owner" :items="profile.todo || []" />

      <ReviewBlock
        :review="profile.review"
        :target-id="profile.id"
        :ability="profile.commentAbility || {}"
        :writable="!owner"
        title="农户评价"
        empty-text="还没有收到评价"
        empty-sub="合作过的农户可以在主页留下评价"
        @refresh="$emit('refresh')"
      />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import TodoBlock from './TodoBlock.vue'
import ReviewBlock from './ReviewBlock.vue'
import { money, qty, fmtDate, ago } from '../../utils/profile'

const props = defineProps({
  profile: { type: Object, required: true },
  owner: { type: Boolean, default: false }
})

defineEmits(['refresh'])
const router = useRouter()

const demands = computed(() => props.profile.demands || [])
const activeCount = computed(() => demands.value.filter((d) => d.status === 0).length)

function statusText(status) {
  if (status === 1) return '已匹配'
  if (status === 2) return '已关闭'
  return '进行中'
}

function statusClass(status) {
  if (status === 1) return 'on'
  if (status === 2) return 'off'
  return 'warn'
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
</style>
