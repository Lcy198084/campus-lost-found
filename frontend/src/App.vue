<script setup lang="ts">
import { onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from './stores/auth'
import { useNotificationStore } from './stores/notification'

const auth = useAuthStore()
const notification = useNotificationStore()
const router = useRouter()
const route = useRoute()

function onUnauthorized() {
  auth.logoutLocal()
  notification.reset()
  notification.stopPolling()
  if (route.meta.requiresAuth) {
    router.replace({ name: 'login', query: { redirect: route.fullPath } })
  }
}

onMounted(() => {
  window.addEventListener('lf-unauthorized', onUnauthorized)
})

onUnmounted(() => {
  window.removeEventListener('lf-unauthorized', onUnauthorized)
})
</script>

<template>
  <RouterView />
</template>
