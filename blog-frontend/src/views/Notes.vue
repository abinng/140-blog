<script setup lang="ts">
import { computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { notes, useQuery } from '../api'

const route = useRoute()
const page = computed(() => Math.max(1, parseInt(String(route.query.page)) || 1))
const filters = computed(() => [route.query.tag && '#' + route.query.tag, route.query.category, route.query.month, route.query.q].filter(Boolean))
const { data, error, loading, load } = useQuery(() => notes({
  size: 10, page: page.value, q: route.query.q, tag: route.query.tag,
  category: route.query.category, month: route.query.month,
}))
watch(() => route.query, load, { immediate: true })
const months = computed(() => Object.groupBy(data.value?.items || [], n => n.pinned ? 'pinned' : n.entryDate.slice(0,7)))
</script>
<template>
  <div class="notes-page">
    <section class="notes-list article-stage" aria-label="笔记">
      <div v-if="filters.length" class="filter-row">{{ filters.join(' · ') }} <RouterLink to="/notes">清除筛选 ×</RouterLink></div>
      <div v-if="loading" class="status">正在读取笔记…</div>
      <div v-else-if="error" class="status" role="alert">{{ error }} <button @click="load">重试</button></div>
      <template v-else-if="data">
        <p v-if="!data.items.length" class="notes-empty">没有找到匹配的笔记。</p>
        <template v-for="(list, month, index) in months" :key="month">
          <hr v-if="months.pinned && index === 1" class="notes-divider">
          <div :class="month === 'pinned' ? 'notes-pinned' : 'notes-month'">
            <div class="notes-month-list">
              <article v-for="n in list" :key="n.id" class="notes-item" data-note-card>
                <div class="notes-item-header">
                  <h1 class="notes-item-title"><RouterLink :to="'/notes/'+n.slug">{{ n.title }}</RouterLink></h1>
                  <div class="notes-item-indicators"><span v-if="n.pinned" class="notes-item-pin" aria-label="置顶"></span></div>
                  <p class="notes-item-meta">
                    <time :datetime="n.entryDate">{{ n.entryDate }}</time>
                    <RouterLink v-if="n.category" class="reading-time" :to="{query:{category:n.category}}">{{ n.category }}</RouterLink>
                  </p>
                </div>
                <p v-if="n.summary" class="notes-item-summary">{{ n.summary }}</p>
              </article>
            </div>
          </div>
        </template>
        <div class="blog-pager">
          <RouterLink v-if="page > 1" :to="{query:{...route.query,page:page-1}}">← 上一页</RouterLink>
          <RouterLink v-if="page * data.size < data.total" :to="{query:{...route.query,page:page+1}}">下一页 →</RouterLink>
        </div>
      </template>
    </section>
  </div>
</template>
