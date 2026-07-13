<!-- 每个回话对应的聊天内容 -->
<script setup lang="ts">
import type { AnyObject } from 'typescript-api-pro';
import type { BubbleProps } from 'vue-element-plus-x/types/Bubble';
import type { BubbleListInstance } from 'vue-element-plus-x/types/BubbleList';
import type { FilesCardProps } from 'vue-element-plus-x/types/FilesCard';
import type { ThinkingStatus } from 'vue-element-plus-x/types/Thinking';
import { nextTick, onBeforeUnmount } from 'vue';
import { Sender } from 'vue-element-plus-x';
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router';
import { get_session } from '@/api';
import { normalizeChatErrorText, send } from '@/api/chat';
import { getKnowledgeList, getWorkflowList } from '@/api/chat';
import DeviceSelect from '@/components/DeviceSelect/index.vue';
import FilesSelect from '@/components/FilesSelect/index.vue';
import { useChatStore } from '@/stores/modules/chat';
import { useFilesStore } from '@/stores/modules/files';
import { useModelStore } from '@/stores/modules/model';
import { useSessionStore } from '@/stores/modules/session';
import { useUserStore } from '@/stores/modules/user';
import { codeXRender } from '@/utils/markdownRenderers';

type MessageItem = BubbleProps & {
  key: number;
  role: 'ai' | 'user' | 'system';
  avatar: string;
  thinkingStatus?: ThinkingStatus;
  thinlCollapse?: boolean;
  reasoning_content?: string;
  class?: string;
};
const copyIconMap = ref<Record<number, string>>({}); // 记录每条消息的复制按钮图标
const editingMessageKeys = ref<number[]>([]); // 跟踪多个编辑中的消息
const editedContents = ref<Record<number, string>>({}); // 存储每条消息的临时编辑内容

const route = useRoute();
const router = useRouter();
const chatStore = useChatStore();
const modelStore = useModelStore();
const filesStore = useFilesStore();
const sessionStore = useSessionStore();
const userStore = useUserStore();

// 用户头像
const avatar = computed(() => {
  const userInfo = userStore.userInfo;
  return userInfo?.avatar || 'https://avatars.githubusercontent.com/u/32251822?s=96&v=4';
});

const inputValue = ref('');
const senderRef = ref<InstanceType<typeof Sender> | null>(null);
const bubbleItems = ref<MessageItem[]>([]);
const bubbleListRef = ref<BubbleListInstance | null>(null);
const defaultAssistantContent = '';
const typingTimerMap = new Map<number, ReturnType<typeof setTimeout>>();
const NEW_CHAT_PLACEHOLDER = '这是一个新的本地会话，当前还没有历史消息。你可以直接输入开始对话。';
const NEW_CHAT_PLACEHOLDER_KEYWORD = '这是一个新的本地会话';

const getCurrentRouteChatId = () => {
  return String(route.params?.id || '');
};

const isLocalOnlyChatId = (id: string) => {
  return id === 'not_login' || id.startsWith('local_');
};

function syncCurrentChatCache() {
  const routeId = getCurrentRouteChatId();
  if (!routeId) {
    return;
  }
  chatStore.setLocalChatMap(routeId, bubbleItems.value as any[]);
  chatStore.setLastActiveChatId(routeId);
}

function normalizeMessageItem(item: any, index: number): MessageItem {
  const role = item?.role === 'user' ? 'user' : 'system';
  const key = Number.isFinite(Number(item?.key))
    ? Number(item.key)
    : Number.isFinite(Number(item?.id))
      ? Number(item.id)
      : index;

  return {
    ...item,
    key,
    role,
    placement: role === 'user' ? 'end' : 'start',
    isMarkdown: role !== 'user',
    avatar: role === 'user'
      ? avatar.value
      : 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png',
    avatarSize: item?.avatarSize || '32px',
    content: String(item?.content ?? ''),
    reasoning_content: String(item?.reasoning_content ?? ''),
    thinlCollapse: Boolean(item?.thinlCollapse),
    thinkingStatus: item?.thinkingStatus || 'end',
    noStyle: role !== 'user',
    loading: Boolean(item?.loading),
    streaming: Boolean(item?.streaming),
  } as MessageItem;
}

function normalizeMessageList(list: any[]): MessageItem[] {
  if (!Array.isArray(list)) {
    return [];
  }
  return list
    .map((item, index) => normalizeMessageItem(item, index))
    .filter((item) => {
      const text = String(item.content || '').trim();
      if (!text) {
        return false;
      }
      return text !== NEW_CHAT_PLACEHOLDER && !text.includes(NEW_CHAT_PLACEHOLDER_KEYWORD);
    });
}

function buildSessionFallbackMessages(rawContent: string): MessageItem[] {
  const text = String(rawContent || '').trim();
  if (!text) {
    return [];
  }

  const toMessage = (item: any, index: number): MessageItem => {
    const role = item?.role === 'user' ? 'user' : 'system';
    const content = String(item?.content ?? item?.message ?? '');
    return {
      key: index,
      role,
      placement: role === 'user' ? 'end' : 'start',
      isMarkdown: role !== 'user',
      avatar: role === 'user'
        ? avatar.value
        : 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png',
      avatarSize: '32px',
      content,
      reasoning_content: '',
      thinkingStatus: 'end',
      thinlCollapse: false,
      noStyle: role !== 'user',
      loading: false,
      streaming: false,
    } as MessageItem;
  };

  try {
    const parsed = JSON.parse(text);
    if (Array.isArray(parsed)) {
      return parsed.map((item, index) => toMessage(item, index)).filter(item => item.content);
    }

    if (Array.isArray(parsed?.messages)) {
      return parsed.messages.map((item: any, index: number) => toMessage(item, index)).filter((item: MessageItem) => item.content);
    }

    if (typeof parsed?.content === 'string' && parsed.content.trim()) {
      return [toMessage({ role: 'system', content: parsed.content }, 0)];
    }
  }
  catch {
    // sessionContent 可能不是 JSON，直接当普通文本展示
  }

  return [toMessage({ role: 'system', content: text }, 0)];
}

// 推理和联网开关状态
const isReasoningEnabled = ref(false);
const isWebSearchEnabled = ref(false);

// 知识库列表配置
const knowledgeList = ref<any[]>([]);

