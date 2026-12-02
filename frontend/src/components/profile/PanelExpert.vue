<template>
  <div class="pf-grid">
    <!-- 左栏：本人看预约，访客看文章 -->
    <section class="widget pf-panel pf-appoint">
      <div class="widget-title">
        <span>{{ owner ? '收到的预约' : 'TA 发布的文章' }}</span>
        <small class="plain">{{ owner ? '待确认 ' + pendingCount + ' 个' : '共 ' + articleCount + ' 篇' }}</small>
      </div>

      <!-- 本人：预约日程 -->
      <template v-if="owner">
        <div v-if="!appoints.length" class="pf-empty">
          <p class="pf-empty-t">近期没有预约</p>
          <p class="pf-empty-s">农户发起预约后会出现在这里</p>
        </div>

        <ul v-else class="pf-list">
          <li v-for="a in appoints" :key="a.id" class="pf-row">
            <div class="pf-row-main">
              <div class="pf-row-t">{{ a.topic || '农业技术咨询' }}</div>
              <div class="pf-row-s">{{ a.userName }} · {{ a.duration }} 分钟</div>
            </div>
            <div class="pf-appoint-time pf-mono">
              {{ fmtDateTime(a.appointTime) }}
              <small>{{ a.userLocation || '未填写地区' }}</small>
            </div>
            <div class="pf-row-end">
              <span class="pf-tag" :class="a.status === 0 ? 'warn' : 'on'">
                {{ a.status === 0 ? '待确认' : '已确认' }}
              </span>
            </div>
          </li>
        </ul>

        <div class="pf-foot">
          <span class="pf-write-tip">待确认的预约建议当天回复</span>
          <button class="pf-link" @click="router.push('/appoints/my')">预约管理 →</button>
        </div>
      </template>

      <!-- 访客：文章列表 -->
      <template v-else>
        <div v-if="!articles.length" class="pf-empty">
          <p class="pf-empty-t">还没有发布文章</p>
          <p class="pf-empty-s">TA 发布的种植、养殖经验会显示在这里</p>
        </div>

        <ul v-else class="pf-list pf-article">
          <li
            v-for="k in articles"
            :key="k.id"
            class="pf-row"
            @click="router.push('/knowledge/' + k.id)"
          >
            <div class="pf-row-main">
              <div class="pf-row-t">{{ k.title }}</div>
              <div class="pf-row-s">{{ k.category || '未分类' }}</div>
            </div>
            <div class="pf-row-side">{{ k.viewCount }} 阅读</div>
            <div class="pf-row-side date">{{ fmtDate(k.createdAt) }}</div>
          </li>
        </ul>

        <div v-if="articles.length" class="pf-foot">
          <span class="pf-write-tip">读完有具体问题，可以在右侧评价里留言</span>
          <button class="pf-link" @click="router.push('/knowledge')">查看全部文章 →</button>
        </div>
      </template>
    </section>

    <div class="pf-col">
      <TodoBlock v-if="owner" :items="profile.todo || []" />

      <ReviewBlock
        :review="profile.review"
        :target-id="profile.id"
        :ability="profile.commentAbility || {}"
        :writable="!owner"
        :title="owner ? '咨询评价' : '咨询评价'"
        empty-text="还没有收到评价"
        empty-sub="咨询过的农户可以在主页留下评价"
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
import { fmtDate, fmtDateTime } from '../../utils/profile'

const props = defineProps({
  profile: { type: Object, required: true },
  owner: { type: Boolean, default: false }
})

defineEmits(['refresh'])
const router = useRouter()

const appoints = computed(() => props.profile.appoints || [])
const articles = computed(() => props.profile.articles || [])
const pendingCount = computed(() => appoints.value.filter((a) => a.status === 0).length)
const articleCount = computed(() => {
  const stat = (props.profile.stats || []).find((s) => s.key === 'articleCount')
  return stat ? stat.value : articles.value.length
})
</script>

<style scoped>
.plain {
  cursor: default;
  color: var(--ink3);
}

.pf-article .pf-row {
  cursor: pointer;
}

.pf-article .pf-row:hover .pf-row-t {
  color: var(--accent);
}
</style>
