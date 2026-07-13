import type { ChatMessageVo } from '@/api/chat/types';
import { defineStore } from 'pinia';
import { getChatList } from '@/api';
import { useUserStore } from './user';

export const useChatStore = defineStore(
  'chat',
  () => {
    const userStore = useUserStore();

    const avatar = computed(() => {
      const userInfo = userStore.userInfo;
      return userInfo?.avatar || 'https://avatars.githubusercontent.com/u/32251822?s=96&v=4';
    });

    const isDeepThinking = ref<boolean>(false);
    const setDeepThinking = (value: boolean) => {
      isDeepThinking.value = value;
    };

    const knowledgeId = ref<string>('');
    const setKnowledgeId = (id: string) => {
      knowledgeId.value = id;
    };

    const chatMap = ref<Record<string, Record<string, any[]>>>({});
    const lastActiveChatId = ref<string>('');
    const lastActiveUserId = ref<string>('');
    const isInNewChatMode = ref<boolean>(false);

    const getCurrentUserId = () => String(userStore.userInfo?.userId || '');

    const normalizeChatId = (id: string) => {
      const value = String(id || '').trim();
      if (!value || value === 'undefined' || value === 'null') {
        return '';
      }
      return value;
    };

    const setLastActiveChatId = (id: string) => {
      const normalizedId = normalizeChatId(id);
      if (!normalizedId) {
        return;
      }
      lastActiveChatId.value = normalizedId;
      lastActiveUserId.value = getCurrentUserId();
    };

    const enterNewChatMode = () => {
      isInNewChatMode.value = true;
      lastActiveChatId.value = '';
      lastActiveUserId.value = getCurrentUserId();
    };

    const exitNewChatMode = () => {
      isInNewChatMode.value = false;
    };

    const getLastActiveChatId = () => {
      if (isInNewChatMode.value) {
        return '';
      }

      const currentId = normalizeChatId(lastActiveChatId.value);
      if (!currentId) {
        return '';
      }

      const currentUserId = getCurrentUserId();
      if (lastActiveUserId.value && currentUserId && lastActiveUserId.value !== currentUserId) {
        return '';
      }

      return currentId;
    };

    const getUserChatMap = () => {
      const uid = getCurrentUserId() || 'guest';
      if (!chatMap.value[uid]) {
        chatMap.value[uid] = {};
      }
      return chatMap.value[uid];
    };

    const createNewLocalChatId = () => {
      const uid = getCurrentUserId() || 'guest';
      const id = `local_${uid}_${Date.now()}`;
      getUserChatMap()[id] = [];
      setLastActiveChatId(id);
      return id;
    };

    const setLocalChatMap = (id: string, data: any[]) => {
      const normalizedId = normalizeChatId(id);
      if (!normalizedId) {
        return;
      }
      getUserChatMap()[normalizedId] = [...(data || [])];
    };

    const getChatMapById = (id: string) => {
      const normalizedId = normalizeChatId(id);
      if (!normalizedId) {
        return [];
      }
      return getUserChatMap()[normalizedId] || [];
    };

    const setChatMap = (id: string, data: ChatMessageVo[]) => {
      const normalizedId = normalizeChatId(id);
      if (!normalizedId) {
        return;
      }

      getUserChatMap()[normalizedId] = data?.map((item: ChatMessageVo, index: number) => {
        const isUser = item.role === 'user';
        const originalContent = String(item.content ?? '');

        const thinkContent = extractThkContent(originalContent);
        const afterThinkContent = extractThkContentAfter(originalContent);

        const messageKey = Number.isFinite(Number(item.id)) ? Number(item.id) : index;

        return {
          ...item,
          key: messageKey,
          placement: isUser ? 'end' : 'start',
          isMarkdown: !isUser,
          role: isUser ? 'user' : 'system',
          avatar: isUser
            ? avatar.value
            : 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png',
          avatarSize: '32px',
          typing: false,
          reasoning_content: thinkContent,
          thinkingStatus: 'end',
          content: afterThinkContent,
          thinlCollapse: false,
          noStyle: !isUser,
        };
      });
      setLastActiveChatId(normalizedId);
    };

    const extractMessageRows = (res: any): ChatMessageVo[] => {
      if (Array.isArray(res)) {
        return res;
      }

      if (Array.isArray(res?.rows)) {
        return res.rows;
      }

      if (Array.isArray(res?.data)) {
        return res.data;
      }

      if (Array.isArray(res?.data?.rows)) {
        return res.data.rows;
      }

      if (Array.isArray(res?.result?.rows)) {
        return res.result.rows;
      }

      return [];
    };

    const requestChatList = async (sessionId: string) => {
      if (!userStore.token)
        return;
      try {
        const res = await getChatList({
          sessionId,
          userId: userStore.userInfo?.userId as number,
        });

        const rows = extractMessageRows(res);
        const cachedRows = getChatMapById(sessionId);
        if (rows.length > 0 || cachedRows.length === 0) {
          setChatMap(sessionId, rows);
        }
      }
      catch (error) {
        console.error('getChatList:', error);
      }
    };

    function extractThkContent(content: string = '') {
      if (!content) {
        return '';
      }

      const regex = /<think>(.*?)<\/think>/s;
      const matchResult = content.match(regex);
      return matchResult?.[1] ?? '';
    }

    function extractThkContentAfter(content: string = '') {
      if (!content) {
        return '';
      }

      if (!content.includes('</think>')) {
        return content;
      }

      const thinkEndIdx = content.indexOf('</think>');
      if (thinkEndIdx === -1) {
        return content;
      }

      return content.substring(thinkEndIdx + 8);
    }

    const resetChat = () => {
      const uid = getCurrentUserId() || 'guest';
      chatMap.value[uid] = {};
      lastActiveChatId.value = '';
      lastActiveUserId.value = '';
      isInNewChatMode.value = false;
    };

    return {
      chatMap,
      setChatMap,
      setLocalChatMap,
      getChatMapById,
      requestChatList,
      lastActiveChatId,
      isInNewChatMode,
      setLastActiveChatId,
      getLastActiveChatId,
      enterNewChatMode,
      exitNewChatMode,
      createNewLocalChatId,
      isDeepThinking,
      setDeepThinking,
      knowledgeId,
      setKnowledgeId,
      resetChat,
    };
  },
  {
    persist: true,
  },
);
