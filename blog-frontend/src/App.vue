<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { get, notes, useQuery } from './api'
import { refreshSession, session } from './session'

const route = useRoute()
const router = useRouter()
const input = document.querySelector<HTMLInputElement>('#mobile-search-input')!
const facets = useQuery(() => get<{name: string; count: number}[]>('/tags', { kind: route.name === 'memos' ? 'MEMO' : 'NOTE' }))
const keyword = ref('')
const { data, error, loading, load } = useQuery(() => notes({ q: keyword.value, size: 50 }))
let timer: ReturnType<typeof setTimeout>
function search() {
  clearTimeout(timer)
  timer = setTimeout(() => {
    keyword.value = input.value.trim()
    if (keyword.value) load()
  }, 160)
}
function submit(event: KeyboardEvent) {
  if (event.key === 'Enter' && !event.isComposing) {
    window.daybookCloseMobileOverlays?.()
    const filters = route.name === 'notes' ? { ...route.query, page: undefined } : {}
    router.push({ path: '/notes', query: { ...filters, q: input.value.trim() || undefined } })
  }
}
function account() {
  if (!session.value?.owner) return
  if (document.body.classList.contains('is-mobile-drawer-open')) document.getElementById('mobile-menu-toggle')?.click()
  router.push('/admin')
}
const buttons = document.querySelectorAll<HTMLElement>('[data-github-account]')
watch(session, value => {
  buttons.forEach(button => { button.hidden = !value?.owner })
}, { immediate: true })
onMounted(() => {
  refreshSession()
  buttons.forEach(b => b.addEventListener('click', account))
  input.maxLength = 100
  input.addEventListener('input', search)
  input.addEventListener('keydown', submit)
  document.addEventListener('daybook:search-open', search)
})
onUnmounted(() => {
  clearTimeout(timer)
  buttons.forEach(b => b.removeEventListener('click', account))
  input.removeEventListener('input', search)
  input.removeEventListener('keydown', submit)
  document.removeEventListener('daybook:search-open', search)
})
watch(() => route.fullPath, () => {
  input.value = String(route.query.q || '')
  facets.load()
}, { immediate: true })
</script>

<template>
  <div :class="route.name === 'home' ? 'home-shell' : 'page-shell'">
    <main class="site-main" :class="route.name === 'home' ? 'home-main' : 'page-main'">
      <div id="main-content-wrapper"><RouterView :key="route.path" /></div>
    </main>
  </div>
  <Teleport to="#blog-tags">
    <RouterLink v-for="item in facets.data.value" :key="item.name" class="notes-tag-link"
      :to="{path: route.name === 'memos' ? '/memos' : '/notes', query: {tag:item.name}}" :data-mobile-tag="item.name">
      <span class="notes-tag-text">#{{ item.name }}</span><span aria-hidden="true" class="notes-tag-measure">#{{ item.name }}</span>
    </RouterLink>
    <p v-if="facets.error.value">{{ facets.error.value }}</p>
    <p v-if="facets.data.value?.length === 0">暂无标签</p>
  </Teleport>
  <Teleport to="#blog-search">
    <template v-if="keyword">
      <p v-if="error || loading || !data?.total" class="mobile-overlay-empty">{{ error || (loading ? '搜索中…' : '没有找到相关内容') }}</p>
      <section v-else class="site-search-group">
        <h2 class="site-search-heading">笔记 · {{ data.total }}</h2>
        <article v-for="n in data.items" :key="n.id" class="notes-item">
          <div class="notes-item-header">
            <h2 class="notes-item-title"><a :href="'/notes/'+n.slug">{{ n.title }}</a></h2>
            <p class="notes-item-meta"><time>{{ n.entryDate }}</time></p>
          </div>
          <p class="site-search-excerpt">{{ n.summary }}</p>
        </article>
        <a :href="'/notes?q='+encodeURIComponent(keyword)">查看全部结果 →</a>
      </section>
    </template>
  </Teleport>
</template>
