<script setup lang="ts">
import type { SmartMenuTreeVo } from '@/api/rolePerm/types';
import type { PageParams, SmartSysUserEntity } from '@/api/user/types';
import zhCn from 'element-plus/es/locale/lang/zh-cn';
import { addUser, getUserPage, updateUser } from '@/api';
import { getUserRoleDict } from '@/api/dict';
import { assignRoleMenus, getMenuTree, getRoleMenuIds } from '@/api/rolePerm';
import { SmartUserStatusEnum, UserRoleEnum } from '@/api/user/types';
import { useUserStore } from '@/stores';

const userStore = useUserStore();

/** 仅超级管理员可分配角色 */
const canAssignRole = computed(() => userStore.userRole === UserRoleEnum.SUPER_ADMIN);

// ========== 用户列表 ==========
const loading = ref(false);
const userList = ref<SmartSysUserEntity[]>([]);
const total = ref(0);
const currentPage = ref(1);
const pageSize = ref(10);
const searchKeyword = ref('');

/** 获取用户列表 */
async function fetchUserList() {
  loading.value = true;
  try {
    const params: PageParams<SmartSysUserEntity> = {
      current: currentPage.value,
      pageSize: pageSize.value,
      params: searchKeyword.value ? { username: searchKeyword.value } : {},
    };
    const res = await getUserPage(params);
    if (res?.data) {
      userList.value = res.data.records || [];
      total.value = res.data.total || 0;
    }
  }
  finally {
    loading.value = false;
  }
}

function handlePageChange(page: number) {
  currentPage.value = page;
  fetchUserList();
}

function handleSizeChange(size: number) {
  pageSize.value = size;
  currentPage.value = 1;
  fetchUserList();
}

// ========== 新增用户 ==========
const addDialogVisible = ref(false);
const addFormRef = ref();
const addForm = reactive<SmartSysUserEntity>({
  username: '',
  password: '',
  nickname: '',
  email: '',
  phone: '',
  role: UserRoleEnum.USER,
  status: SmartUserStatusEnum.ENABLED,
});

const addFormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
};

function openAddDialog() {
  Object.assign(addForm, {
    username: '',
    password: '',
    nickname: '',
    email: '',
    phone: '',
    role: UserRoleEnum.USER,
    status: SmartUserStatusEnum.ENABLED,
  });
  addDialogVisible.value = true;
}

async function handleAddUser() {
  const valid = await addFormRef.value?.validate().catch(() => false);
  if (!valid)
    return;
  try {
    await addUser(addForm);
    ElMessage.success('新增用户成功');
    addDialogVisible.value = false;
    fetchUserList();
  }
  catch {
    // error handled by request interceptor
  }
}

// ========== 角色分配 ==========
const roleDialogVisible = ref(false);
const currentUser = ref<SmartSysUserEntity>({});
const selectedRole = ref<number>(UserRoleEnum.USER);

function openRoleDialog(user: SmartSysUserEntity) {
  currentUser.value = user;
  selectedRole.value = user.role ?? UserRoleEnum.USER;
  roleDialogVisible.value = true;
}

const roleOptions = ref<Array<{
  value: number;
  label: string;
  level: string;
  color: string;
  desc: string;
}>>([]);

/**
 * 获取角色选项（从后端枚举接口）
 */
async function fetchRoleOptions() {
  try {
    const res = await getUserRoleDict();
    const data = res?.data;

    if (data) {
      const roleLevelMap: Record<number, string> = {
        [UserRoleEnum.USER]: 'Base Level',
        [UserRoleEnum.ADMIN]: 'Operation Level',
        [UserRoleEnum.SUPER_ADMIN]: 'Root Level',
      };
      const roleColorMap: Record<number, string> = {
        [UserRoleEnum.USER]: '#6366f1',
        [UserRoleEnum.ADMIN]: '#2563eb',
        [UserRoleEnum.SUPER_ADMIN]: '#dc2626',
      };
      const roleDescMap: Record<number, string> = {
        [UserRoleEnum.USER]: 'AI对话交互、查看知识库(只读)、查看个人设备统计',
        [UserRoleEnum.ADMIN]: '指令参数配置、知识库增删改查、全部设备监控与统计',
        [UserRoleEnum.SUPER_ADMIN]: '分配/撤销管理员权限、系统级索引配置、操作审计日志查看',
      };

      roleOptions.value = Object.entries(data)
        .map(([value, label]) => ({
          value: Number(value),
          label: label as string,
          level: roleLevelMap[Number(value)] || '',
          color: roleColorMap[Number(value)] || '#6366f1',
          desc: roleDescMap[Number(value)] || '',
        }));
    }
  }
  catch (error) {
    console.error('获取角色选项失败:', error);
    ElMessage.error('获取角色选项失败');
  }
}

