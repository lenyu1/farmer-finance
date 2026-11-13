import { reactive } from 'vue'

export const toastState = reactive({ list: [] })

let seed = 0

export function toast(message, type = 'info', duration = 2400) {
  const id = ++seed
  toastState.list.push({ id, message, type })
  setTimeout(() => {
    const i = toastState.list.findIndex((t) => t.id === id)
    if (i > -1) toastState.list.splice(i, 1)
  }, duration)
}
