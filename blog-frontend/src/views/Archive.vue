<script setup lang="ts">
import { computed } from 'vue'
import { get, collection, useQuery } from '../api'
const { data, error, loading, load } = useQuery(async () => {
  const [months, items] = await Promise.all([get<{month:string;count:number}[]>('/archive'), collection()])
  return { months, items: items.sort((a,b) => b.entryDate.localeCompare(a.entryDate) || b.id - a.id) }
})
const years = computed(() => Object.groupBy(data.value?.items ?? [], n => n.entryDate.slice(0,4)))
load()
</script>
<template>
  <div class="notes-page">
    <section class="archive-timeline">
      <div v-if="loading || error" class="status">{{ error || '正在载入…' }} <button v-if="error" @click="load">重试</button></div>
      <template v-else-if="data">
        <header class="archive-header">
          <div class="archive-stats">
            <div class="archive-stat-item"><span class="archive-stat-num">{{ data.items.length }}</span><span class="archive-stat-unit">篇文章</span></div>
            <div class="archive-stat-item"><span class="archive-stat-num">{{ data.months.length }}</span><span class="archive-stat-unit">个月</span></div>
          </div>
        </header>
        <div class="archive-virtual-list">
          <div class="archive-virtual-window">
            <template v-for="(year,index) in Object.keys(years).reverse()" :key="year">
              <div class="archive-virtual-row archive-year-row" :class="{'is-first-year':index===0}"><h2>{{ year }}</h2><div></div></div>
              <div v-for="item in years[year]" :key="item.id" class="archive-virtual-row archive-item-row">
                <div></div><div class="archive-item-track"><div class="archive-item">
                  <time :datetime="item.entryDate"><RouterLink :to="{path:'/notes',query:{month:item.entryDate.slice(0,7)}}">{{ item.entryDate.slice(5) }}</RouterLink></time>
                  <div class="archive-entry"><RouterLink :to="'/notes/'+item.slug">{{ item.title }}</RouterLink><p>{{ item.summary }}</p></div>
                </div></div>
              </div>
            </template>
          </div>
        </div>
      </template>
    </section>
  </div>
</template>
