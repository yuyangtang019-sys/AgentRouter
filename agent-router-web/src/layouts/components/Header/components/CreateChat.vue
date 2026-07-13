<!-- 添加新会话按钮 -->
<script setup lang="ts">
import { useSessionStore } from '@/stores/modules/session';

const sessionStore = useSessionStore();

/* 创建会话 开始 */
function handleCreatChat() {
  if (!sessionStore.currentSession)
    return;
  ElMessageBox.confirm('将开始新的对话，当前对话不会保留在列表中。', '确认创建新对话？', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
    confirmButtonClass: 'el-button--primary',
    cancelButtonClass: 'el-button--info',
    roundButton: true,
    autofocus: false,
  })
    .then(() => {
      // 创建会话, 跳转到默认聊天
      sessionStore.createSessionBtn();
    })
    .catch(() => {
      // 用户取消，不执行新对话
    });
}
/* 创建会话 结束 */
</script>

<template>
  <div
    class="create-chat-container flex-center flex-none p-6px pl-8px pr-8px c-#0057ff b-#0057ff b-rounded-12px border-1px hover:bg-#0057ff hover:c-#fff hover:b-#fff hover:cursor-pointer border-solid select-none"
    :class="{
      'is-disabled': !sessionStore.currentSession,
    }"
    @click="handleCreatChat"
  >
    <el-icon size="12" class="flex-center flex-none w-14px h-14px">
      <Plus />
    </el-icon>
    <span class="ml-4px font-size-14px font-700">新对话</span>
  </div>
</template>

<style scoped lang="scss">
.is-disabled {
  cursor: not-allowed;
  opacity: 0.5;
  &:hover {
    color: #0057ff;
    cursor: not-allowed;
    background-color: transparent;
    border-color: #0057ff;
    border-style: solid;
    transition: none;
  }
}
</style>
