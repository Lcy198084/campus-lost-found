import { ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchChatUnread } from '../api/messages'
import { TOKEN_KEY } from '../api/http'

export const useChatStore = defineStore('chat', () => {
  const unread = ref(0)
  let timer: number | undefined

  async function refreshUnread() {
    if (!localStorage.getItem(TOKEN_KEY)) {
      unread.value = 0
      return
    }
    try {
      const res = await fetchChatUnread()
      unread.value = res.count
    } catch {
      unread.value = 0
    }
  }

  function startPolling() {
    stopPolling()
    refreshUnread()
    timer = window.setInterval(refreshUnread, 20000)
  }

  function stopPolling() {
    if (timer !== undefined) {
      window.clearInterval(timer)
      timer = undefined
    }
  }

  function reset() {
    unread.value = 0
  }

  return { unread, refreshUnread, startPolling, stopPolling, reset }
})
