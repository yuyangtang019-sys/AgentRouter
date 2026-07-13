/** 用户角色枚举 */
export enum UserRoleEnum {
  SUPER_ADMIN = 0,
  ADMIN = 1,
  USER = 2,
}

/** 用户角色标签映射 */
export const UserRoleLabel: Record<number, string> = {
  [UserRoleEnum.SUPER_ADMIN]: '小阳',
  [UserRoleEnum.ADMIN]: '管理员',
  [UserRoleEnum.USER]: '普通用户',
};

/** 用户状态枚举 */
export enum SmartUserStatusEnum {
  DISABLED = 0,
  ENABLED = 1,
}

/** 用户状态标签映射 */
export const SmartUserStatusLabel: Record<number, string> = {
  [SmartUserStatusEnum.DISABLED]: '禁用',
  [SmartUserStatusEnum.ENABLED]: '正常',
};

/** 智能系统用户实体 */
export interface SmartSysUserEntity {
  id?: number;
  userId?: string;
  username?: string;
  password?: string;
  nickname?: string;
  email?: string;
  phone?: string;
  avatar?: string;
  status?: number;
  role?: number;
  lastLoginTime?: string;
  lastLoginIp?: string;
  createTime?: string;
  updateTime?: string;
  deleted?: number;
}

/** 分页请求参数 */
export interface PageParams<T> {
  params: T;
  current: number;
  pageSize: number;
}

/** MyBatis-Plus 分页结果 */
export interface PageResult<T> {
  records: T[];
  total: number;
  size: number;
  current: number;
  pages: number;
}
