import { ref } from 'vue'
import { get, http } from './api'

export interface Session { owner: boolean; loginEnabled: boolean; csrfToken: string }
export const session = ref<Session>()
export const sessionError = ref(false)
export async function refreshSession() {
  sessionError.value = false
  try {
    session.value = await get<Session>('/session')
    http.defaults.headers.common['X-CSRF-TOKEN'] = session.value.csrfToken
  } catch {
    session.value = undefined
    sessionError.value = true
  }
}
export function login() {
  const origin = import.meta.env.DEV ? 'http://localhost:8080' : ''
  location.assign(origin + '/oauth2/authorization/github')
}
