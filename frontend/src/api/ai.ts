import request from '@/utils/request'

export interface AiChatMessage {
  role: 'user' | 'assistant'
  content: string
}

export const aiApi = {
  chat: (data: { message: string; history?: AiChatMessage[] }) =>
    request.post<any, { reply: string; configured: boolean }>('/ai/chat', data)
}
