import axios from 'axios'
import { ref, shallowRef } from 'vue'

export interface Note {
  id: number
  slug: string
  title: string
  summary: string | null
  category: string | null
  tags: string[]
  pinned: boolean
  entryDate: string
}
export interface Detail extends Note {
  bodyHtml: string
  analysis?: { wordCount: number; readingMinutes: number }
}
interface Page { items: Note[]; page: number; size: number; total: number }
export interface Graph {
  nodes: Pick<Note, 'id' | 'title' | 'slug'>[]
  relations: {
    edges: { from: number; to: number }[]
    backlinks: { id: number; sources: number[] }[]
  }
}

export const http = axios.create({ baseURL: '/api/v1', timeout: 6000 })
export async function get<T>(url: string, params?: Record<string, unknown>): Promise<T> {
  if (import.meta.env.MODE === 'pages-demo') {
    const { readDemo } = await import('./pages-demo')
    return readDemo<T>(url, params)
  }
  const { data } = await http.get<{ data: T }>(url, { params })
  return data.data
}
export const notes = (params: Record<string, unknown>) => get<Page>('/notes', params)
export const detail = (slug: string) => get<Detail>('/notes/' + encodeURIComponent(slug))
export const graph = () => get<Graph>('/graph')

// Daybook's archive and graph work with the published collection, including tags and dates.
export async function collection() {
  const first = await notes({ size: 50 })
  const items = first.items
  for (let page = 2; page <= Math.ceil(first.total / 50); page++) {
    items.push(...(await notes({ page, size: 50 })).items)
  }
  return items
}

// Ignore late responses if a newer search or route has already been requested.
export function useQuery<T>(fetch: () => Promise<T>) {
  const data = shallowRef<T>()
  const error = ref('')
  const loading = ref(true)
  let sequence = 0
  async function load() {
    const current = ++sequence
    error.value = ''
    loading.value = true
    data.value = undefined
    try {
      const result = await fetch()
      if (current === sequence) data.value = result
    } catch (e) {
      if (current !== sequence) return
      const message = axios.isAxiosError(e) && e.response?.data?.message
      error.value = message || '暂时无法读取内容，请稍后重试。'
    } finally {
      if (current === sequence) loading.value = false
    }
  }
  return { data, loading, error, load }
}
