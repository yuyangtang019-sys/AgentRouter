<!-- 欢迎提示词 -->
<script setup lang="ts">
import { Typewriter } from 'vue-element-plus-x';
import { UserRoleEnum } from '@/api/user/types';
import { useTimeGreeting } from '@/hooks/useTimeGreeting';
import { useUserStore } from '@/stores';

const greeting = useTimeGreeting();
const userStore = useUserStore();

const displayName = computed(() => {
  if (userStore.userRole === UserRoleEnum.SUPER_ADMIN)
    return '小阳';
  return userStore.userInfo?.nickname || userStore.userInfo?.nickName || userStore.userInfo?.username || '';
});
const username = computed(() => (displayName.value ? `${displayName.value}，我是 AgentRouter 智能助手` : '我是 AgentRouter 智能助手'));
</script>

<template>
  <div
    class="welcome-text w-full flex flex-wrap items-center justify-center text-center text-lg font-semibold mb-32px mt-12px font-size-32px line-height-32px"
  >
    <Typewriter
      :content="`${greeting}好，${username}`"
      :typing="{
        step: 2,
        interval: 45,
      }"
      :is-fog="{
        bgColor: '#fff',
      }"
    />
  </div>
</template>

<style scoped lang="scss">
:deep {
  .typer-container {
    overflow: initial;
  }
}
</style>