const workflowList = ref<any[]>([
  {
    id: 1,
    name: '工作流1',
  },
]);
const isWorkflowApiEnabled = import.meta.env.VITE_ENABLE_WORKFLOW === 'true';

// 知识库弹窗状态
const knowledgePopoverRef = ref();
const isKnowledgePopoverVisible = ref(false);
const selectedKnowledgeId = ref<string>('');
const selectedKnowledgeName = ref<string>('知识库');
const isWorkflowVisible = ref(false);
const selectedWorkflowName = ref<string>('工作流');

const workflowParams = ref<AnyObject>({
  pageSize: 10,
  currentPage: 1,
});

const workFlowRunner = ref<AnyObject>({});
const reSumeRunner = ref<AnyObject>({});

// 是否正在加载
const isWorkflowLoading = ref(false);
// 是否还有更多数据
const hasMoreWorkflows = ref(true);

const isResume = ref(false);

// Sender 右侧交互状态：默认回复渲染完成后不再保持“进行中”
const forceStopSenderLoading = ref(false);
const senderLoading = computed(() => isLoading.value && !forceStopSenderLoading.value);

const isLoading = ref(false);
let abortController: AbortController | null = null;
const cancel = () => {
  abortController?.abort();
  isLoading.value = false;
};

function chooseWorkflowItem(item: any) {
  isWorkflowVisible.value = true;
  selectedWorkflowName.value = item.title;
  workFlowRunner.value.uuid = item.uuid;
  const nodes = [...item.nodes];
  const user_inputs = nodes[0].inputConfig.user_inputs[0];
  const inputsObj = {
    uuid: nodes[0].uuid,
    name: user_inputs.name,
    required: user_inputs.required,
    content: {
      title: user_inputs.title,
      value: '',
      type: user_inputs.type,
    },
  };

  workFlowRunner.value.inputs = [inputsObj];
  isResume.value = false;
  reSumeRunner.value = {};

  console.log('workFlowRunner', workFlowRunner.value);
}

function toggleWorkflowVisible() {
  if (!isWorkflowApiEnabled) {
    ElMessage.info('工作流功能暂未开放');
    return;
  }

  isWorkflowVisible.value = !isWorkflowVisible.value;
}

// 监听滚动事件
function handleScroll(event: Event) {
  const target = event.target as HTMLElement;
  const { scrollTop, scrollHeight, clientHeight } = target;

  // 判断是否滚动到底部
  if (
    scrollTop + clientHeight >= scrollHeight - 10
    && !isWorkflowLoading.value
    && hasMoreWorkflows.value
  ) {
    loadWorkflowList(true); // 加载更多
  }
}

// 加载工作流列表
async function loadWorkflowList(isLoadMore = false) {
  if (!isWorkflowApiEnabled) {
    hasMoreWorkflows.value = false;
    return;
  }

  if (isWorkflowLoading.value || !hasMoreWorkflows.value)
    return; // 防止重复请求或无数据时继续加载
  isWorkflowLoading.value = true;
  try {
    const response = await getWorkflowList(workflowParams.value);
    console.log('工作流列表:', response);
    if (response?.data && response.data?.records && Array.isArray(response.data.records)) {
      const newRecords = response.data.records;

      if (isLoadMore) {
        // 追加数据
        workflowList.value = [...workflowList.value, ...newRecords];
      }
      else {
        // 替换数据（首次加载）
        workflowList.value = newRecords;
      }

      // 更新分页参数
      workflowParams.value.currentPage += 1;

      // 判断是否还有更多数据
      hasMoreWorkflows.value = response.data.total > workflowList.value.length;
    }
    else {
      // 如果返回数据为空或格式不正确，标记为无更多数据
      hasMoreWorkflows.value = false;
    }
  }
  catch (error) {
    console.error('Failed to load workflow list:', error);
    hasMoreWorkflows.value = false; // 出错时也停止加载
  }
  finally {
    isWorkflowLoading.value = false;
  }
}
// 加载知识库列表
async function loadKnowledgeList() {
  try {
    const response = await getKnowledgeList();
    const list = response?.data ?? response?.rows;
    if (Array.isArray(list)) {
      knowledgeList.value = list.map((item: any) => ({
        id: String(item.id),
        name: item.title ?? item.name,
        icon: 'Document',
      }));
    }
  }
  catch (error) {
    console.error('Failed to load knowledge list:', error);
  }
}

// 插入知识库标签
function insertKnowledgeTag(knowledgeId: string) {
  const knowledge = knowledgeList.value.find(k => k.id === knowledgeId);
  if (knowledge) {
    selectedKnowledgeId.value = knowledgeId;
    selectedKnowledgeName.value = knowledge.name;
    chatStore.setKnowledgeId(knowledgeId);
    // 关闭弹窗
    knowledgePopoverRef.value?.hide();
  }
}

// 清除知识库选择
function clearKnowledgeSelection() {
  selectedKnowledgeId.value = '';
  selectedKnowledgeName.value = '知识库';
  chatStore.setKnowledgeId('');
}

// 从 localStorage 恢复推理状态
onMounted(async () => {
  bubbleItems.value.forEach((item) => {
    copyIconMap.value[item.key] = 'CopyDocument';
  });
  const enableThinking = localStorage.getItem('enableThinking');
  if (enableThinking === 'true') {
    isReasoningEnabled.value = true;
    localStorage.removeItem('enableThinking');
  }
  const enableInternet = localStorage.getItem('enableInternet');
  if (enableInternet === 'true') {
    isWebSearchEnabled.value = true;
    localStorage.removeItem('enableInternet');
  }
  const isWorkflow = localStorage.getItem('isWorkflowVisible');
  if (isWorkflowApiEnabled && isWorkflow === 'true') {
    isWorkflowVisible.value = true;
  }
  localStorage.removeItem('isWorkflowVisible');

  const workFlowRunnerStr = localStorage.getItem('workFlowRunner');
  if (workFlowRunnerStr) {
    const workFlowRunnerObj = JSON.parse(workFlowRunnerStr);
    workFlowRunner.value = { ...workFlowRunnerObj };
    localStorage.removeItem('workFlowRunner');
  }

  const selectedWorkflowNameStr = localStorage.getItem('selectedWorkflowName');
  if (selectedWorkflowNameStr) {
    selectedWorkflowName.value = selectedWorkflowNameStr;
    localStorage.removeItem('selectedWorkflowName');
  }

  if (!isWorkflowApiEnabled) {
    isWorkflowVisible.value = false;
    selectedWorkflowName.value = '工作流';
    workFlowRunner.value = {};
  }

  // 加载知识库列表
  await loadKnowledgeList();

  await loadWorkflowList();

  // 从 store 中同步知识库选择状态
  if (chatStore.knowledgeId) {
    const knowledge = knowledgeList.value.find(k => k.id === chatStore.knowledgeId);
    if (knowledge) {
      selectedKnowledgeId.value = chatStore.knowledgeId;
      selectedKnowledgeName.value = knowledge.name;
    }
  }
});

