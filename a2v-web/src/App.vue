<template>
  <router-view v-if="route.meta.layout === 'blank'" />
  <AppLayout v-else>
    <router-view />
  </AppLayout>
</template>

<script setup>
import { useRoute } from 'vue-router'
import AppLayout from '@/components/layout/AppLayout.vue'

const route = useRoute()
</script>
