<script setup lang="ts">
import { MdEditor } from 'md-editor-v3'
import 'md-editor-v3/lib/style.css'
import createDOMPurify from 'dompurify'
import { onUnmounted, ref } from 'vue'
const body = defineModel<string>({required:true})
defineEmits(['save'])
const dark = ref(document.documentElement.dataset.theme === 'dark')
const observer = new MutationObserver(() => { dark.value = document.documentElement.dataset.theme === 'dark' })
observer.observe(document.documentElement,{attributes:true,attributeFilter:['data-theme']})
onUnmounted(() => observer.disconnect())
const props = defineProps<{images:string[]}>()
const purifier = createDOMPurify(window)
purifier.addHook('afterSanitizeAttributes', node => {
  if (node.tagName !== 'IMG') return
  const src = node.getAttribute('src') || ''
  if (props.images.includes(src)) node.setAttribute('src',src.replace('/attachments/','/admin/attachments/'))
  else node.remove()
})
const sanitize = (html:string) => purifier.sanitize(html,{
  USE_PROFILES:{html:true}, FORBID_TAGS:['style','video','audio','form','source','track'], FORBID_ATTR:['style','srcset'],
})
</script>
<template>
  <MdEditor v-model="body" :theme="dark ? 'dark' : 'light'" :sanitize="sanitize"
    no-mermaid no-katex no-highlight no-prettier no-upload-img no-echarts no-img-zoom-in :preview="false"
    :toolbars="['bold','italic','title','quote','unorderedList','orderedList','code','link','revoke','next','preview','pageFullscreen']"
    @on-save="$emit('save')" />
</template>
