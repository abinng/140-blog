<script setup lang="ts">
import { site } from '../site'
</script>
<template>
  <article class="home-page">
    <h1>{{ site.title }}</h1>
    <p class="home-summary">{{ site.summary }}</p>
    <div class="markdown home-markdown post-content">
      <p>{{ site.introduction }}我把较长的观察整理在<RouterLink to="/notes">笔记</RouterLink>，把当天的片段留在<RouterLink to="/memos">随记</RouterLink>。</p>
    </div>
    <div class="article-page-meta">
      <div class="article-page-dates"><time :datetime="site.date">{{ site.date }}</time></div>
    </div>
  </article>
</template>
