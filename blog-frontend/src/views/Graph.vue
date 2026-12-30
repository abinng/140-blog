<script setup lang="ts">
import { onUnmounted, watch } from 'vue'
import { collection, graph, useQuery } from '../api'

declare global {
  interface Window {
    d3?: unknown
    blogGraph?: unknown
    DaybookGraph?: { init: (root:Document) => Promise<void>; destroy: () => void }
  }
}

function script(file: string) {
  return new Promise<void>((resolve, reject) => {
    const element = document.createElement('script')
    element.src = '/immutable/js/' + file
    element.onload = () => resolve()
    element.onerror = reject
    document.head.appendChild(element)
  })
}

// Convert the published ID snapshot to the document format used by Daybook's graph.
const { data, error, load, loading } = useQuery(async () => {
  const [result, list] = await Promise.all([graph(), collection()])
  const notes = new Map(list.map(note => [note.id, note]))
  const ids = new Map(result.nodes.map(n => [n.id, '/notes/' + n.slug]))
  const links = result.relations.edges.map(edge => ({
    source: ids.get(edge.from), target: ids.get(edge.to), type: 'wikilink',
  }))
  const degree = new Map<string,number>()
  for (const link of links) {
    for (const url of [link.source, link.target]) if (url) degree.set(url, (degree.get(url) || 0) + 1)
  }
  const nodes = result.nodes.map(n => {
    const url = ids.get(n.id)!
    const note = notes.get(n.id)
    return { id: url, title: n.title, url, path: 'notes/'+n.slug+'.md', file: n.slug+'.md',
      tags: note?.tags.map(title => ({ id:'tag:'+title, title })) || [],
      date: note?.entryDate, degree: degree.get(url) || 0, exists: true }
  })
  const documents = list.map(n => ({id: ids.get(n.id), text: [n.title,n.summary,...n.tags].join(' ')}))
  if (!window.d3) await script('vendor/d3.min.f2094bbf61.js')
  if (!window.DaybookGraph) await script('graph.js')
  return { version: 1, nodes, links, search: { version: 1, documents },
    meta: {nodeCount:nodes.length, linkCount:links.length, layoutDiameter:Math.max(3, Math.sqrt(nodes.length))} }
})
watch(data, result => {
  if (!result?.nodes.length) return
  window.blogGraph = result
  void window.DaybookGraph?.init(document)
}, {flush:'post'})
onUnmounted(() => { window.DaybookGraph?.destroy(); delete window.blogGraph })
load()
</script>
<template>
  <div class="graph-page">
    <div v-if="error" class="status" role="alert">{{ error }} <button @click="load">重试</button></div>
    <div v-else-if="loading || !data?.nodes.length" class="status">{{ loading ? '正在梳理引用…' : '暂无公开笔记' }}</div>
    <div v-else class="graph-shell"><div id="graph-controls"></div><div id="graph-container"></div></div>
  </div>
</template>
