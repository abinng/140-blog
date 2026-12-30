<script setup lang="ts">
import { computed, defineAsyncComponent, onUnmounted, ref, watch } from 'vue'
import { onBeforeRouteLeave, useRoute } from 'vue-router'
import axios from 'axios'
import { get, http } from '../api'
import { session, refreshSession, sessionError, login } from '../session'

const Writer = defineAsyncComponent(() => import('../components/Writer.vue'))
type Kind = 'NOTE' | 'MEMO'
interface ImageFile { id:number; originalName:string; url:string }
interface Summary {
  id: number; kind: Kind; title: string | null; state: 'DRAFT' | 'PUBLISHED'; updatedAt: string
}
interface Draft {
  attachments?: ImageFile[]
  id?: number; kind: Kind; slug?: string; title: string; bodyMd: string; category: string
  pinned: boolean; summary: string; entryDate: string; tags: string
}
const route = useRoute()
const list = ref<Summary[]>([])
const total = ref(0)
const page = ref(1)
const kindFilter = ref('')
const stateFilter = ref('')
const uploadInput = ref<HTMLInputElement>()
const importInput = ref<HTMLInputElement>()
const edit = ref<Draft>()
const saved = ref('')
const dirty = computed(() => !!edit.value && saved.value !== JSON.stringify(edit.value))
const message = ref('')
const busy = ref(false)
const publishedUrl = ref('')
const base = '/admin/posts'

async function run(task: () => Promise<void>) {
  if (busy.value) return
  busy.value = true
  publishedUrl.value = ''
  message.value = ''
  try { await task() }
  catch (e) {
    message.value = (axios.isAxiosError(e) && e.response?.data?.message) || '操作未完成，请稍后重试。'
  } finally { busy.value = false }
}
async function refresh() {
  const data = await get<{items:Summary[]; total:number}>(base,{
    page:page.value, kind:kindFilter.value || undefined, state:stateFilter.value || undefined,
  })
  list.value = data.items
  total.value = data.total
}
watch(() => session.value?.owner, owner => { if (owner) run(refresh) }, { immediate:true })

function select(draft?: Draft) {
  edit.value = draft
  saved.value = JSON.stringify(draft) || ''
}
function create(kind: Kind) {
  publishedUrl.value = ''
  message.value = ''
  select({ kind, title:'', bodyMd:'', pinned:false, category:'', summary:'', tags:'', entryDate:'' })
}
function open(item: Summary) {
  run(async () => {
    const data = await get<Omit<Draft,'tags'> & { tags:string[] }>(base+'/'+item.id)
    select({ ...data, tags:data.tags.join('，') })
  })
}
function chooseFile(event: Event, markdown: boolean) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (file.size > (markdown ? 1 : 10) * 1024 * 1024) {
    message.value = markdown ? 'Markdown 文件不能超过 1 MiB' : '图片不能超过 10 MiB'
    return
  }
  run(async () => {
    const form = new FormData()
    form.append('file',file)
    if (markdown) {
      const { data } = await http.post(base+'/import',form)
      select({ ...data.data, tags:data.data.tags.join('，') })
      message.value = '已导入为草稿。原文件中的图片请重新上传。'
      return
    }
    const d = edit.value
    if (!d?.id) return
    const { data } = await http.post(base+'/'+d.id+'/attachments',form,{ timeout:30000 })
    const image: ImageFile = data.data
    d.attachments = [...(d.attachments || []),image]
    insert(image)
  })
}
function insert(image:ImageFile) {
  if (edit.value) edit.value.bodyMd += '\n\n![图片](' + image.url + ')\n'
}
function remove(image:ImageFile) {
  const d = edit.value
  if (!d?.id || !confirm('从草稿中永久删除这张图片？')) return
  run(async () => {
    const changed = dirty.value
    await http.delete('/admin/attachments/'+image.id)
    d.attachments = d.attachments?.filter(file => file.id !== image.id)
    if (!changed) saved.value = JSON.stringify(d)
    message.value = '图片已删除'
  })
}
function save(publish = false) {
  const d = edit.value
  if (!d) return
  if (d.kind === 'NOTE' && !d.title.trim()) { message.value = '请填写笔记标题'; return }
  if (publish && !d.bodyMd.trim()) { message.value = '发布前请填写正文'; return }
  run(async () => {
    const snapshot = { ...d }
    const body = {
      bodyMd:d.bodyMd, entryDate:d.entryDate || null,
      tags:[...new Set(d.tags.split(/[,，]/).map(t => t.trim()).filter(Boolean))],
      ...(d.kind === 'NOTE' && {title:d.title, category:d.category?.trim() || null, summary:d.summary || null, pinned:d.pinned}),
    }
    const value = d.id ? await http.put(base+'/'+d.id, body) : await http.post(base, { kind:d.kind, ...body })
    d.id = value.data.data.id
    d.slug = value.data.data.slug
    // 以提交时的正文作为快照，保留等待响应期间的修改提示。
    saved.value = JSON.stringify({ ...snapshot, id:d.id, slug:d.slug })
    if (publish && dirty.value) {
      message.value = '保存时正文发生了变化，请确认后重新发布。'
      return
    }
    if (publish) {
      await http.post(base+'/'+d.id+'/publish')
      publishedUrl.value = d.kind === 'NOTE' ? '/notes/' + d.slug : '/memos'
      select()
      stateFilter.value = ''
      kindFilter.value = ''
      page.value = 1
      await refresh()
    }
    message.value = publish ? '已发布' : '草稿已保存'
  })
}
function mutate(item: Summary) {
  const withdraw = item.state === 'PUBLISHED'
  if (!confirm(withdraw ? '撤回后访客将无法阅读。继续吗？' : '永久删除这篇草稿？')) return
  run(async () => {
    if (withdraw) await http.post(base+'/'+item.id+'/withdraw')
    else await http.delete(base+'/'+item.id)
    if ((!withdraw || stateFilter.value === 'PUBLISHED') && list.value.length === 1 && page.value > 1) page.value--
    await refresh()
    message.value = withdraw ? '已撤回为草稿，可以继续编辑。' : '已删除'
  })
}
function logout() {
  run(async () => {
    await http.post('/logout')
    list.value = []
    await refreshSession()
  })
}
const canLeave = () => !busy.value && (!dirty.value || confirm('还有未保存的修改，确定离开？'))
onBeforeRouteLeave(canLeave)
function close() { if (canLeave()) { select(); run(refresh) } }
function warn(e: BeforeUnloadEvent) { if (dirty.value) e.preventDefault() }
window.addEventListener('beforeunload',warn)
onUnmounted(() => window.removeEventListener('beforeunload',warn))
</script>

