<script setup lang="ts">
import { site } from '../site'
import { enhanceReading } from '../reading'
import { ref, watch } from 'vue'
import { get, useQuery } from '../api'
interface Memo { id:number; bodyHtml:string; entryDate:string; tags:string[] }
const { data, loading, error, load } = useQuery(async () => {
  const items: Memo[] = []
  for (let page=1; ; page++) {
    const result = await get<{items:Memo[]; total:number}>('/memos',{page,size:50})
    items.push(...result.items)
    if (!result.items.length || items.length >= result.total) break
  }
  return items
})
const feed = ref<HTMLElement>()
watch(data, value => {
  if (value && feed.value) void enhanceReading(feed.value).catch(console.warn)
  if (value) document.dispatchEvent(new Event('daybook:page-load'))
}, {flush:'post'})
load()
</script>
<template>
<p v-if="error || loading" class="status">{{error || '正在读取随记…'}} <button v-if="error" @click="load">重试</button></p>
<template v-else>
<div class="memos-page" data-memos-page>
  <div class="memos-sidebar">
    <header class="memos-header">
      <div class="memos-heading">
        <h1>随记</h1>
        <span class="memos-count" data-memos-count aria-live="polite"></span>
      </div>
      <button class="memos-filter-toggle" type="button" data-mobile-overlay-target="memo-filters" aria-expanded="false" aria-controls="mobile-memo-filters-overlay" aria-label="日历与标签">
        <span class="material-symbol" aria-hidden="true">calendar_month</span>
      </button>
    </header>
    <aside class="memos-aside" aria-label="日历与标签">
<div class="memos-filters" data-memos-filters>
  <section class="memos-calendar" aria-label="随记日历">
    <div class="memos-calendar-heading">
      <button type="button" data-memos-month-label data-memos-select-month aria-pressed="false"></button>
      <div class="memos-calendar-nav">
        <button type="button" data-memos-month="-1" aria-label="上个月"><span class="material-symbol" aria-hidden="true">chevron_left</span></button>
        <button type="button" data-memos-month="1" aria-label="下个月"><span class="material-symbol" aria-hidden="true">chevron_right</span></button>
      </div>
    </div>
    <div class="memos-calendar-grid" data-memos-calendar></div>
    <button class="memos-all-dates" type="button" data-memos-clear-date>全部日期</button>
  </section>
  <section class="memos-tag-filter" aria-label="标签">
    <h2>标签</h2>
    <div class="memos-filter-tags" data-memos-tags></div>
  </section>
</div>
    </aside>
  </div>
  <section class="memos-main article-stage" aria-label="随记">
    <div class="memos-active-filters" data-memos-active hidden>
      <span data-memos-active-label></span>
      <button type="button" data-memos-reset>清除筛选</button>
    </div>
    <div ref="feed" class="memos-feed">
      <div class="memos-cards">
        <article v-for="memo in data" :key="memo.id" class="memo-card" data-memo-card
          :data-memo-date="memo.entryDate" :data-memo-search="memo.bodyHtml">
          <div class="memo-avatar-column"><span class="memo-avatar memo-avatar-empty"></span></div>
          <div class="memo-entry">
            <header class="memo-entry-header">
              <div class="memo-author">{{ site.author }}</div>
              <div class="memo-dates"><time class="memo-number">{{ memo.entryDate }}</time></div>
            </header>
            <div class="markdown memo-content" lang="zh-CN" v-html="memo.bodyHtml"></div>
            <div class="memo-footer"><div class="memo-labels">
              <button v-for="tag in memo.tags" :key="tag" class="memo-tag" type="button" :data-memo-tag="tag">#{{ tag }}</button>
            </div></div>
          </div>
        </article>
      </div>
      <p v-if="!data?.length" class="memos-empty">还没有公开的随记。</p>
      <p class="memos-empty" data-memos-empty hidden>还没有匹配的随记。</p>
    </div>
  </section>
</div>
<Teleport to="#mobile-overlay-container"><dialog class="mobile-overlay mobile-memo-filters-overlay mobile-page-drawer" id="mobile-memo-filters-overlay" data-overlay-panel="memo-filters" aria-labelledby="mobile-memo-filters-title" inert>
    <div class="mobile-overlay-header">
      <h2 class="mobile-overlay-title" id="mobile-memo-filters-title">日历与标签</h2>
      <button class="mobile-overlay-close" type="button" aria-label="关闭" data-overlay-close autofocus>
        <span class="material-symbol" aria-hidden="true">close</span>
      </button>
    </div>
    <div class="mobile-overlay-content">
<div class="memos-filters" data-memos-filters>
  <section class="memos-calendar" aria-label="随记日历">
    <div class="memos-calendar-heading">
      <button type="button" data-memos-month-label data-memos-select-month aria-pressed="false"></button>
      <div class="memos-calendar-nav">
        <button type="button" data-memos-month="-1" aria-label="上个月"><span class="material-symbol" aria-hidden="true">chevron_left</span></button>
        <button type="button" data-memos-month="1" aria-label="下个月"><span class="material-symbol" aria-hidden="true">chevron_right</span></button>
      </div>
    </div>
    <div class="memos-calendar-grid" data-memos-calendar></div>
    <button class="memos-all-dates" type="button" data-memos-clear-date>全部日期</button>
  </section>
  <section class="memos-tag-filter" aria-label="标签">
    <h2>标签</h2>
    <div class="memos-filter-tags" data-memos-tags></div>
  </section>
</div>
    </div>
  </dialog></Teleport>
</template>
</template>
