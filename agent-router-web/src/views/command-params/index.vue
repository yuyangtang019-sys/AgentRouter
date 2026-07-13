<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus';
import zhCn from 'element-plus/es/locale/lang/zh-cn';
import { computed, nextTick, onMounted, reactive, ref } from 'vue';
import { useUserStore } from '@/stores';
import { useAuthStore } from '@/stores/modules/auth';
import { get, post, put } from '@/utils/request';

interface SmartLightConfigRecord {
  id?: number;
  name: string;
  identifier: string;
  dataType: 'int' | string;
  description: string;
  createTime?: string;
  updateTime?: string;
  deleted?: number;
}

interface SmartLightConfigPageResponse {
  code: number;
  message?: string;
  msg?: string;
  data?: {
    records?: SmartLightConfigRecord[];
    total?: number;
    size?: number;
    current?: number;
    pages?: number;
  };
}

const userStore = useUserStore();
const authStore = useAuthStore();

const opColWidth = computed(() => {
  const count = [authStore.hasPermission('command:edit'), authStore.hasPermission('command:delete')].filter(Boolean).length;
  return Math.max(80, count * 85);
});

const loading = ref(false);
const tableData = ref<SmartLightConfigRecord[]>([]);

// 分页参数
const currentPage = ref(1);
const pageSize = ref(10);
const total = ref(0);
const maxPage = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)));

// 后端页码是否从 0 开始（如后端改为从 1 开始，改成 false 即可）
const BACKEND_PAGE_STARTS_AT_ZERO = true;

const typeOptions = ref<{ label: string; value: string }[]>([]);

async function fetchDataTypes() {
  try {
    const res = await get('/api/dict/dataType').json<{ code: number; data: Record<string, string> }>();
    if (res?.code === 200 && res.data) {
      typeOptions.value = Object.entries(res.data).map(([value, label]) => ({ label, value }));
    }
  }
  catch (error) {
    console.error('获取数据类型失败：', error);
  }
}

function getDataTypeLabel(value: string) {
  return typeOptions.value.find(o => o.value === value)?.label || value;
}

const dialogVisible = ref(false);
const isEditMode = ref(false);
const editIndex = ref(-1);
const formRef = ref<FormInstance>();

const formModel = reactive({
  name: '',
  identifier: '',
  dataType: '',
  description: '',
});

const rules: FormRules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  identifier: [{ required: true, message: '请输入标识符', trigger: 'blur' }],
  dataType: [{ required: true, message: '请选择数据类型', trigger: 'change' }],
  description: [{ required: true, message: '请输入描述', trigger: 'blur' }],
};

function getToken() {
  // TODO zhoongzheng token先写死
  return userStore.token || '23123123';
}

async function fetchTableData() {
  loading.value = true;
  try {
    const apiKey = getToken();
    if (!apiKey) {
      ElMessage.warning('未获取到登录凭证，正在尝试加载数据');
    }

    const backendCurrent = BACKEND_PAGE_STARTS_AT_ZERO ? currentPage.value - 1 : currentPage.value;

    const payload = {
      params: {
        id: 0,
        name: '',
        identifier: '',
        dataType: '',
        description: '',
        createTime: null,
        updateTime: null,
        deleted: 0,
      },
      current: backendCurrent,
      pageSize: pageSize.value,
      page: {
        records: [],
        total: 0,
        size: pageSize.value,
        current: backendCurrent,
        orders: [{ column: 'id', asc: true }],
        optimizeCountSql: {},
        searchCount: {},
        optimizeJoinOfCountSql: true,
        maxLimit: 100,
        countId: null,
        pages: 0,
      },
    };

    const res = await post('/api/smartLightConfig/findPage', payload).json<SmartLightConfigPageResponse>();

    if (res?.code === 200) {
      const records = res?.data?.records || [];
      tableData.value = records.map(item => ({
        id: item.id,
        name: item.name,
        identifier: item.identifier,
        dataType: item.dataType || 'int',
        description: item.description,
        createTime: item.createTime,
        updateTime: item.updateTime,
        deleted: item.deleted,
      }));

      total.value = res?.data?.total || 0;
      if (typeof res?.data?.current === 'number') {
        const serverPage = BACKEND_PAGE_STARTS_AT_ZERO ? res.data.current + 1 : res.data.current;
        currentPage.value = Math.min(Math.max(1, serverPage), maxPage.value);
      }
      else {
        currentPage.value = Math.min(Math.max(1, currentPage.value), maxPage.value);
      }
    }
    else {
      console.error('接口返回错误：', res?.message || res?.msg);
      ElMessage.error(`数据加载失败：${res?.message || res?.msg || '未知错误'}`);
    }
  }
  catch (error) {
    console.error('请求异常：', error);
    ElMessage.error('数据加载失败，请检查网络或接口配置');
  }
  finally {
    loading.value = false;
  }
}

function handleSizeChange(val: number) {
  pageSize.value = val;
  currentPage.value = 1;
  fetchTableData();
}

function handleCurrentChange(val: number) {
  const nextPage = Math.min(Math.max(1, val), maxPage.value);
  if (nextPage === currentPage.value) {
    return;
  }
  currentPage.value = nextPage;
  fetchTableData();
}

