import type { DictMap } from './types';
import { get } from '@/utils/request';

/**
 * 获取用户角色枚举
 * GET /api/dict/userRole → { code, msg, data: { "0": "超级管理员", "1": "管理员", "2": "普通用户" } }
 */
export function getUserRoleDict() {
  return get<DictMap>('/api/dict/userRole').json();
}
