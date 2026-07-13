import type { SmartMenuTreeVo, SmartRoleMenuAssignParam } from './types';
import { get, post } from '@/utils/request';

/** 获取菜单权限树 */
export function getMenuTree() {
  return get<SmartMenuTreeVo[]>('/api/smartRolePerm/menus').json();
}

/** 获取角色已分配的菜单ID列表 */
export function getRoleMenuIds(roleType: number) {
  return get<number[]>(`/api/smartRolePerm/roleMenuIds?roleType=${roleType}`).json();
}

/** 保存角色菜单权限 */
export function assignRoleMenus(data: SmartRoleMenuAssignParam) {
  return post<void>('/api/smartRolePerm/assign', data).json();
}