function resetFormModel() {
  formModel.name = '';
  formModel.identifier = '';
  formModel.dataType = '';
  formModel.description = '';
}

function handleAdd() {
  console.log('[CommandParams] 添加功能');
  isEditMode.value = false;
  editIndex.value = -1;
  resetFormModel();
  dialogVisible.value = true;
  nextTick(() => {
    formRef.value?.clearValidate();
  });
}

function handleEdit(row: SmartLightConfigRecord, index: number) {
  console.log('[CommandParams] 编辑', row);
  isEditMode.value = true;
  editIndex.value = index;
  formModel.name = row.name;
  formModel.identifier = row.identifier;
  formModel.dataType = row.dataType || '';
  formModel.description = row.description;
  dialogVisible.value = true;
  nextTick(() => {
    formRef.value?.clearValidate();
  });
}

async function handleDelete(row: SmartLightConfigRecord, _index: number) {
  console.log('[CommandParams] 删除', row);
  await ElMessageBox.confirm(`确认删除参数"${row.name}"吗？`, '删除确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  });
  await get('/api/smartLightConfig/deleteById', {
    id: row.id,
  }).json();
  ElMessage.success('删除成功');
  await fetchTableData();
}

async function handleSubmit() {
  if (!formRef.value) {
    return;
  }

  await formRef.value.validate();

  const payload: SmartLightConfigRecord = {
    name: formModel.name.trim(),
    identifier: formModel.identifier.trim(),
    dataType: formModel.dataType,
    description: formModel.description.trim(),
  };

  if (isEditMode.value && editIndex.value > -1) {
    const targetId = tableData.value[editIndex.value]?.id;
    const updatePayload = {
      id: targetId,
      name: payload.name,
      identifier: payload.identifier,
      dataType: payload.dataType,
      description: payload.description,
    };
    await put('/api/smartLightConfig/update', updatePayload).json();
    ElMessage.success('编辑成功');
    await fetchTableData();
  }
  else {
    const addPayload = {
      name: payload.name,
      identifier: payload.identifier,
      dataType: payload.dataType,
      description: payload.description,
    };
    await post('/api/smartLightConfig/add', addPayload).json();
    ElMessage.success('添加成功');
    await fetchTableData();
  }

  console.log('[CommandParams] 提交', payload);
  dialogVisible.value = false;
}

onMounted(() => {
  fetchDataTypes();
  fetchTableData();
});
</script>

<template>
  <div class="command-params-page">
    <div class="page-header">
      <div>
        <h1 class="page-title">
          配置指令参数
        </h1>
        <p class="page-desc">
          定义设备功能参数，作为指令的属性信息
        </p>
      </div>
      <el-button v-if="authStore.hasPermission('command:add')" type="primary" @click="handleAdd">
        添加指令
      </el-button>
    </div>

    <el-card shadow="never" class="table-card">
      <el-table v-loading="loading" :data="tableData" style="width: 100%" border>
        <el-table-column prop="name" label="名称" width="120" />
        <el-table-column prop="identifier" label="标识符" width="120" />
        <el-table-column prop="dataType" label="数据类型" width="150">
          <template #default="{ row }">
            {{ getDataTypeLabel(row.dataType) }}
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" />
        <el-table-column label="操作" :width="opColWidth">
          <template #default="{ row, $index }">
            <el-button v-if="authStore.hasPermission('command:edit')" type="primary" size="small" @click="handleEdit(row, $index)">
              编辑
            </el-button>
            <el-button v-if="authStore.hasPermission('command:delete')" type="danger" size="small" @click="handleDelete(row, $index)">
              删除
            </el-button>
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
            @current-change="handleCurrentChange"
          />
        </el-config-provider>
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="isEditMode ? '编辑功能参数' : '添加功能参数'"
      width="540px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="formModel" :rules="rules" label-width="88px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="formModel.name" placeholder="请输入名称" clearable />
        </el-form-item>

        <el-form-item label="标识符" prop="identifier">
          <el-input v-model="formModel.identifier" placeholder="请输入标识符" clearable />
        </el-form-item>

        <el-form-item label="数据类型" prop="dataType">
          <el-select v-model="formModel.dataType" placeholder="请选择数据类型" style="width: 100%">
            <el-option
              v-for="item in typeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="描述" prop="description">
          <el-input
            v-model="formModel.description"
            type="textarea"
            :rows="3"
            placeholder="请输入参数描述"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">
            取消
          </el-button>
          <el-button type="primary" @click="handleSubmit">
            确定
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.command-params-page {
  padding: 24px;

  .page-header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    margin-bottom: 16px;
    gap: 12px;

    .page-title {
      margin: 0;
      font-size: 24px;
      font-weight: 700;
      color: #303133;
    }

    .page-desc {
      margin: 8px 0 0;
      font-size: 14px;
      color: #909399;
    }
  }

  .table-card {
    border-radius: 8px;

    .pagination-bottom {
      display: flex;
      flex-wrap: wrap;
      justify-content: flex-end;
      margin-top: 16px;
      gap: 8px;
    }
  }

  .dialog-footer {
    display: flex;
    justify-content: flex-end;
  }
}
</style>