// 记录进入思考中
let isThinking = false;

// 逐字打印队列（需在 watch immediate 前初始化）
const charQueue: string[] = [];
let isTyping = false;
let typingTimer: ReturnType<typeof setTimeout> | null = null;

function resetTypingQueue() {
  charQueue.length = 0;
  isTyping = false;
  if (typingTimer) {
    clearTimeout(typingTimer);
    typingTimer = null;
  }
}

async function waitForTypingQueueToDrain(timeoutMs = 4000) {
  const start = Date.now();
  while ((isTyping || charQueue.length > 0) && Date.now() - start < timeoutMs) {
    await new Promise(resolve => setTimeout(resolve, 20));
  }
}

onBeforeUnmount(() => {
  resetTypingQueue();
});

onBeforeRouteLeave((_to, _from, next) => {
  const isGoingToNewChat
    = _to.name === 'chat'
      && String((_to.query as Record<string, any> | undefined)?.newChat || '') === '1';

  if (!isGoingToNewChat && !chatStore.isInNewChatMode) {
    syncCurrentChatCache();
  }
  resetTypingQueue();
  next();
});

watch(
  () => route.params?.id,
  async (_id_) => {
    resetTypingQueue();

    if (chatStore.isInNewChatMode) {
      router.replace({
        name: 'chat',
        query: {
          newChat: '1',
        },
      });
      return;
    }

    if (!_id_) {
      return;
    }

    const routeId = `${_id_}`;
    chatStore.setLastActiveChatId(routeId);

    const rawLocalCache = chatStore.getChatMapById(routeId);
    const localCache = normalizeMessageList(rawLocalCache);
    if (Array.isArray(rawLocalCache) && rawLocalCache.length !== localCache.length) {
      chatStore.setLocalChatMap(routeId, localCache as any[]);
    }
    if (localCache.length) {
      bubbleItems.value = localCache;
      setTimeout(() => {
        bubbleListRef.value?.scrollToBottom();
      }, 350);
    }
    else if (!isLocalOnlyChatId(routeId)) {
      await chatStore.requestChatList(routeId);
      const remoteOrCache = normalizeMessageList(chatStore.getChatMapById(routeId));
      if (remoteOrCache.length) {
        bubbleItems.value = remoteOrCache;
      }
      else {
        // 消息列表接口为空时，回退到会话详情中的 sessionContent
        let targetSession = sessionStore.currentSession;
        if (!targetSession || String(targetSession.id || '') !== routeId) {
          try {
            const detail = await get_session(routeId);
            if (detail?.data) {
              sessionStore.setCurrentSession(detail.data);
              targetSession = detail.data;
            }
          }
          catch (error) {
            console.error('get_session fallback failed:', error);
          }
        }

        const fallbackMessages = buildSessionFallbackMessages(String(targetSession?.sessionContent ?? ''));
        bubbleItems.value = fallbackMessages;
        if (fallbackMessages.length) {
          syncCurrentChatCache();
        }
      }

      setTimeout(() => {
        bubbleListRef.value?.scrollToBottom();
      }, 350);
    }
    else {
      bubbleItems.value = [];
    }

    // 如果本地有发送内容 ，则直接发送
    const v = localStorage.getItem('chatContent');
    if (v) {
      // 发送消息
      setTimeout(() => {
        startSSE(v);
      }, 350);

      localStorage.removeItem('chatContent');
    }
  },
  { immediate: true, deep: true },
);

// 封装错误处理逻辑
function handleError(err: any) {
  console.error('Fetch error:', err);
  const message = normalizeChatErrorText(err?.message ?? err);
  ElMessage.error(message);
  const lastMessage = bubbleItems.value[bubbleItems.value.length - 1];
  if (lastMessage && lastMessage.role !== 'user' && !lastMessage.content)
    lastMessage.content = message;
}

