import type { PageParams, PageResult, SmartSysUserEntity } from './types';
import { post, put } from '@/utils/request';

/** 分页查询用户列表 */
export function getUserPage(data: PageParams<SmartSysUserEntity>) {
  return post<PageResult<SmartSysUserEntity>>('/api/smartSysUser/findPage', data).json();
}

/** 新增用户 */
export function addUser(data: SmartSysUserEntity) {
  return post<boolean>('/api/smartSysUser/add', data).json();
}

/** 修改用户 */
export function updateUser(data: SmartSysUserEntity) {
  return put<boolean>('/api/smartSysUser/update', data).json();
}
