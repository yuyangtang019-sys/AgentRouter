import type { GetSessionListVO } from './types';
import { get } from '@/utils/request';

// 获取当前用户的模型列表
export function getModelList() {
  // todo zhongzheng 模型列表暂时返回空
  return null;
  // return get<GetSessionListVO[]>('/system/model/modelList').json();
}