async function handleAssignRole() {
  try {
    await updateUser({
      id: currentUser.value.id,
      role: selectedRole.value,
    });
    ElMessage.success('角色分配成功');
    roleDialogVisible.value = false;
    fetchUserList();
  }
  catch {
    // error handled by request interceptor
  }
}

// ========== 工具函数 ==========
/** 获取角色标签颜色 */
function getRoleTagType(role?: number) {
  switch (role) {
    case UserRoleEnum.SUPER_ADMIN:
      return 'purple';
    case UserRoleEnum.ADMIN:
      return 'primary';
    case UserRoleEnum.USER:
    default:
      return 'info';
  }
}

/** 根据后端字典获取角色名称 */
function getRoleLabel(role?: number) {
  const option = roleOptions.value.find(item => item.value === (role ?? UserRoleEnum.USER));
  return option?.label || '';
}

/** 获取用户名首字母缩写 */
function getInitials(user: SmartSysUserEntity) {
  const name = user.nickname || user.username || '';
  if (name.length <= 2)
    return name;
  return name.slice(0, 2);
}

/** 获取头像背景色 */
function getAvatarColor(user: SmartSysUserEntity) {
  const colors = ['#6366f1', '#8b5cf6', '#06b6d4', '#10b981', '#f59e0b', '#ef4444'];
  const name = user.username || '';
  let hash = 0;
  for (let i = 0; i < name.length; i++)
    hash = name.charCodeAt(i) + ((hash << 5) - hash);
  return colors[Math.abs(hash) % colors.length];
}

// ========== 角色权限配置 ==========
const menuTree = ref<SmartMenuTreeVo[]>([]);
const menuTreeRef = ref();
const permRoleType = ref<number>(UserRoleEnum.SUPER_ADMIN);
const permLoading = ref(false);
const permSaving = ref(false);

const permRoleOptions = [
  { value: UserRoleEnum.SUPER_ADMIN, label: '小阳', color: '#dc2626' },
  { value: UserRoleEnum.ADMIN, label: '管理员', color: '#2563eb' },
  { value: UserRoleEnum.USER, label: '普通用户', color: '#6366f1' },
];

const treeProps = {
  label: 'menuName',
  children: 'children',
};

async function fetchMenuTree() {
  try {
    const res = await getMenuTree();
    menuTree.value = res?.data || [];
  }
  catch {
    // error handled by interceptor
  }
}

async function loadRoleMenuIds(roleType: number) {
  permLoading.value = true;
  try {
    const res = await getRoleMenuIds(roleType);
    const ids = res?.data || [];
    await nextTick();
    menuTreeRef.value?.setCheckedKeys(ids, false);
  }
  catch {
    // error handled by interceptor
  }
  finally {
    permLoading.value = false;
  }
}

watch(permRoleType, (val) => {
  loadRoleMenuIds(val);
});

const permDialogVisible = ref(false);

function openPermDialog() {
  permDialogVisible.value = true;
}

async function savePermissions() {
  if (!menuTreeRef.value)
    return;
  // 只保存完全勾选的节点，不含半勾选的父节点
  // 避免 setCheckedKeys 时父节点被勾选导致所有子节点被自动选中
  const checkedKeys: number[] = menuTreeRef.value.getCheckedKeys(false);
  permSaving.value = true;
  try {
    await assignRoleMenus({ roleType: permRoleType.value, menuIds: checkedKeys });
    ElMessage.success('权限保存成功');
  }
  catch {
    // error handled by interceptor
  }
  finally {
    permSaving.value = false;
  }
}

