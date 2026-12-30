import { createApp, nextTick } from 'vue'
import { createRouter, createWebHistory } from 'vue-router'
import { site } from './site'
import App from './App.vue'
import Notes from './views/Notes.vue'
import Home from './views/Home.vue'
import { initReaderMode } from './daybook/reader-mode.9b244c6876.js'
import { initReadingControls } from './daybook/reading-controls.c134204843.js'
import './style.css'

declare global {
  interface Window {
    daybookCloseMobileOverlays?: (force?: boolean) => void
    daybookNavigateTo?: (path: string) => void
  }
}

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', component: Home, name: 'home', meta: { title: '首页' } },
    { path: '/notes', component: Notes, name: 'notes', meta: { title: '笔记' } },
    { path: '/notes/:slug', component: () => import('./views/Article.vue'), name: 'note', meta: { title: '笔记' } },
    { path: '/graph', component: () => import('./views/Graph.vue'), name: 'graph', meta: { title: '图谱' } },
    { path: '/archive', component: () => import('./views/Archive.vue'), name: 'archive', meta: { title: '归档' } },
    { path: '/calendar', component: () => import('./views/Calendar.vue'), name: 'calendar', meta: { title: '日历' } },
    { path: '/memos', component: () => import('./views/Memos.vue'), name: 'memos', meta: { title: '随记' } },
    { path: '/about', component: () => import('./views/About.vue'), name: 'about', meta: { title: '关于' } },
    ...(import.meta.env.MODE === 'pages-demo' ? [] : [
      { path: '/admin', component: () => import('./views/Admin.vue'), name: 'admin', meta: { title: '写作' } },
    ]),
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
  scrollBehavior: (to, _from, saved) => saved ?? (to.hash && document.getElementById(to.hash.slice(1))
    ? { el: to.hash } : { top: 0 }),
})

router.afterEach(async (to, from, failure) => {
  if (failure) return
  if (to.path !== from.path) document.dispatchEvent(new Event('daybook:before-swap'))
  window.daybookCloseMobileOverlays?.(true)
  const kind = String(to.name)
  const home = kind === 'home'
  document.title = to.meta.title + ' | ' + site.name
  document.body.className = home ? 'home-body' : (kind === 'notes' ? 'notes-list' : kind) + '-body page-body'
  document.body.dataset.pageKind = kind
  for (const name of ['home', 'pages']) {
    const link = document.querySelector<HTMLLinkElement>('[data-daybook-style="' + name + '"]')!
    link.media = (name === 'home') === home ? 'all' : 'not all'
  }
  for (const a of document.querySelectorAll<HTMLAnchorElement>('.nav-link, .drawer-nav-link[href]')) {
    if (a.pathname === to.path || (a.pathname === '/notes' && kind === 'note')) a.setAttribute('aria-current','page')
    else a.removeAttribute('aria-current')
  }
  await nextTick()
  document.dispatchEvent(new CustomEvent('daybook:page-load', { detail: { from: from.path } }))
})

// Let Vue Router handle Daybook's original links and sanitized Markdown links.
window.daybookNavigateTo = path => { void router.push(path) }
document.addEventListener('click', event => {
  const el = event.target as Element
  const privacy = document.querySelector<HTMLDialogElement>('#privacy-overlay')!
  if (el.closest('[data-privacy-close]')) privacy.close()
  if (el.closest('[data-privacy-open]')) { event.preventDefault(); privacy.showModal(); return }
  if (event.defaultPrevented || event.ctrlKey || event.altKey || event.shiftKey || event.metaKey || event.button) return
  const link = el.closest('a')
  if (link?.getAttribute('href')?.startsWith('#')) return
  if (link && !link.target && link.origin === location.origin && !link.hasAttribute('download') &&
      /^\/(?:notes|graph|about|memos|archive|calendar|admin|$)/.test(link.pathname)) {
    event.preventDefault()
    if (link.closest('#blog-search')) window.daybookCloseMobileOverlays?.()
    void router.push(link.pathname + link.search + link.hash)
  }
})
const logo = document.querySelector('[data-navigation-logo]')
if (logo) {
  logo.textContent = site.name
  logo.closest('a')?.setAttribute('aria-label', site.name)
}
initReaderMode()
document.addEventListener('daybook:page-load', initReadingControls)
createApp(App).use(router).mount('#app')
