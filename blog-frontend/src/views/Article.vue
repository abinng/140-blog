<script setup lang="ts">
import { site } from '../site'
import { enhanceReading } from '../reading'
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { detail, graph, useQuery } from '../api'
import Comments from '../components/Comments.vue'
import Contents from '../components/Contents.vue'
import ReadingProgress from '../components/ReadingProgress.vue'

const slug = String(useRoute().params.slug)
const { data, loading, error, load } = useQuery(() => detail(slug))
const body = ref<HTMLDivElement>()
const headings = ref<{id:string; text:string; level:number}[]>([])
const references = useQuery(graph)
const incoming = computed(() => {
  const g = references.data.value
  const ids = g?.relations.backlinks.find(b => b.id === data.value?.id)?.sources
  return g?.nodes.filter(n => ids?.includes(n.id)) ?? []
})
watch(data, async note => {
  if (!note) return
  document.title = note.title + ' | ' + site.name
  references.load()
  headings.value = Array.from(body.value?.querySelectorAll('h1,h2,h3,h4,h5,h6') ?? [], (el,index) => {
    el.id = 'section-' + (index + 1)
    return { id: el.id, text: el.textContent || '', level: Number(el.tagName.slice(1)) }
  })
  body.value?.querySelectorAll('pre').forEach(pre => {
    const wrapper = document.createElement('div')
    wrapper.className = 'highlight'
    const copy = document.createElement('button')
    copy.className = 'code-copy-button'
    copy.setAttribute('aria-label','复制代码')
    copy.innerHTML = '<span class="material-symbol">content_copy</span>'
    pre.replaceWith(wrapper)
    wrapper.append(pre,copy)
  })
  await nextTick()
  if (!body.value) return
  void enhanceReading(body.value).catch(console.warn)
  document.dispatchEvent(new Event('daybook:page-load'))
  if (/^#section-\d+$/.test(location.hash)) document.getElementById(location.hash.slice(1))?.scrollIntoView()
}, {flush:'post'})
load()
</script>
<template>
  <ReadingProgress />
  <div class="notes-page note-detail-page" :class="{'has-toc':headings.length}">
    <section class="note-detail article-stage" aria-label="文章详情">
      <div v-if="loading" class="status">正在读取笔记…</div>
      <div v-else-if="error" class="status" role="alert">{{ error }} <button @click="load">重试</button></div>
      <article v-else-if="data" class="note">
        <header class="note-header">
          <div class="note-title-wrapper">
            <RouterLink class="note-back-link" to="/notes" aria-label="返回"><span class="material-symbol">arrow_back</span></RouterLink>
            <h1 class="note-title"><span>{{ data.title }}</span></h1>
            <button class="reader-mode-exit" type="button" aria-label="退出阅读模式" data-reader-exit hidden>
              <span class="material-symbol" aria-hidden="true">exit_to_app</span>
            </button>
          </div>
          <div class="article-meta-rows">
            <div class="article-shared-meta">
              <time :datetime="data.entryDate">{{ data.entryDate }}</time>
              <span v-if="data.analysis" class="reading-time">{{ data.analysis.readingMinutes }} min</span>
            </div>
            <div class="article-stagger-meta">
              <span v-if="data.analysis" class="meta-stagger-item">{{ data.analysis.wordCount }} 字</span>
              <RouterLink v-if="data.category" class="meta-stagger-item" :to="{path:'/notes',query:{category:data.category}}">{{ data.category }}</RouterLink>
              <button class="article-action reader-mode-toggle" type="button" aria-label="阅读模式" data-tooltip="阅读模式" data-reader-toggle aria-pressed="false">
                <span class="material-symbol" aria-hidden="true">chrome_reader_mode</span>
              </button>
            </div>
          </div>
          <p v-if="data.summary" class="note-summary">{{ data.summary }}</p>
        </header>
        <Contents v-if="headings.length" :headings="headings" mobile />
        <div ref="body" class="markdown post-content" lang="zh-CN" v-html="data.bodyHtml"></div>
        <section v-if="data.tags.length" class="note-tags" aria-label="标签">
          <hr class="note-tags-divider">
          <div class="note-tags-list">
            <RouterLink v-for="tag in data.tags" :key="tag" class="note-tag-capsule" :to="{path:'/notes',query:{tag}}">#{{ tag }}</RouterLink>
          </div>
        </section>
        <aside v-if="incoming.length" class="incoming">
          <h2>引用这篇笔记</h2>
          <RouterLink v-for="n in incoming" :key="n.id" :to="'/notes/'+n.slug">{{ n.title }}</RouterLink>
        </aside>
        <Comments :id="data.id" />
      </article>
    </section>
    <Contents v-if="headings.length" :headings="headings" />
  </div>
</template>
