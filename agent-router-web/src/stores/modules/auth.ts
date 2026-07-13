import type { SmartMenuTreeVo } from '@/api/rolePerm/types';
import { defineStore } from 'pinia';
import { getMenuTree, getRoleMenuIds } from '@/api/rolePerm';

// 权限状态管理
export const useAuthStore = defineStore('auth', () => {
  // null = 未加载, Set = 已加载（空 Set 表示无任何权限）
  const permittedRoutes = ref<Set<string> | null>(null);
  // null = 未加载, Set = 已加载的按钮权限标识集合
  const permittedPerms = ref<Set<string> | null>(null);

  /** 递归从菜单树中提取路由路径和按钮权限标识
   *  规则：节点自身在 allowedIds 中，或其任意后代在 allowedIds 中，则该节点路由可访问；
   *        节点自身在 allowedIds 中且为 F 类型按钮，则其 perms 加入按钮权限集合
   */
  function extractAll(menus: SmartMenuTreeVo[], allowedIds: Set<number>): { routes: Set<string>; perms: Set<string> } {
    const routes = new Set<string>();
    const perms = new Set<string>();

    const traverse = (menu: SmartMenuTreeVo): boolean => {
      const selfAllowed = allowedIds.has(menu.id);
      let childAllowed = false;
      if (menu.children) {
        for (const child of menu.children) {
          if (traverse(child))
            childAllowed = true;
        }
      }
      if (selfAllowed && menu.menuType === 'F' && menu.perms)
        perms.add(menu.perms);

      if (selfAllowed || childAllowed) {
        if (menu.path)
          routes.add(menu.path);
        return true;
      }
      return false;
    };

    for (const menu of menus)
      traverse(menu);

    return { routes, perms };
  }

  /** 根据当前用户角色加载可访问的菜单路由和按钮权限 */
  const requestAuthMenuList = async (roleType: number | undefined) => {
    if (roleType === undefined || roleType === null) {
      // 未登录或无角色，不限制菜单和按钮
      permittedRoutes.value = null;
      permittedPerms.value = null;
      return;
    }
    try {
      const [menuRes, idsRes] = await Promise.all([
        getMenuTree(),
        getRoleMenuIds(roleType),
      ]);
      const allMenus = menuRes?.data || [];
      const allowedIds = new Set<number>((idsRes?.data || []) as number[]);
      const { routes, perms } = extractAll(allMenus, allowedIds);
      permittedRoutes.value = routes;
      permittedPerms.value = perms;
    }
    catch {
      // 请求失败时不限制菜单，避免用户被锁死
      permittedRoutes.value = null;
      permittedPerms.value = null;
    }
  };

  /** 检查当前用户是否拥有某个按钮权限标识（null = 未加载 = 不限制） */
  const hasPermission = (perm: string): boolean => {
    if (permittedPerms.value === null)
      return true;
    return permittedPerms.value.has(perm);
  };

  /** 清除权限（退出登录时调用） */
  const clearPermissions = () => {
    permittedRoutes.value = null;
    permittedPerms.value = null;
  };

  return {
    permittedRoutes,
    permittedPerms,
    requestAuthMenuList,
    clearPermissions,
    hasPermission,
  };
});
