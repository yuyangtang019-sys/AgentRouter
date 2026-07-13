import type { ChatMessageVo, GetChatListParams, SendDTO, workflowVo } from './types';
import { get, post } from '@/utils/request';
import { useUserStore } from '@/stores';

export function normalizeChatErrorText(value: unknown): string {
  const text = String(value ?? '').trim();
  const lower = text.toLowerCase();

  if (!text)
    return '外部模型服务调用失败，请稍后重试';

  if (lower.includes('help.aliyun.com') || lower.includes('dashscope') || lower.includes('aliyun'))
    return '当前模型配置未生效，请检查 provider 和 base_url';

  if (lower.includes('invalid_api_key') || lower.includes('incorrect api key') || lower.includes('unauthorized') || lower.includes('401'))
    return 'DeepSeek API Key 无效，请检查配置是否正确';

  if (lower.includes('base_url') || lower.includes('base url') || lower.includes('not found'))
    return 'DeepSeek base_url 配置错误，请检查是否为 https://api.deepseek.com';

  if (text.startsWith('[ERROR]')) {
    const message = text.replace(/^\[ERROR\]\s*/i, '').trim();
    return message || '外部模型服务调用失败，请稍后重试';
  }

  return text.length > 240 ? '外部模型服务调用失败，请稍后重试' : text;
}

// 发送消息（SSE 流式）
export async function* send(data: SendDTO, signal?: AbortSignal): AsyncGenerator<string> {
  const userStore = useUserStore();
  const baseURL = import.meta.env.VITE_API_URL || '';
  const token = userStore.token;
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    'ClientID': import.meta.env.VITE_CLIENT_ID,
    'Authorization': token ? `Bearer ${token}` : import.meta.env.VITE_CLIENT_ID,
  };
  const response = await fetch(`${baseURL}/api/chatLight/py/chat`, {
    method: 'POST',
    headers,
    signal,
    body: JSON.stringify({ message: data.content, knowledgeId: data.knowledgeId || undefined }),
  });
  if (!response.ok) {
    const errText = await response.text().catch(() => '');
    throw new Error(normalizeChatErrorText(errText || `HTTP ${response.status}`));
  }

  const contentType = response.headers.get('content-type') || '';
  console.log('[SSE] content-type:', contentType, 'transfer-encoding:', response.headers.get('transfer-encoding'));

  // 兼容普通 JSON 响应（非 SSE）
  if (contentType.includes('application/json')) {
    const json = await response.json().catch(() => null);
    const msg = json?.msg ?? json?.data ?? '';
    if (msg) {
      yield JSON.stringify({ content: normalizeChatErrorText(msg) });
    }
    return;
  }

  if (!response.body)
    return;

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buf = '';
  let yielded = false;
  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    buf += decoder.decode(value, { stream: true });
    const lines = buf.split('\n');
    buf = lines.pop() ?? '';
    for (const line of lines) {
      if (line.startsWith('data:')) {
        const chunk = line.slice(5).trim();
        if (chunk && chunk !== '[DONE]') {
          yielded = true;
          console.log('[SSE] yield chunk at', Date.now(), chunk.slice(0, 50));
          yield chunk.startsWith('[ERROR]')
            ? JSON.stringify({ content: normalizeChatErrorText(chunk) })
            : chunk;
        }
      }
    }
  }

  // 兜底：某些服务返回纯文本/单段JSON但不是 data: 格式
  const tail = buf.trim();
  if (!yielded && tail) {
    try {
      const json = JSON.parse(tail);
      const msg = json?.msg ?? json?.data ?? '';
      if (msg)
        yield JSON.stringify({ content: normalizeChatErrorText(msg) });
    }
    catch {
      yield JSON.stringify({ content: normalizeChatErrorText(tail) });
    }
  }
}

// 新增对应会话聊天记录
export function addChat(data: ChatMessageVo) {
  return post('/system/message', data).json();
}

// 获取当前会话的聊天记录
export function getChatList(params: GetChatListParams) {
  return get<ChatMessageVo[]>('/system/message/list', params).json();
}

// 获取知识库列表（从 smart_knowledge_entry 表）
export function getKnowledgeList() {
  return post('/api/smartKnowledgeEntry/findList', {}).json();
}

// 获取工作流列表
export function getWorkflowList(params: workflowVo) {
  // 将参数转换为查询字符串
  const queryString = new URLSearchParams(params as Record<string, string>).toString();
  // 拼接 URL
  const url = `/admin/workflow/search?${queryString}`;
  // 发送 POST 请求
  return post<workflowVo[]>(url, {}).json();
}