async function startSSE(chatContent: string) {
  const workflowEnabled = isWorkflowApiEnabled && isWorkflowVisible.value;
  forceStopSenderLoading.value = false;
  let pendingCommanderContent = '';
  if (workflowEnabled && !Object.prototype.hasOwnProperty.call(workFlowRunner.value, 'inputs')) {
    ElMessage.error('请选择工作流！');
    return;
  }
  try {
    abortController = new AbortController();
    isLoading.value = true;

    inputValue.value = '';
    addMessage(chatContent, true);
    addMessage('', false);

    bubbleListRef.value?.scrollToBottom();
    syncCurrentChatCache();
    await nextTick();

    const lastUserMessage = bubbleItems.value.filter((item: any) => item.role === 'user').pop();

    // 处理工作流模式下json数据拼接
    if (workflowEnabled) {
      workFlowRunner.value.inputs[0].content.value = chatContent;
    }

    if (isResume.value) {
      reSumeRunner.value.feedbackContent = chatContent;
    }
    const sseStream = send({
      model: modelStore.currentModelInfo.modelName ?? '',
      content: lastUserMessage?.content ?? '',
      sessionId: !isLocalOnlyChatId(String(route.params?.id || '')) ? String(route.params?.id) : undefined,
      enableThinking: isReasoningEnabled.value,
      enableInternet: isWebSearchEnabled.value,
      knowledgeId: chatStore.knowledgeId || undefined,
      workFlowRunner: workflowEnabled ? workFlowRunner.value : undefined,
      reSumeRunner: isResume.value ? reSumeRunner.value : undefined,
      isResume: isResume.value,
      enableWorkFlow: workflowEnabled,
    }, abortController?.signal || undefined);

    for await (const token of sseStream) {
      if (!token || token === '[DONE]')
        break;
      try {
        const parsed = JSON.parse(token);
        const content = parsed.content ?? parsed.choices?.[0]?.delta?.content ?? '';
        const commanderContent = parsed.commander ? JSON.stringify({ commander: parsed.commander }) : '';
        const reasoning = parsed.reasoning_content ?? parsed.choices?.[0]?.delta?.reasoning_content ?? '';
        if (reasoning) {
          const lastMessage = bubbleItems.value[bubbleItems.value.length - 1];
          if (lastMessage) {
            lastMessage.thinkingStatus = 'thinking';
            lastMessage.loading = true;
            lastMessage.thinlCollapse = true;
            lastMessage.reasoning_content += reasoning;
            bubbleItems.value = [...bubbleItems.value];
          }
        }
        if (content)
          handleContentChunk(content.replace(/\\n/g, '\n'));
        else if (commanderContent)
          pendingCommanderContent = commanderContent;
      }
      catch {
        handleContentChunk(token.replace(/\\n/g, '\n'));
      }
      await new Promise(resolve => setTimeout(resolve, 0));
    }

    if (pendingCommanderContent) {
      await waitForTypingQueueToDrain();
      const lastMessage = bubbleItems.value[bubbleItems.value.length - 1];
      if (lastMessage) {
        if (lastMessage.loading)
          lastMessage.loading = false;
        if (lastMessage.content && !lastMessage.content.endsWith('\n'))
          lastMessage.content += '\n';
        lastMessage.content += pendingCommanderContent;
        bubbleItems.value = [...bubbleItems.value];
        bubbleListRef.value?.scrollToBottom();
        syncCurrentChatCache();
      }
    }
  }
  catch (err) {
    handleError(err);
  }
  finally {
    isLoading.value = false;

    if (bubbleItems.value.length) {
      const lastMessage = bubbleItems.value[bubbleItems.value.length - 1];
      lastMessage.typing = false;
      lastMessage.loading = false;
      lastMessage.streaming = false;
      lastMessage.thinkingStatus = 'end';
      forceStopSenderLoading.value = true;
      isThinking = false;
      syncCurrentChatCache();
    }
  }
}


async function typeAssistantReply(replyText: string) {
  const lastMessage = bubbleItems.value[bubbleItems.value.length - 1];
  if (!lastMessage) {
    return;
  }

  lastMessage.content = '';
  // 接口返回后先结束思考状态，再进入打字机输出
  lastMessage.loading = false;
  lastMessage.thinkingStatus = 'end';
  await new Promise(resolve => setTimeout(resolve, 120));

  // 打字机速度 每次输出的字符数|每次间隔ms
  const typeStep = 1;
  const typeInterval = 20;

  for (let i = 0; i < replyText.length; i += typeStep) {
    const nextEnd = Math.min(i + typeStep, replyText.length);
    lastMessage.content = replyText.slice(0, nextEnd);
    bubbleItems.value = [...bubbleItems.value];
    bubbleListRef.value?.scrollToBottom();
    await new Promise(resolve => setTimeout(resolve, typeInterval));
  }

  lastMessage.loading = false;
  lastMessage.thinkingStatus = 'end';
  lastMessage.typing = false;
  syncCurrentChatCache();
}

function parseCommandFromReply(reply: string) {
  const jsonMatch = reply.match(/\{[\s\S]*\}$/);
  if (!jsonMatch) {
    return;
  }
  try {
    const jsonObj = JSON.parse(jsonMatch[0]);
    if (jsonObj?.commander) {
      console.log('解析到的灯光参数：', jsonObj.commander);
    }
  }
  catch (error) {
    console.error('解析 JSON 失败：', error);
  }
}

// 封装数据处理逻辑
function handleDataChunk(chunk: AnyObject | string): boolean {
  // 调试：打印收到的数据
  console.log('[SSE] 收到 chunk:', chunk, 'type:', typeof chunk);

  try {
    // 处理字符串格式的 SSE 数据
    let dataObj: AnyObject | null = null;
    let eventType = '';

    if (typeof chunk === 'string') {
      // 忽略连接状态事件（格式为 :connected 或 :disconnected）
      if (chunk === ':connected' || chunk === ':disconnected') {
        console.log('[SSE] 连接状态:', chunk);
        return false;
      }

      // 解析 SSE 格式: event:xxx\ndata:{...}
      const lines = chunk.split('\n');
      for (const line of lines) {
        if (line.startsWith('event:')) {
          eventType = line.substring(6).trim();
        }
        else if (line.startsWith('data:')) {
          const jsonStr = line.substring(5).trim();
          try {
            dataObj = JSON.parse(jsonStr);
          }
          catch {
            console.warn('[SSE] JSON 解析失败:', jsonStr);
          }
        }
      }

      // 处理完成事件
      if (eventType === 'done' || dataObj?.done === true) {
        console.log('[SSE] 流结束');
        return true; // 返回 true 表示结束
      }

      // 使用解析后的数据对象
      if (dataObj && eventType === 'content') {
        const content = dataObj.content || '';
        if (content) {
          forceStopSenderLoading.value = false;
          handleContentChunk(content);
        }
        // 处理推理内容
        const reasoningContent = dataObj.reasoning_content || '';
        if (reasoningContent) {
          forceStopSenderLoading.value = false;
          const lastMessage = bubbleItems.value[bubbleItems.value.length - 1];
          if (lastMessage) {
            lastMessage.thinkingStatus = 'thinking';
            lastMessage.loading = true;
            lastMessage.thinlCollapse = true;
            lastMessage.reasoning_content += reasoningContent;
            bubbleItems.value = [...bubbleItems.value];
          }
        }
      }
    }
    else if (typeof chunk === 'object' && chunk !== null) {
      // 处理对象格式（兼容 OpenAI 格式）
      const reasoningChunk = chunk?.choices?.[0]?.delta?.reasoning_content;
      if (reasoningChunk) {
        forceStopSenderLoading.value = false;
        const lastMessage = bubbleItems.value[bubbleItems.value.length - 1];
        if (lastMessage) {
          lastMessage.thinkingStatus = 'thinking';
          lastMessage.loading = true;
          lastMessage.thinlCollapse = true;
          lastMessage.reasoning_content += reasoningChunk;
          bubbleItems.value = [...bubbleItems.value];
        }
      }

      const parsedChunk = chunk?.choices?.[0]?.delta?.content;
      if (parsedChunk) {
        handleContentChunk(parsedChunk);
      }

      // 处理直接的 content 字段
      const directContent = chunk?.content;
      if (directContent) {
        handleContentChunk(directContent);
      }
    }
  }
  catch (err) {
    console.error('解析数据时出错:', err);
  }

  return false;
}

