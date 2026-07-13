<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router';
import ChatDefaul from '@/pages/chat/layouts/chatDefaul/index.vue';
import ChatWithId from '@/pages/chat/layouts/chatWithId/index.vue';
import { useChatStore } from '@/stores/modules/chat';
import { useUserStore } from '@/stores/modules/user';

const route = useRoute();
const router = useRouter();
const chatStore = useChatStore();
const userStore = useUserStore();
const sessionId = computed(() => route.params?.id);

watch(
  () => [sessionId.value, userStore.token, route.query?.newChat, chatStore.lastActiveChatId],
  ([id, token, newChatFlag]) => {
    if (!token) {
      return;
    }

    if (chatStore.isInNewChatMode) {
      if (id || newChatFlag !== '1') {
        router.replace({
          name: 'chat',
          query: {
            newChat: '1',
          },
        });
      }
      return;
    }

    if (id || newChatFlag) {
      return;
    }

    const targetSessionId = chatStore.getLastActiveChatId();
    if (targetSessionId) {
      router.replace({
        name: 'chatWithId',
        params: {
          id: targetSessionId,
        },
      });
    }
  },
  { immediate: true },
);
</script>

<template>
  <div class="chat-container">
    <!-- 默认聊天页面 -->
    <ChatDefaul v-if="!sessionId" />
    <!-- 带id的聊天页面 -->
    <ChatWithId v-else />
  </div>
</template>

<style lang="scss" scoped>
.chat-container {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: calc(100% - 32px);
  height: 100%;
  padding: 0 16px;
  overflow-anchor: none;
}
</style>
