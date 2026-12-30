<script setup lang="ts">
import { defineAsyncComponent, onUnmounted, ref } from 'vue'
defineProps<{ id: number }>()
const Giscus = defineAsyncComponent(() => import('@giscus/vue'))
const env = import.meta.env
const repo = env.VITE_GISCUS_REPO as `${string}/${string}`
const repoId = env.VITE_GISCUS_REPO_ID
const category = env.VITE_GISCUS_CATEGORY
const categoryId = env.VITE_GISCUS_CATEGORY_ID
const enabled = !!(repo && repoId && category && categoryId)
const theme = ref(document.documentElement.dataset.theme)
const observer = new MutationObserver(() => { theme.value = document.documentElement.dataset.theme })
if (enabled) observer.observe(document.documentElement, { attributes:true, attributeFilter:['data-theme'] })
onUnmounted(() => observer.disconnect())
</script>
<template>
  <section v-if="enabled" class="blog-comments" aria-label="讨论">
    <h2>评论</h2>
    <p>使用 GitHub 账号参与讨论。<a :href="'https://github.com/'+repo+'/discussions'" target="_blank" rel="noopener noreferrer">在 GitHub 查看全部讨论 ↗</a></p>
    <Giscus :key="id" :repo="repo" :repo-id="repoId" :category="category" :category-id="categoryId"
      mapping="specific" :term="'140-blog:note:'+id" strict="1" reactions-enabled="1"
      :theme="theme === 'dark' ? 'dark' : 'light'" lang="zh-CN" loading="lazy" />
  </section>
</template>
