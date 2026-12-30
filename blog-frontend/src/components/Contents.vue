<script setup lang="ts">
defineProps<{ headings: {id:string; text:string; level:number}[]; mobile?:boolean }>()
</script>
<template>
<template v-if="mobile">
<button type="button" class="mobile-toc-fab" data-mobile-toc-fab aria-expanded="false" aria-controls="mobile-toc-sheet" aria-label="目录">
  <span class="material-symbol">format_list_bulleted</span>
</button>

<div class="mobile-toc-sheet" id="mobile-toc-sheet" data-mobile-toc-sheet aria-hidden="true" inert>
  <div class="mobile-toc-backdrop" data-mobile-toc-backdrop></div>
  <div class="mobile-toc-panel">
    <div class="mobile-toc-drag-handle" data-mobile-toc-drag-handle></div>
    <div class="mobile-toc-header">
      <span class="note-toc-title">目录</span>
    </div>
    <nav class="mobile-toc-nav" aria-label="文章目录">
      <div class="note-toc-indicator" data-mobile-toc-indicator aria-hidden="true"></div>
      <ol>
        <li v-for="(heading,index) in headings" :key="heading.id" :class="'note-toc-depth-'+heading.level" :style="{'--toc-index':index}">
          <a :href="'#'+heading.id">{{ heading.text }}</a>
        </li>
      </ol>
    </nav>
  </div>
</div>
</template>
<aside v-else class="notes-aside" aria-label="站点信息" data-transition-region="notes-aside">
  
  <div class="note-toc-wrapper">
    <div class="note-sticky-column">
      

<div class="note-toc-stage" data-note-toc-stage>
  <aside class="note-toc is-open" data-note-toc aria-label="文章目录">
    <div class="note-toc-header">
      <button class="note-toc-toggle" type="button" aria-expanded="true" aria-controls="note-toc-list" aria-label="展开或收起文章目录">
        <span class="material-symbol" aria-hidden="true">menu_open</span>
      </button>
      <span class="note-toc-title">目录</span>
    </div>
    <nav class="note-toc-panel" id="note-toc-list" aria-label="文章目录">
      <div class="note-toc-indicator" aria-hidden="true"></div>
      <ol>
        <li v-for="(heading,index) in headings" :key="heading.id" :class="'note-toc-depth-'+heading.level" :style="{'--toc-index':index}">
          <a :href="'#'+heading.id">{{ heading.text }}</a>
        </li>
      </ol>
    </nav>
    <div class="note-toc-divider" aria-hidden="true" :style="{'--toc-index':headings.length}"></div>
    <div class="note-toc-reading-controls" :style="{'--toc-index':headings.length}">
      
<div class="note-right-controls" aria-label="阅读进度控制">
  <div class="note-rc-progress">
    <svg class="note-rc-ring" width="24" height="24" viewBox="0 0 24 24">
      <circle class="note-rc-ring-bg" cx="12" cy="12" r="10" />
      <circle class="note-rc-ring-fg" cx="12" cy="12" r="10" data-progress-circle />
    </svg>
    <span class="note-rc-text" data-desktop-progress-text>0%</span>
  </div>
  <button class="note-rc-btn back-to-top-btn" type="button" aria-label="回到顶部">
    <span class="material-symbol" aria-hidden="true">arrow_upward</span>
    <span class="note-rc-btn-text">回到顶部</span>
  </button>
  <button class="note-rc-btn go-to-bottom-btn" type="button" aria-label="直达底部">
    <span class="material-symbol" aria-hidden="true">arrow_downward</span>
    <span class="note-rc-btn-text">直达底部</span>
  </button>
</div>

    </div>
  </aside>

  <nav class="reading-toc-rail" data-reading-toc-rail aria-label="阅读进度" aria-hidden="true" inert>
    <svg class="reading-toc-rail-svg" data-reading-toc-rail-svg viewBox="0 0 208 640" preserveAspectRatio="none" aria-hidden="true" focusable="false">
      <path class="reading-toc-rail-base" data-reading-toc-rail-base d="M 0 0"></path>
      <path class="reading-toc-rail-accent" data-reading-toc-rail-accent d="M 0 0"></path>
    </svg>
    <div class="reading-toc-rail-dots" data-reading-toc-rail-dots></div>
    <a class="reading-toc-rail-current" data-reading-toc-rail-label data-reading-toc-rail-link href="#" aria-label="跳转到当前章节">
      <span class="reading-toc-rail-title-stage">
        <span class="reading-toc-rail-title is-active" data-reading-toc-rail-title></span>
        <span class="reading-toc-rail-title" data-reading-toc-rail-title aria-hidden="true"></span>
      </span>
      <span class="reading-toc-rail-percent" data-reading-toc-rail-percent>0%</span>
    </a>
  </nav>
</div>


    </div>
  </div>
  
</aside>
</template>
