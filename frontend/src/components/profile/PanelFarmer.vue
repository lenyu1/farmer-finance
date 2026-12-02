<template>
  <div class="pf-grid">
    <!-- 左栏：货源 -->
    <section class="widget pf-panel">
      <div class="widget-title">
        <span>{{ owner ? '我的货源' : 'TA 的货源' }}</span>
        <small class="plain">在售 {{ profile.products.length }} 种</small>
      </div>

      <div v-if="!profile.products.length" class="pf-empty">
        <p class="pf-empty-t">目前没有在售的货源</p>
        <p class="pf-empty-s">货源审核通过后会出现在这里</p>
        <button v-if="owner" class="pf-btn" @click="router.push('/my-products/new')">
          去发布货源
        </button>
      </div>

      <div v-else class="pf-goods-grid">
        <article
          v-for="p in profile.products"
          :key="p.id"
          class="pf-goods"
          @click="router.push('/product/' + p.id)"
        >
          <div class="pf-goods-cover" :style="coverStyle(p.category)">
            <img v-if="p.cover" :src="p.cover" alt="" @error="$event.target.remove()" />
            <span v-else>{{ catTheme(p.category).mark }}</span>
          </div>
          <div class="pf-goods-main">
            <div class="pf-goods-name">{{ p.name }}</div>
            <div class="pf-goods-sub">{{ p.category }} · 库存 {{ p.stock }} {{ p.unit }}</div>
          </div>
          <div class="pf-goods-price pf-mono">
            ¥{{ money(p.price) }}<i>/{{ p.unit }}</i>
          </div>
        </article>
      </div>

      <div class="pf-foot">
        <span class="pf-write-tip">
          {{ owner ? '库存为 0 的货源建议及时下架' : '价格与库存以详情页为准' }}
        </span>
        <button class="pf-link" @click="router.push(owner ? '/my-products' : '/')">
          {{ owner ? '管理全部货源 →' : '查看全部货源 →' }}
        </button>
      </div>
    </section>

    <!-- 右栏：本人看办待办，访客看口碑 -->
    <div class="pf-col">
      <TodoBlock v-if="owner" :items="profile.todo || []" />

      <ReviewBlock
        v-else
        :review="profile.review"
        :writable="false"
        title="买家评价"
        empty-text="还没有收到评价"
        empty-sub="买家确认收货后可以对商品做出评价"
        @refresh="$emit('refresh')"
      />
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import TodoBlock from './TodoBlock.vue'
import ReviewBlock from './ReviewBlock.vue'
import { money, catTheme } from '../../utils/profile'

defineProps({
  profile: { type: Object, required: true },
  owner: { type: Boolean, default: false }
})

defineEmits(['refresh'])
const router = useRouter()

function coverStyle(category) {
  const t = catTheme(category)
  return { background: t.bg, color: t.ink }
}
</script>

<style scoped>
.plain {
  cursor: default;
  color: var(--ink3);
}
</style>