function typeChars(lastIndex: number, text: string) {
  for (const ch of text) charQueue.push(ch);
  if (isTyping) return;
  isTyping = true;
  const tick = () => {
    if (!charQueue.length) {
      isTyping = false;
      typingTimer = null;
      syncCurrentChatCache();
      return;
    }

    const msg = bubbleItems.value[lastIndex];
    if (!msg) {
      isTyping = false;
      typingTimer = null;
      return;
    }

    msg.content += charQueue.shift()!;
    bubbleItems.value[lastIndex] = { ...msg };
    bubbleItems.value = [...bubbleItems.value];
    bubbleListRef.value?.scrollToBottom();

    if (!charQueue.length) {
      isTyping = false;
      typingTimer = null;
      syncCurrentChatCache();
      return;
    }

    typingTimer = setTimeout(tick, 30);
  };
  typingTimer = setTimeout(tick, 30);
}

/**
 * 处理内容片段
 */
function handleContentChunk(content: string) {
  const lastIndex = bubbleItems.value.length - 1;
  const lastMessage = bubbleItems.value[lastIndex];
  if (!lastMessage) {
    return;
  }

  // 第一个 chunk 到来时关闭 loading，让 Bubble 显示内容
  if (lastMessage.loading && !isThinking) {
    lastMessage.loading = false;
  }

  let currentText = content;

  // 1. 处理 <think 标签之前的内容
  if (!isThinking && currentText.includes('<think')) {
    const thinkIdx = currentText.indexOf('<think');
    if (thinkIdx > 0) {
      const beforeThink = currentText.substring(0, thinkIdx);
      lastMessage.content += beforeThink;
    }
    currentText = currentText.substring(thinkIdx + 7);
    isThinking = true;
    lastMessage.thinkingStatus = 'thinking';
    lastMessage.loading = true;
    lastMessage.thinlCollapse = true;
  }

  // 2. 处理 </think 标签及之前的内容
  if (isThinking && currentText.includes('</think')) {
    const thinkEndIdx = currentText.indexOf('</think');
    if (thinkEndIdx > 0) {
      const thinkContent = currentText.substring(0, thinkEndIdx);
      lastMessage.reasoning_content += thinkContent;
    }
    currentText = currentText.substring(thinkEndIdx + 8);
    isThinking = false;
    lastMessage.thinkingStatus = 'end';
    lastMessage.loading = false;
  }

  // 3. 处理剩余内容
  if (currentText) {
    if (isThinking) {
      lastMessage.reasoning_content += currentText;
      bubbleItems.value[lastIndex] = { ...lastMessage };
      bubbleItems.value = [...bubbleItems.value];
    } else {
      // 逐字显示
      typeChars(lastIndex, currentText);
      return;
    }
  }

  bubbleItems.value[lastIndex] = { ...lastMessage };
  bubbleItems.value = [...bubbleItems.value];
  bubbleListRef.value?.scrollToBottom();
  syncCurrentChatCache();
}

// 中断请求
async function cancelSSE() {
  cancel();
  resetTypingQueue();

  typingTimerMap.forEach((timer) => {
    clearTimeout(timer);
  });
  typingTimerMap.clear();
  // 结束最后一条消息打字状态
  if (bubbleItems.value.length) {
    const lastMessage = bubbleItems.value[bubbleItems.value.length - 1];
    lastMessage.typing = false;
    lastMessage.loading = false;
    lastMessage.thinkingStatus = 'end';
    forceStopSenderLoading.value = true;
  }
  syncCurrentChatCache();
}
function copyToClipboard(text: string, key: number) {
  navigator.clipboard
    .writeText(text)
    .then(() => {
      // 更新当前消息的图标为打钩
      copyIconMap.value[key] = 'Check';

      // 延迟恢复原始图标
      setTimeout(() => {
        copyIconMap.value[key] = 'CopyDocument';
      }, 2000);
    })
    .catch((err) => {
      console.error('复制失败:', err);
      ElMessage.error('复制失败，请手动复制');
    });
}

// 添加消息 - 维护聊天记录
function addMessage(message: string, isUser: boolean) {

  const i = bubbleItems.value.length;
  const shouldTypeDefaultContent = !isUser && !message && !!defaultAssistantContent;
  const targetContent = shouldTypeDefaultContent ? defaultAssistantContent : message;
  const obj: MessageItem = {
    key: i,
    avatar: isUser
      ? avatar.value
      : 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png',
    avatarSize: '32px',
    role: isUser ? 'user' : 'system',
    placement: isUser ? 'end' : 'start',
    isMarkdown: !isUser,
    loading: !isUser,
    streaming: !isUser,
    content: shouldTypeDefaultContent ? '' : targetContent,
    reasoning_content: '',
    thinkingStatus: 'start',
    thinlCollapse: false,
    noStyle: !isUser,
  };
  bubbleItems.value.push(obj);
  syncCurrentChatCache();

  if (!shouldTypeDefaultContent) {
    return;
  }

  const typeStep = 2;
  const typeInterval = 30;

  const typeNext = () => {
    const currentMessage = bubbleItems.value.find(item => item.key === i);
    if (!currentMessage) {
      return;
    }

    const start = currentMessage.content.length;
    const nextEnd = Math.min(start + typeStep, targetContent.length);
    currentMessage.content = targetContent.slice(0, nextEnd);
    bubbleItems.value = [...bubbleItems.value];
    bubbleListRef.value?.scrollToBottom();

    if (nextEnd >= targetContent.length) {
      currentMessage.loading = false;
      currentMessage.thinkingStatus = 'end';
      isThinking = false;
      syncCurrentChatCache();
      forceStopSenderLoading.value = true;
      typingTimerMap.delete(i);
      return;
    }

    const timer = setTimeout(typeNext, typeInterval);
    typingTimerMap.set(i, timer);
  };

  const timer = setTimeout(typeNext, typeInterval);
  typingTimerMap.set(i, timer);
}