<template>
  <section class="blog-admin" :aria-busy="busy">
    <h1 v-if="session?.loginEnabled || session?.owner">{{ edit ? (edit.kind === 'NOTE' ? '写笔记' : '写随记') : '写作后台' }}</h1>
    <p v-if="sessionError">无法获取登录状态。<button @click="refreshSession">重试</button></p>
    <p v-else-if="!session">正在读取登录状态…</p>
    <template v-else-if="!session.loginEnabled && !session.owner">
      <p>此页面暂不可用。</p>
      <RouterLink to="/notes">返回笔记 →</RouterLink>
    </template>
    <template v-else-if="!session.owner">
      <p v-if="route.query.login">登录未完成，请确认使用的是博主的 GitHub 账号。</p>
      <button class="primary" @click="login">使用 GitHub 登录</button>
      <RouterLink to="/notes">返回笔记 →</RouterLink>
    </template>
    <template v-else>
      <p v-if="message" role="status">{{ message }} <RouterLink v-if="publishedUrl" :to="publishedUrl">查看发布内容 →</RouterLink></p>
      <fieldset v-if="edit" :disabled="busy">
        <div class="admin-actions">
          <button @click="close">← 列表</button>
          <small>{{ busy ? '处理中…' : dirty ? '有未保存修改' : edit.id ? '已保存' : '新草稿' }} · 正文 {{ edit.bodyMd.length }} 字符</small>
          <button @click="save()">保存草稿</button>
          <button class="primary" @click="save(true)">发布</button>
        </div>
        <template v-if="edit.kind === 'NOTE'">
          <label>标题<input v-model="edit.title" maxlength="160"></label>
          <label>摘要<input v-model="edit.summary" maxlength="360"></label>
        </template>
        <div class="admin-actions">
          <label v-if="edit.kind === 'NOTE'">分类<input v-model="edit.category" maxlength="48"></label>
          <label>标签<input v-model="edit.tags" placeholder="用逗号分隔"></label>
          <label>日期<input v-model="edit.entryDate" type="date"></label>
          <label v-if="edit.kind === 'NOTE'"><input v-model="edit.pinned" type="checkbox"> 置顶</label>
        </div>
        <div class="admin-actions">
          <input ref="uploadInput" hidden type="file" accept="image/png,image/jpeg,image/webp" @change="chooseFile($event,false)">
          <button :disabled="!edit.id" @click="uploadInput?.click()">上传图片</button>
          <small v-if="!edit.id">请先保存草稿，再上传图片。</small>
          <small v-else>PNG、JPEG 或 WebP，单张最大 10 MiB。上传后插入文末，请保存正文。</small>
        </div>
        <div v-for="file in edit.attachments" :key="file.id" class="post-row">
          <img :src="'/api/v1/admin/attachments/'+file.id" :alt="file.originalName" width="64" height="48" style="object-fit:contain">
          <div>{{ file.originalName }}</div>
          <button @click="insert(file)">插入</button>
          <button @click="remove(file)">删除图片</button>
        </div>
        <Writer v-model="edit.bodyMd" :images="edit.attachments?.map(file=>file.url) ?? []" @save="save()" />
      </fieldset>
      <fieldset v-else :disabled="busy">
        <div class="admin-actions">
          <button class="primary" @click="create('NOTE')">新建笔记</button>
          <button @click="create('MEMO')">新建随记</button>
          <input ref="importInput" hidden type="file" accept=".md" @change="chooseFile($event,true)">
          <button @click="importInput?.click()">导入 Markdown</button>
          <button @click="logout">退出登录</button>
        </div>
        <div class="admin-actions">
          <select v-model="kindFilter" aria-label="按类型筛选" @change="page=1; run(refresh)">
            <option value="">全部类型</option><option value="NOTE">笔记</option><option value="MEMO">随记</option>
          </select>
          <select v-model="stateFilter" aria-label="按状态筛选" @change="page=1; run(refresh)">
            <option value="">全部状态</option><option value="DRAFT">草稿</option><option value="PUBLISHED">已发布</option>
          </select>
        </div>
        <small v-if="total">共 {{ total }} 条 · 第 {{ page }} / {{ Math.ceil(total/10) }} 页 · 已发布内容需先撤回才能修改</small>
        <p v-if="!list.length && !busy">暂无内容</p>
        <div v-for="item in list" :key="item.id" class="post-row">
          <div>{{ item.title || '随记 · '+item.id }}<br>
            <small>{{ item.state === 'DRAFT' ? '草稿' : '已发布' }} · {{ new Date(item.updatedAt).toLocaleDateString() }}</small>
          </div>
          <a v-if="item.kind === 'NOTE'" :href="'/api/v1/admin/posts/'+item.id+'/export'" download>导出</a>
          <button v-if="item.state === 'DRAFT'" @click="open(item)">编辑</button>
          <button @click="mutate(item)">{{ item.state === 'DRAFT' ? '删除' : '撤回' }}</button>
        </div>
        <div class="admin-actions">
          <button v-if="page>1" @click="page--; run(refresh)">上一页</button>
          <button v-if="page*10<total" @click="page++; run(refresh)">下一页</button>
        </div>
      </fieldset>
    </template>
  </section>
