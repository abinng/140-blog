<script setup lang="ts">
import { computed, watch } from 'vue'
import { collection, useQuery } from '../api'
const { data, loading, error, load } = useQuery(async () => (await collection()).map(note => ({
  date:note.entryDate, title:note.title, url:'/notes/'+note.slug, summary:note.summary, tagIDs:note.tags,
})))
const tags = computed(() => [...new Set(data.value?.flatMap(n => n.tagIDs))].sort())
watch(data, value => {
  if (value) document.dispatchEvent(new Event('daybook:page-load'))
}, {flush:'post'})
load()
</script>
<template>
<p v-if="error || loading" class="status">{{error || '正在载入日历…'}} <button v-if="error" @click="load">重试</button></p>
<template v-else>
<div class="calendar-page" data-calendar>
  <span hidden data-calendar-articles>{{ JSON.stringify(data) }}</span>
  <aside class="calendar-sidebar" aria-labelledby="calendar-tags-title">
    <h2 id="calendar-tags-title">标签</h2>
<div class="calendar-tags">
  <button type="button" data-calendar-tag="" aria-pressed="true">
    <span>全部文章</span><span class="calendar-tag-count">{{ data?.length }}</span>
  </button>
  <button v-for="tag in tags" :key="tag" type="button" :data-calendar-tag="tag" aria-pressed="false">
    <span class="calendar-tag-name"># {{tag}}</span>
    <span class="calendar-tag-count" data-calendar-tag-count></span>
  </button>
</div>
  </aside>
  <div class="calendar-workspace" data-calendar-workspace>
    <section class="calendar-month" aria-label="日历">
      <div class="calendar-toolbar">
        <div class="calendar-month-picker" data-calendar-picker>
          <button class="calendar-month-trigger" type="button" data-calendar-month aria-expanded="false" aria-controls="calendar-month-options">
            <span data-calendar-month-label></span>
            <span class="material-symbol" aria-hidden="true">keyboard_arrow_down</span>
          </button>
          <div class="calendar-picker-popover" id="calendar-month-options" data-calendar-picker-popover role="group" aria-label="切换月份" inert>
            <div class="calendar-picker-header">
              <button class="calendar-control" type="button" data-calendar-year-shift="-1" aria-label="上一年">
                <span class="material-symbol" aria-hidden="true">chevron_left</span>
              </button>
              <span class="calendar-picker-year" data-calendar-picker-year aria-live="polite"></span>
              <button class="calendar-control" type="button" data-calendar-year-shift="1" aria-label="下一年">
                <span class="material-symbol" aria-hidden="true">chevron_right</span>
              </button>
            </div>
            <div class="calendar-picker-months" data-calendar-picker-months></div>
          </div>
        </div>
        <div class="calendar-controls">
          <button class="calendar-control" type="button" data-calendar-shift="-1" aria-label="上个月">
            <span class="material-symbol" aria-hidden="true">chevron_left</span>
          </button>
          <button class="calendar-control" type="button" data-calendar-shift="1" aria-label="下个月">
            <span class="material-symbol" aria-hidden="true">chevron_right</span>
          </button>
          <button class="calendar-control calendar-today" type="button" data-calendar-today>今天</button>
          <button class="calendar-control calendar-tag-toggle" type="button" data-calendar-tag-toggle data-mobile-overlay-target="calendar-tags" aria-expanded="false" aria-controls="mobile-calendar-tags-overlay" aria-label="筛选日历标签">
            <span class="material-symbol" aria-hidden="true">sell</span>
          </button>
        </div>
      </div>
      <div class="calendar-weekdays" data-calendar-weekdays aria-hidden="true"></div>
      <div class="calendar-grid" data-calendar-grid></div>
    </section>
    <div class="calendar-panel-track">
      <aside class="calendar-panel" id="calendar-day-panel" aria-labelledby="calendar-day-title" inert>
        <header class="calendar-panel-header">
          <h2 id="calendar-day-title" data-calendar-day-title></h2>
          <button class="calendar-control" type="button" data-calendar-close aria-label="关闭">
            <span class="material-symbol" aria-hidden="true">logout</span>
          </button>
        </header>
        <div class="calendar-panel-body" data-calendar-panel-body>
          <div data-calendar-posts></div>
          <p class="calendar-empty" data-calendar-empty-day hidden>当天没有符合筛选条件的文章。</p>
        </div>
      </aside>
    </div>
  </div>
</div>
<noscript><p class="calendar-js-message">启用 JavaScript 后即可浏览日历。</p></noscript>
<Teleport to="#mobile-overlay-container">
<dialog class="mobile-overlay mobile-calendar-tags-overlay mobile-page-drawer" id="mobile-calendar-tags-overlay" data-overlay-panel="calendar-tags" aria-labelledby="mobile-calendar-tags-title" inert>
    <div class="mobile-overlay-header">
      <h2 class="mobile-overlay-title" id="mobile-calendar-tags-title">筛选日历标签</h2>
      <button class="mobile-overlay-close" type="button" aria-label="关闭" data-overlay-close autofocus>
        <span class="material-symbol" aria-hidden="true">close</span>
      </button>
    </div>
    <div class="mobile-overlay-content">
<div class="calendar-tags">
  <button type="button" data-calendar-tag="" aria-pressed="true">
    <span>全部文章</span><span class="calendar-tag-count">{{ data?.length }}</span>
  </button>
  <button v-for="tag in tags" :key="tag" type="button" :data-calendar-tag="tag" aria-pressed="false">
    <span class="calendar-tag-name"># {{tag}}</span>
    <span class="calendar-tag-count" data-calendar-tag-count></span>
  </button>
</div>
    </div>
  </dialog>
</Teleport>
</template>
</template>
