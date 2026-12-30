<script setup lang="ts">
import { site } from '../site'
import spiral from '../components/spiral.html?raw'
</script>
<template>
  <section class="about-page" aria-label="关于">
    <div style="display:contents" v-html="spiral"></div>
    <div class="about-content">
      <h1>关于 {{ site.name }}</h1>
      <p class="about-summary note-summary">{{ site.about }}</p>
      <div class="markdown about-markdown post-content">
        <p>{{ site.bio }}</p>
        <p>你可以按时间翻阅<RouterLink to="/archive">归档</RouterLink>，也可以打开<RouterLink to="/graph">图谱</RouterLink>，沿着文章之间的引用去读。</p>
        <p>页面沿用 <a href="https://github.com/StatIndet/daybook-vault/">Daybook</a> 的排版与阅读工具。</p>
      </div>
    </div>
  </section>
</template>
