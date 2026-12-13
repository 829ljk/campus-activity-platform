import { reactive, computed } from 'vue'

const stored = JSON.parse(localStorage.getItem('campus-user') || 'null')
const saved = stored?.token ? stored : null
export const store = reactive({ user: saved, toast: null })
export const isLoggedIn = computed(() => Boolean(store.user?.userId))
export function setUser(user) {
  store.user = user
  if (user) localStorage.setItem('campus-user', JSON.stringify(user))
  else localStorage.removeItem('campus-user')
}
let toastTimer
export function notify(message, type = 'success') {
  store.toast = { message, type }
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { store.toast = null }, 2800)
}

