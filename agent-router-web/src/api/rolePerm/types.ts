export interface SmartMenuTreeVo {
  id: number
  parentId: number
  menuName: string
  menuType: 'C' | 'F' // C=菜单 F=按钮
  orderNum: number
  path: string
  perms: string
  icon: string
  children?: SmartMenuTreeVo[]
}

export interface SmartRoleMenuAssignParam {
  roleType: number
  menuIds: number[]
}