onMounted(async () => {
  await Promise.all([fetchUserList(), fetchRoleOptions(), fetchMenuTree()]);
  loadRoleMenuIds(permRoleType.value);
});
</script>

<template>
  <div class="role-manage-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <div class="page-title-area">
        <el-icon class="title-icon">
          <UserFilled />
        </el-icon>
        <span class="page-title">权限角色管理</span>
      </div>
    </div>

    <!-- 用户列表卡片 -->
    <el-card shadow="never" class="user-list-card">
      <div class="card-header">
        <div class="card-title-group">
          <h3 class="card-title">
            系统用户列表
          </h3>
          <span class="card-desc">管理系统所有用户及其角色</span>
        </div>
        <div class="header-actions">
          <el-button round @click="openPermDialog">
            <el-icon><Grid /></el-icon>
            角色权限配置
          </el-button>
          <el-button type="primary" round @click="openAddDialog">
            <el-icon><Plus /></el-icon>
            新增用户
          </el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="userList" style="width: 100%">
        <el-table-column label="用户名" min-width="220">
          <template #default="{ row }">
            <div class="user-info">
              <div class="user-avatar" :style="{ backgroundColor: getAvatarColor(row) }">
                {{ getInitials(row) }}
              </div>
              <div class="user-detail">
                <span class="user-name">{{ row.nickname || row.username }}</span>
                <span class="user-email">{{ row.email || row.username }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="当前角色" width="160">
          <template #default="{ row }">
            <el-tag
              :type="getRoleTagType(row.role) === 'purple' ? 'danger' : getRoleTagType(row.role)"
              :class="{ 'role-tag-purple': getRoleTagType(row.role) === 'purple' }"
              size="small"
              round
              effect="dark"
            >
              {{ getRoleLabel(row.role) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="账户状态" width="130">
          <template #default="{ row }">
            <div class="status-cell">
              <span
                class="status-dot"
                :class="{ 'status-enabled': row.status === SmartUserStatusEnum.ENABLED, 'status-disabled': row.status === SmartUserStatusEnum.DISABLED }"
              />
              <span>{{ row.status === SmartUserStatusEnum.ENABLED ? '正常' : '禁用' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center">
          <template #default="{ row }">
            <el-button v-if="canAssignRole" type="primary" link @click="openRoleDialog(row)">
              角色分配
            </el-button>
            <span v-else class="no-permission-tip">-</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-bottom">
        <el-config-provider :locale="zhCn">
          <el-pagination
            background
            layout="total, sizes, prev, pager, next, jumper"
            :total="total"
            :current-page="currentPage"
            :page-size="pageSize"
            :page-sizes="[10, 20, 50, 100]"
            prev-text="上一页"
            next-text="下一页"
            @size-change="handleSizeChange"
            @current-change="handlePageChange"
          />
        </el-config-provider>
      </div>
    </el-card>

    <!-- 角色权限配置弹窗 -->
    <el-dialog
      v-model="permDialogVisible"
      title="角色权限配置"
      width="620px"
      :close-on-click-modal="false"
      @open="loadRoleMenuIds(permRoleType)"
    >
      <div class="perm-dialog-body">
        <!-- 角色选择 -->
        <div class="role-tab-wrapper">
          <div
            v-for="item in permRoleOptions"
            :key="item.value"
            class="role-tab"
            :class="{ 'role-tab-active': permRoleType === item.value }"
            :style="permRoleType === item.value ? { borderColor: item.color, color: item.color } : {}"
            @click="permRoleType = item.value"
          >
            {{ item.label }}
          </div>
        </div>

        <!-- 菜单权限树 -->
        <div v-loading="permLoading" class="menu-tree-wrapper">
          <el-tree
            ref="menuTreeRef"
            :data="menuTree"
            :props="treeProps"
            show-checkbox
            node-key="id"
            default-expand-all
            class="menu-tree"
          >
            <template #default="{ node, data }">
              <span class="tree-node">
                <span class="tree-node-label">{{ node.label }}</span>
                <el-tag
                  v-if="data.menuType === 'F'"
                  size="small"
                  type="warning"
                  effect="plain"
                  class="tree-node-tag"
                >
                  按钮
                </el-tag>
                <el-tag
                  v-else
                  size="small"
                  type="info"
                  effect="plain"
                  class="tree-node-tag"
                >
                  菜单
                </el-tag>
              </span>
            </template>
          </el-tree>
          <el-empty v-if="!permLoading && menuTree.length === 0" description="暂无菜单数据" />
        </div>
      </div>

      <template #footer>
        <el-button round @click="permDialogVisible = false">
          关闭
        </el-button>
        <el-button type="primary" round :loading="permSaving" @click="savePermissions">
          保存
        </el-button>
      </template>
    </el-dialog>

    <!-- 新增用户弹窗 -->
    <el-dialog v-model="addDialogVisible" title="新增用户" width="480px" :close-on-click-modal="false">
      <el-form ref="addFormRef" :model="addForm" :rules="addFormRules" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="addForm.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="addForm.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="addForm.nickname" placeholder="请输入昵称" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="addForm.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="addForm.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="addForm.role" placeholder="请选择角色">
            <el-option
              v-for="option in roleOptions"
              :key="option.value"
              :value="option.value"
              :label="option.label"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDialogVisible = false">
          取消
        </el-button>
        <el-button type="primary" @click="handleAddUser">
          确定
        </el-button>
      </template>
    </el-dialog>

    <!-- 角色分配弹窗 -->
    <el-dialog v-model="roleDialogVisible" title="角色分配" width="480px" :close-on-click-modal="false" class="role-assign-dialog">
      <div class="role-dialog-content">
        <div class="role-dialog-user-info">
          <div class="role-user-avatar" :style="{ backgroundColor: getAvatarColor(currentUser) }">
            {{ getInitials(currentUser) }}
          </div>
          <div class="role-user-detail">
            <span class="role-user-name">{{ currentUser.nickname || currentUser.username }}</span>
            <span class="role-user-tip">选择要分配的角色</span>
          </div>
        </div>

        <div class="role-option-list">
          <div
            v-for="item in roleOptions"
            :key="item.value"
            class="role-option-card"
            :class="{ 'role-option-active': selectedRole === item.value }"
            @click="selectedRole = item.value"
          >
            <div class="role-option-header">
              <div class="role-option-radio">
                <div v-if="selectedRole === item.value" class="radio-inner" />
              </div>
              <span class="role-option-name" :style="{ color: item.color }">{{ item.label }}</span>
              <span class="role-option-level">{{ item.level }}</span>
            </div>
            <div class="role-option-desc">
              {{ item.desc }}
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button round @click="roleDialogVisible = false">
          取消
        </el-button>
        <el-button type="primary" round @click="handleAssignRole">
          确定分配
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.role-manage-container {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 24px;
}

.page-header {
  .page-title-area {
    display: flex;
    gap: 8px;
    align-items: center;

    .title-icon {
      font-size: 22px;
      color: #0057ff;
    }

    .page-title {
      font-size: 20px;
      font-weight: 700;
      color: #303133;
    }
  }
}

// ========== 用户列表卡片 ==========
.user-list-card {
  :deep(.el-card__body) {
    padding: 20px 24px;
  }
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;

  .card-title-group {
    display: flex;
    flex-direction: column;
    gap: 2px;

    .card-title {
      margin: 0;
      font-size: 16px;
      font-weight: 600;
      color: #1a1a2e;
    }

    .card-desc {
      font-size: 13px;
      color: #aaa;
    }
  }

  .header-actions {
    display: flex;
    gap: 8px;
    align-items: center;
  }
}

.user-info {
  display: flex;
  gap: 12px;
  align-items: center;
}

.user-avatar {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  font-size: 13px;
  font-weight: 600;
  color: #fff;
  border-radius: 50%;
}

.user-detail {
  display: flex;
  flex-direction: column;
  gap: 2px;

  .user-name {
    font-size: 14px;
    font-weight: 500;
    color: #1a1a2e;
  }

  .user-email {
    font-size: 12px;
    color: #999;
  }
}

.status-cell {
  display: flex;
  gap: 6px;
  align-items: center;
  font-size: 14px;
}

.status-dot {
  display: inline-block;
  flex-shrink: 0;
  width: 8px;
  height: 8px;
  border-radius: 50%;

  &.status-enabled {
    background-color: #10b981;
  }

  &.status-disabled {
    background-color: #ef4444;
  }
}

// 角色标签紫色
.role-tag-purple {
  --el-tag-bg-color: #6366f1 !important;
  --el-tag-border-color: #6366f1 !important;
  --el-tag-text-color: #fff !important;

  color: #fff !important;
  background-color: #6366f1 !important;
  border-color: #6366f1 !important;
}

.pagination-bottom {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.no-permission-tip {
  font-size: 13px;
  color: #c0c4cc;
}

// ========== 权限配置弹窗 ==========
.perm-dialog-body {
  padding: 0 4px;
}

// ========== 角色权限配置 ==========
.role-tab-wrapper {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}

.role-tab {
  flex: 1;
  padding: 8px 0;
  font-size: 13px;
  font-weight: 500;
  color: #666;
  text-align: center;
  cursor: pointer;
  background-color: #fafafa;
  border: 1.5px solid #e8e8e8;
  border-radius: 8px;
  transition: all 0.2s ease;
  user-select: none;

  &:hover {
    background-color: #f0f0f0;
  }

  &.role-tab-active {
    background-color: #f5f3ff;
    font-weight: 600;
  }
}

.menu-tree-wrapper {
  min-height: 200px;
  max-height: 460px;
  padding: 8px 0;
  overflow-y: auto;
  border: 1px solid #f0f0f0;
  border-radius: 10px;
}

.menu-tree {
  :deep(.el-tree-node__content) {
    height: 36px;
  }
}

.tree-node {
  display: flex;
  gap: 6px;
  align-items: center;

  .tree-node-label {
    font-size: 14px;
    color: #333;
  }

  .tree-node-tag {
    height: 18px;
    padding: 0 5px;
    font-size: 11px;
    line-height: 18px;
  }
}

// ========== 角色分配弹窗 ==========
.role-dialog-content {
  .role-dialog-user-info {
    display: flex;
    gap: 12px;
    align-items: center;
    padding: 16px;
    margin-bottom: 20px;
    background-color: #f8f9fb;
    border-radius: 12px;

    .role-user-avatar {
      display: flex;
      flex-shrink: 0;
      align-items: center;
      justify-content: center;
      width: 42px;
      height: 42px;
      font-size: 14px;
      font-weight: 600;
      color: #fff;
      border-radius: 50%;
    }

    .role-user-detail {
      display: flex;
      flex-direction: column;
      gap: 2px;

      .role-user-name {
        font-size: 15px;
        font-weight: 600;
        color: #1a1a2e;
      }

      .role-user-tip {
        font-size: 12px;
        color: #999;
      }
    }
  }

  .role-option-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .role-option-card {
    padding: 14px 16px;
    cursor: pointer;
    border: 2px solid #f0f0f0;
    border-radius: 12px;
    transition: all 0.2s ease;

    &:hover {
      border-color: #d0d5dd;
      background-color: #fafafa;
    }

    &.role-option-active {
      border-color: #6366f1;
      background-color: #f5f3ff;

      .role-option-radio {
        border-color: #6366f1;
        background-color: #6366f1;

        .radio-inner {
          display: block;
        }
      }
    }

    .role-option-header {
      display: flex;
      gap: 10px;
      align-items: center;
      margin-bottom: 6px;

      .role-option-radio {
        display: flex;
        flex-shrink: 0;
        align-items: center;
        justify-content: center;
        width: 18px;
        height: 18px;
        border: 2px solid #d0d5dd;
        border-radius: 50%;
        transition: all 0.2s ease;

        .radio-inner {
          display: none;
          width: 8px;
          height: 8px;
          background-color: #fff;
          border-radius: 50%;
        }
      }

      .role-option-name {
        font-size: 15px;
        font-weight: 600;
      }

      .role-option-level {
        margin-left: auto;
        font-size: 11px;
        color: #aaa;
      }
    }

    .role-option-desc {
      padding-left: 28px;
      font-size: 12px;
      line-height: 1.6;
      color: #888;
    }
  }
}
</style>