// 展开收起 事件展示
function handleChange(_payload: { value: boolean; status: ThinkingStatus }) {}

function handleDeleteCard(_item: FilesCardProps, index: number) {
  filesStore.deleteFileByIndex(index);
}

// 编辑消息
function startEditing(item: MessageItem) {
  if (!editingMessageKeys.value.includes(item.key)) {
    editingMessageKeys.value.push(item.key); // 将消息 key 加入编辑列表
    editedContents.value[item.key] = item.content || ''; // 初始化编辑内容
  }
  // ⭐ 关键：关闭 Bubble 样式
  item.noStyle = true;
  item.class = 'editing-bubble'; // ⭐ 新增
}

// Cancel editing and revert to original content
function cancelEditingByKey(key: number) {
  const item = bubbleItems.value.find(i => i.key === key);
  if (item) {
    item.noStyle = false; // 恢复气泡
    item.class = '';
  }
  editingMessageKeys.value = editingMessageKeys.value.filter(k => k !== key);
  delete editedContents.value[key];
}

// Send edited message as a new chat message
function sendMessageByKey(key: number) {
  const newContent = editedContents.value[key];
  if (newContent) {
    // addMessage(newContent, true);
    startSSE(newContent);
    cancelEditingByKey(key);
  }
}
function handleCreateNewChat() {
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
      sessionStore.createSessionBtn();
    })
    .catch(() => {
      // 用户取消，不执行新对话
    });
}

watch(
  () => filesStore.filesList.length,
  (val) => {
    if (val > 0) {
      nextTick(() => {
        senderRef.value?.openHeader();
      });
    }
    else {
      nextTick(() => {
        senderRef.value?.closeHeader();
      });
    }
  },
);
</script>

<template>
  <div class="chat-with-id-container">
    <div class="chat-warp">
      <!-- 默认测试图表 - 始终显示在头部 -->
      <!-- <div class="default-chart-wrapper">
        <EchartsRenderer
          :selfProps="{
            code: DEFAULT_CHART_CONFIG,
            width: '100%',
            height: '500px',
            theme: 'dark',
            title: '✅ ECharts 组件状态正常 - 可以接收后端图表数据'
          }"
        />
      </div> -->

      <BubbleList ref="bubbleListRef" :list="bubbleItems" max-height="calc(100vh - 240px)">
        <template #header="{ item }">
          <Thinking
            v-if="item.reasoning_content"
            v-model="item.thinlCollapse"
            :content="item.reasoning_content"
            :status="item.thinkingStatus"
            class="thinking-chain-warp"
            @change="handleChange"
          />
        </template>

        <template #content="{ item }">
          <!-- chat 内容走 markdown，流式时用纯文本避免 XMarkdown 防抖 -->
          <template v-if="item.role === 'system' || item.role === 'assistant' || item.role === 'ai'">
            <div v-if="item.streaming" class="markdown-body" style="white-space:pre-wrap">{{ item.content }}</div>
            <XMarkdown
              v-else
              :markdown="item.content"
              :code-x-render="codeXRender"
              class="markdown-body"
              :themes="{ light: 'github-light', dark: 'github-dark' }"
              default-theme-mode="dark"
            />
          </template>
          <!-- user 内容 纯文本 -->
          <div v-if="item.content && item.role === 'user'" class="userContent">
            <div class="user-bubble" :class="{ editing: editingMessageKeys.includes(item.key) }">
              <template v-if="!editingMessageKeys.includes(item.key)">
                <div class="user-content">
                  {{ item.content }}
                </div>
              </template>

              <template v-else>
                <div class="edit-card">
                  <el-input
                    v-model="editedContents[item.key]"
                    type="textarea"
                    autosize
                    class="edit-input"
                  />
                  <div class="edit-actions">
                    <el-button size="small" @click="cancelEditingByKey(item.key)">
                      取消
                    </el-button>
                    <el-button type="primary" size="small" @click="sendMessageByKey(item.key)">
                      发送
                    </el-button>
                  </div>
                </div>
              </template>
            </div>

            <div v-if="!editingMessageKeys.includes(item.key)" class="copy-button-container">
              <el-tooltip content="复制" placement="bottom">
                <el-button
                  class="copy-btn"
                  :icon="copyIconMap[item.key] || 'CopyDocument'"
                  size="small"
                  @click="copyToClipboard(item.content, item.key)"
                />
              </el-tooltip>
              <el-tooltip content="编辑" placement="bottom">
                <el-button class="copy-btn" icon="Edit" size="small" @click="startEditing(item)" />
              </el-tooltip>
            </div>
          </div>
        </template>
      </BubbleList>

      <div class="sender-wrapper">
        <!-- 新对话按钮 - 紧贴输入框左上角 -->
        <div class="new-chat-btn" @click="handleCreateNewChat">
          <el-icon class="btn-icon">
            <Plus />
          </el-icon>
          <span class="btn-text">新对话</span>
        </div>

        <Sender
          ref="senderRef"
          v-model="inputValue"
          class="chat-defaul-sender"
          :auto-size="{
            maxRows: 6,
            minRows: 2,
          }"
          variant="updown"
          clearable
          allow-speech
          :loading="senderLoading"
          @submit="startSSE"
          @cancel="cancelSSE"
        >
          <template #header>
            <div class="sender-header p-12px pt-6px pb-0px">
              <Attachments
                :items="filesStore.filesList"
                :hide-upload="true"
                @delete-card="handleDeleteCard"
              >
                <template #prev-button="{ show, onScrollLeft }">
                  <div
                    v-if="show"
                    class="prev-next-btn left-8px flex-center w-22px h-22px rounded-8px border-1px border-solid border-[rgba(0,0,0,0.08)] c-[rgba(0,0,0,.4)] hover:bg-#f3f4f6 bg-#fff font-size-10px"
                    @click="onScrollLeft"
                  >
                    <el-icon>
                      <ArrowLeftBold />
                    </el-icon>
                  </div>
                </template>

                <template #next-button="{ show, onScrollRight }">
                  <div
                    v-if="show"
                    class="prev-next-btn right-8px flex-center w-22px h-22px rounded-8px border-1px border-solid border-[rgba(0,0,0,0.08)] c-[rgba(0,0,0,.4)] hover:bg-#f3f4f6 bg-#fff font-size-10px"
                    @click="onScrollRight"
                  >
                    <el-icon>
                      <ArrowRightBold />
                    </el-icon>
                  </div>
                </template>
              </Attachments>
            </div>
          </template>
          <template #prefix>
            <div class="flex-1 flex items-center gap-8px flex-none w-fit overflow-hidden">
              <!-- 推理和联网按钮 -->
              <div class="feature-buttons">
                <div
                  class="feature-btn"
                  :class="{ active: isReasoningEnabled }"
                  @click="isReasoningEnabled = !isReasoningEnabled"
                >
                  <el-icon class="feature-icon">
                    <Operation />
                  </el-icon>
                  <span class="feature-text">推理</span>
                </div>
                <div
                  class="feature-btn"
                  :class="{ active: isWebSearchEnabled }"
                  @click="isWebSearchEnabled = !isWebSearchEnabled"
                >
                  <el-icon class="feature-icon">
                    <ChromeFilled />
                  </el-icon>
                  <span class="feature-text">联网</span>
                </div>

                <el-popover
                  ref="knowledgePopoverRef"
                  placement="top-start"
                  :width="280"
                  trigger="click"
                  :disabled="!isWorkflowApiEnabled"
                  popper-class="knowledge-popover"
                >
                  <template #default>
                    <div class="knowledge-list-container">
                      <div class="knowledge-list" @scroll="handleScroll">
                        <div
                          v-for="item in workflowList"
                          :key="item.id"
                          class="knowledge-item"
                          :class="{ 'is-selected': selectedWorkflowName === item.title }"
                          @click="chooseWorkflowItem(item)"
                        >
                          <div class="item-name">
                            {{ item.title }}
                          </div>
                        </div>
                        <!-- 加载提示 -->
                        <div v-if="isWorkflowLoading" class="loading-tip">
                          加载中...
                        </div>
                      </div>
                    </div>
                  </template>
                  <template #reference>
                    <div
                      class="feature-btn"
                      :class="{ active: isWorkflowVisible }"
                      @click="toggleWorkflowVisible"
                    >
                      <el-icon class="feature-icon">
                        <SetUp />
                      </el-icon>
                      <span class="feature-text">{{ selectedWorkflowName }}</span>
                    </div>
                  </template>
                </el-popover>
              </div>
            </div>
          </template>
        </Sender>
      </div>
    </div>
  </div>