</template>
<style scoped>
.blog-admin { max-width: 62rem; margin: 0 auto; line-height:1.8; padding:0 1rem 5rem }
.blog-admin h1 { font-size:1.9rem; margin-bottom:1.3rem }
.blog-admin fieldset { border:0; padding:0; min-width:0 }
.blog-admin p { margin:1rem 0 }
.admin-actions,.post-row { display:flex; flex-wrap:wrap; gap:.7rem; align-items:center; padding:.8rem 0 }
.post-row { border-bottom:1px solid var(--color-line) }
.post-row div { flex:1; overflow-wrap:anywhere }
.post-row small,.blog-admin label { color:var(--color-muted) }
.admin-actions label { flex:1 1 10rem }
.blog-admin label { display:block; margin:.45rem 0 }
.blog-admin input:not([type=checkbox]),.blog-admin button { background:var(--color-paper); border:1px solid var(--color-line); border-radius:.5rem; font:inherit; color:var(--color-text); padding:.3rem .8rem }
.blog-admin input:not([type=checkbox]) { width:100%; display:block; box-sizing:border-box }
.blog-admin button { cursor:pointer }
.blog-admin button:disabled { opacity:.6; cursor:default }
.blog-admin input[hidden] { display:none }
.blog-admin select { padding:.4rem; border:1px solid var(--color-line); background:var(--color-paper); color:var(--color-text); border-radius:.45rem }
.blog-admin button:hover { border-color:var(--color-accent) }
.blog-admin .primary { background:var(--color-accent); color:var(--color-page) }
.blog-admin[aria-busy=true] fieldset { pointer-events:none; opacity:.7 }
</style>