</template>

<style scoped lang="scss">
/* 编辑时去掉气泡样式 */
.user-bubble.editing {
  background: transparent !important;
  padding: 0;
}
:deep(.editing-bubble.el-bubble) {
  display: flex !important;
  width: 100% !important;
  justify-content: flex-start !important;
}

:deep(.editing-bubble .el-bubble__content) {
  flex: 1 !important;
  max-width: none !important;
  width: 100% !important;
}

/* 编辑卡片 */
.edit-card {
  width: 500px;
  box-sizing: border-box;
  border: 1px solid #dcdfe6;
  border-radius: 16px;
  padding: 12px;
  background: #ffffff;
  transition: all 0.2s ease;
}

/* textarea 样式 */
.edit-input :deep(.el-textarea__inner) {
  border: none !important;
  box-shadow: none !important;
  background: transparent !important;
  resize: none;
  padding: 0;
  font-size: 14px;
}

/* 按钮区域 */
.edit-actions {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
  gap: 4px;
}

.copy-button-container {
  position: absolute;
  bottom: -28px;
  right: -10px;
  // opacity: 0;
  transform: translateY(10px);
  transition: all 0.3s ease;
  pointer-events: none;
  display: flex;
  justify-content: flex-end;

  .copy-btn {
    width: 24px;
    height: 24px;
    padding: 0;
    font-size: 16px;
    // background-color: #ffffff;
    cursor: pointer;
    pointer-events: auto;
    // float: right;
    border: none !important;
    color: #91949a;
    :deep(svg) {
      stroke-width: 3 !important;
    }

    &:hover {
      border-radius: 50%;
      transition: background-color 0.2s;
      background-color: #f1efef;
    }
  }
}
.chat-with-id-container {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 100%;
  max-width: 800px;
  height: 100%;
  .chat-warp {
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    width: 100%;
    height: calc(100vh - 60px);

    // 默认图表样式
    .default-chart-wrapper {
      padding: 12px;
      border-bottom: 1px solid rgba(0, 0, 0, 0.08);
      background: linear-gradient(
        135deg,
        rgba(84, 112, 198, 0.02) 0%,
        rgba(84, 112, 198, 0.01) 100%
      );
    }

    .thinking-chain-warp {
      margin-bottom: 12px;
    }

    // Sender 输入框包装器
    .sender-wrapper {
      position: relative;
      width: 100%;

      // 新对话按钮 - 紧贴输入框左上角
      .new-chat-btn {
        position: absolute;
        top: -40px;
        left: 0;
        z-index: 10;
        display: inline-flex;
        gap: 6px;
        align-items: center;
        padding: 6px 12px;
        cursor: pointer;
        user-select: none;
        background-color: #ffffff;
        border: 1px solid rgb(0 0 0 / 10%);
        border-radius: 16px;
        box-shadow: 0 1px 2px rgb(0 0 0 / 5%);
        transition: all 0.2s ease;
        &:hover {
          background-color: rgb(0 87 255 / 4%);
          border-color: rgb(0 87 255 / 20%);
          box-shadow: 0 2px 4px rgb(0 87 255 / 10%);
          .btn-icon {
            color: #0057ff;
          }
        }
        .btn-icon {
          width: 16px;
          height: 16px;
          font-size: 16px;
          color: rgb(0 0 0 / 65%);
          transition: color 0.2s ease;
        }
        .btn-text {
          font-size: 13px;
          font-weight: 500;
          color: rgb(0 0 0 / 85%);
        }
      }
    }

    // 推理和联网按钮样式
    .feature-buttons {
      display: flex;
      gap: 8px;
      margin-left: 8px;
      .feature-btn {
        display: flex;
        gap: 4px;
        align-items: center;
        padding: 6px 12px;
        cursor: pointer;
        user-select: none;
        background-color: transparent;
        border: 1px solid rgb(0 0 0 / 10%);
        border-radius: 16px;
        transition: all 0.2s ease;
        &:hover {
          background-color: rgb(0 0 0 / 4%);
          border-color: rgb(0 0 0 / 15%);
        }
        &.active {
          background-color: rgb(0 87 255 / 8%);
          border-color: rgb(0 87 255 / 30%);
          .feature-icon {
            color: #0057ff;
          }
          .feature-text {
            color: #0057ff;
          }
        }
        .feature-icon {
          width: 16px;
          height: 16px;
          font-size: 16px;
          color: rgb(0 0 0 / 65%);
          transition: color 0.2s ease;
        }
        .feature-text {
          font-size: 13px;
          font-weight: 500;
          color: rgb(0 0 0 / 85%);
          transition: color 0.2s ease;
        }
      }
    }

    // 知识库按钮样式 (参考 Element Plus 风格)
    .knowledge-btn {
      display: flex;
      gap: 6px;
      align-items: center;
      justify-content: center;
      height: 32px;
      padding: 0 14px;
      cursor: pointer;
      user-select: none;
      background-color: #fff;
      border: 1px solid #dcdfe4;
      border-radius: 4px;
      font-size: 14px;
      font-weight: 500;
      color: #606266;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
      position: relative;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;

      &::before {
        content: "";
        position: absolute;
        top: 0;
        left: 0;
        right: 0;
        bottom: 0;
        background: linear-gradient(
          135deg,
          transparent 0%,
          rgba(255, 255, 255, 0.2) 50%,
          transparent 100%
        );
        opacity: 0;
        transition: opacity 0.3s ease;
        pointer-events: none;
      }

      &:hover {
        color: #409eff;
        border-color: #c6e2ff;
        background-color: #f0f9ff;

        .knowledge-icon {
          color: #409eff;
        }

        &::before {
          opacity: 1;
        }
      }

      &:active {
        color: #0c5cff;
        border-color: #409eff;
        background-color: #e6f7ff;
        transform: scale(0.98);
      }

      .knowledge-icon {
        width: 16px;
        height: 16px;
        font-size: 16px;
        color: #909399;
        transition: color 0.3s ease;
        flex-shrink: 0;
      }

      .knowledge-text {
        font-size: 13px;
        font-weight: 500;
        color: inherit;
        transition: color 0.3s ease;
        max-width: 120px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }
  :deep() {
    .el-bubble-list {
      padding-top: 24px;
    }
    .el-bubble {
      padding: 0 12px;
      padding-bottom: 24px;
    }
    .el-typewriter {
      overflow: hidden;
      border-radius: 12px;
    }
    .user-content {
      // 换行
      white-space: pre-wrap;
      font-weight: 600;
      color: #303133;
      letter-spacing: 0.2px;
    }
    .markdown-body {
      background-color: transparent;
      width: auto;
      max-width: none;
      overflow: visible;
    }
    .markdown-elxLanguage-header-div {
      top: -25px !important;
    }

    // xmarkdown 样式
    .elx-xmarkdown-container {
      padding: 8px 4px;
      width: 100%;
      overflow: visible;
    }

    // 知识库 Popover 弹窗样式
    .knowledge-popover {
      box-shadow: 0 3px 12px rgba(0, 0, 0, 0.15);
      border-radius: 4px;
      padding: 0 !important;

      .el-popper__arrow {
        display: none;
      }

      [role="tooltip"] {
        padding: 0;
      }
    }
  }
  .chat-defaul-sender {
    width: 100%;
    margin-bottom: 22px;
  }
}

// 知识库列表容器
.knowledge-list-container {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

// 知识库列表标题
.knowledge-list-header {
  padding: 12px 16px 8px;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  align-items: center;
  justify-content: space-between;

  span {
    flex: 1;
  }
}

// 知识库列表
.knowledge-list {
  display: flex;
  flex-direction: column;
  gap: 0;
  max-height: 300px;
  overflow-y: auto;

  // 知识库项目
  .knowledge-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 12px;
    cursor: pointer;
    user-select: none;
    background-color: transparent;
    border-radius: 4px;
    transition: all 0.2s ease;
    position: relative;

    // 项目前的颜色指示器
    &::before {
      content: "";
      position: absolute;
      left: 0;
      top: 0;
      bottom: 0;
      width: 3px;
      border-radius: 0 2px 2px 0;
      background-color: var(--knowledge-color, #0057ff);
      opacity: 0;
      transition: opacity 0.2s ease;
    }

    &:hover {
      background-color: #f5f7fa;

      .item-name {
        color: #409eff;

        :deep(.el-icon) {
          color: #409eff;
        }
      }
    }

    &.is-selected {
      background-color: #f0f9ff;
      border-left: 3px solid;
      padding-left: 9px;

      &::before {
        opacity: 0;
      }

      .item-name {
        color: #0057ff;
        font-weight: 500;

        :deep(.el-icon) {
          color: #0057ff;
        }

        .item-check {
          color: #0057ff;
          font-size: 16px;
        }
      }
    }

    // 项目名称
    .item-name {
      display: flex;
      align-items: center;
      gap: 8px;
      flex: 1;
      font-size: 13px;
      color: #606266;
      transition: all 0.2s ease;
      width: 100%;

      :deep(.el-icon) {
        width: 16px;
        height: 16px;
        font-size: 16px;
        color: #909399;
        flex-shrink: 0;
        transition: color 0.2s ease;
      }

      .item-check {
        margin-left: auto;
        flex-shrink: 0;
      }
    }
  }
}

.loading-tip {
  text-align: center;
  padding: 12px;
  font-size: 14px;
  color: #909399;
}

// 清除按钮
.clear-btn {
  padding: 4px 12px;
  height: auto;
  background-color: transparent;
  border: none;
  border-radius: 4px;
  font-size: 12px;
  color: #909399;
  cursor: pointer;
  user-select: none;
  transition: all 0.2s ease;
  flex-shrink: 0;

  &:hover {
    color: #f56c6c;
    background-color: #fef0f0;
  }

  &:active {
    color: #c81d1d;
    background-color: #fde2e2;
  }
}
</style>
