<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus';
import zhCn from 'element-plus/es/locale/lang/zh-cn';
import { computed, nextTick, onMounted, reactive, ref } from 'vue';
import { useAuthStore } from '@/stores/modules/auth';
import { del, get, post } from '@/utils/request';

interface KnowledgeEntry {
  id?: number;
  userId?: string;
  title: string;
  type: number | null;
  category: number | null;
  tags: string;
  content: string;
  source: string;
  fileName?: string;
  vectorCount?: number;
  createTime?: string;
  updateTime?: string;
  deleted?: number;
}

// ─── 类型 / 分类枚举 ───────────────────────────────────────
const typeOptions = ref<{ label: string; value: number }[]>([]);

async function fetchTypeOptions() {
  try {
    const res = await get('/api/dict/knowledgeType').json<{ code: number; data: Record<string, string> }>();
    if (res?.code === 200 && res.data) {
      typeOptions.value = Object.entries(res.data).map(([value, label]) => ({
        label,
        value: Number(value),
      }));
    }
  }
  catch {
    // keep empty, dropdown will show no options
  }
}

const categoryOptions = ref<{ label: string; value: number }[]>([]);

async function fetchCategoryOptions() {
  try {
    const res = await get('/api/dict/knowledgeCategory').json<{ code: number; data: Record<string, string> }>();
    if (res?.code === 200 && res.data) {
      categoryOptions.value = Object.entries(res.data).map(([value, label]) => ({
        label,
        value: Number(value),
      }));
    }
  }
  catch {
    // keep empty, dropdown will show no options
  }
}

const TYPE_TAG_TYPES: Array<'success' | 'primary' | 'warning' | 'danger'> = ['success', 'primary', 'warning', 'danger'];

function getTypeTag(type: number | null) {
  if (!type)
    return { label: '-', type: 'primary' as const };
  const opt = typeOptions.value.find(o => o.value === type);
  const idx = typeOptions.value.findIndex(o => o.value === type);
  return {
    label: opt?.label ?? String(type),
    type: TYPE_TAG_TYPES[idx % TYPE_TAG_TYPES.length] ?? 'primary',
  };
}

function getCategoryName(category: number | null) {
  if (!category)
    return '-';
  return categoryOptions.value.find(o => o.value === category)?.label ?? '-';
}

function formatTags(tags: string) {
  return tags ? tags.split(',').map(t => t.trim()).filter(Boolean) : [];
}

// ─── 列表数据 ───────────────────────────────────────────────
const loading = ref(false);
const tableData = ref<KnowledgeEntry[]>([]);
const currentPage = ref(1);
const pageSize = ref(10);
const total = ref(0);
const maxPage = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)));

// ─── 搜索参数 ───────────────────────────────────────────────
const searchTitle = ref('');
const searchType = ref<number | null>(null);
const searchCategory = ref<number | null>(null);
const lastSyncTime = ref('暂无');

async function fetchTableData() {
  loading.value = true;
  try {
    const payload = {
      params: {
        title: searchTitle.value || null,
        type: searchType.value,
        category: searchCategory.value,
      },
      current: currentPage.value - 1,
      pageSize: pageSize.value,
      page: {
        records: [],
        total: 0,
        size: pageSize.value,
        current: currentPage.value - 1,
        orders: [{ column: 'update_time', asc: false }],
        optimizeCountSql: {},
        searchCount: {},
        optimizeJoinOfCountSql: true,
        maxLimit: 100,
        countId: null,
        pages: 0,
      },
    };

    const res = await post('/api/smartKnowledgeEntry/findPage', payload).json<any>();

    if (res?.code === 200) {
      tableData.value = (res?.data?.records || []).map((item: any) => ({
        id: item.id,
        userId: item.userId,
        title: item.title,
        type: item.type,
        category: item.category,
        tags: item.tags || '',
        content: item.content || '',
        source: item.source || '',
        fileName: (item.fileUrl || item.file_url) ? (item.fileUrl || item.file_url).split('/').pop() : '',
        vectorCount: item.vectorCount,
        createTime: item.createTime,
        updateTime: item.updateTime,
      }));
      total.value = res?.data?.total || 0;
      const serverPage = res?.data?.current ?? (currentPage.value - 1);
      currentPage.value = Math.min(Math.max(1, serverPage + 1), maxPage.value || 1);
    }
    else {
      ElMessage.error(`数据加载失败：${res?.msg || '未知错误'}`);
    }
  }
  catch {
    ElMessage.error('数据加载失败，请检查网络或接口配置');
  }
  finally {
    loading.value = false;
  }
}

function handleSearch() {
  currentPage.value = 1;
  fetchTableData();
}

function handleSync() {
  lastSyncTime.value = new Date().toLocaleString('zh-CN', { hour12: false }).replace(/\//g, '-');
  ElMessage.success('同步完成');
}

function handleSizeChange(val: number) {
  pageSize.value = val;
  currentPage.value = 1;
  fetchTableData();
}

function handleCurrentChange(val: number) {
  const next = Math.min(Math.max(1, val), maxPage.value);
  if (next === currentPage.value)
    return;
  currentPage.value = next;
  fetchTableData();
}

// ─── 新增 / 编辑 ────────────────────────────────────────────
const dialogVisible = ref(false);
const isEditMode = ref(false);
const editId = ref<number | undefined>();
const formRef = ref<FormInstance>();

const formModel = reactive({
  title: '',
  type: null as number | null,
  category: null as number | null,
  tags: '',
  content: '',
  source: '',
});
const attachFile = ref<File | null>(null);
const attachFileInput = ref<HTMLInputElement | null>(null);
const existingFileName = ref(''); // 编辑时原有文件名
const removeFile = ref(false); // 是否删除原附件

function handleAttachChange(e: Event) {
  const file = (e.target as HTMLInputElement).files?.[0];
  if (!file)
    return;
  const allowed = ['application/pdf', 'application/msword', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', 'application/vnd.ms-powerpoint', 'application/vnd.openxmlformats-officedocument.presentationml.presentation'];
  if (!allowed.includes(file.type)) {
    ElMessage.error('仅支持 PDF、Word、PPT 格式');
    return;
  }
  if (file.size > 50 * 1024 * 1024) {
    ElMessage.error('文件不超过 50MB');
    return;
  }
  attachFile.value = file;
}

function removeAttach() {
  attachFile.value = null;
  if (attachFileInput.value)
    attachFileInput.value.value = '';
}

async function removeExistingFile() {
  try {
    await ElMessageBox.confirm(
      `<div class="confirm-body">
        <p class="confirm-main">确认删除该附件吗？</p>
        <p class="confirm-sub">删除后不可恢复。</p>
      </div>`,
      '删除确认',
      {
        dangerouslyUseHTMLString: true,
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning',
      },
    );
    existingFileName.value = '';
    removeFile.value = true;
    ElMessage.success('附件已删除');
  }
  catch {}
}

function triggerFileInput() {
  attachFileInput.value?.click();
}

const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  type: [{ required: true, message: '请选择知识类型', trigger: 'change' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
};

function resetForm() {
  formModel.title = '';
  formModel.type = null;
  formModel.category = null;
  formModel.tags = '';
  formModel.content = '';
  formModel.source = '';
  attachFile.value = null;
  existingFileName.value = '';
  removeFile.value = false;
}

function handleAdd() {
  isEditMode.value = false;
  editId.value = undefined;
  resetForm();
  dialogVisible.value = true;
  nextTick(() => formRef.value?.clearValidate());
}

function handleEdit(row: KnowledgeEntry) {
  isEditMode.value = true;
  editId.value = row.id;
  formModel.title = row.title;
  formModel.type = row.type;
  formModel.category = row.category;
  formModel.tags = row.tags;
  formModel.content = row.content;
  formModel.source = row.source;
  existingFileName.value = row.fileName || '';
  removeFile.value = false;
  attachFile.value = null;
  dialogVisible.value = true;
  nextTick(() => formRef.value?.clearValidate());
}

async function handleSubmit() {
  if (!formRef.value)
    return;
  await formRef.value.validate();

  const hasAttach = !!(attachFile.value || (existingFileName.value && !removeFile.value));
  const hasContent = !!formModel.content.trim();
  if (!hasAttach && !hasContent) {
    ElMessage.error('附件和知识内容至少填写一项');
    return;
  }

  let fileUrl = '';
  if (attachFile.value) {
    const fd = new FormData();
    fd.append('file', attachFile.value);
    const { useUserStore } = await import('@/stores');
    const userStore = useUserStore();
    const headers: Record<string, string> = {
      Authorization: userStore.token ? `Bearer ${userStore.token}` : import.meta.env.VITE_CLIENT_ID,
      ClientID: import.meta.env.VITE_CLIENT_ID,
    };
    const baseURL = import.meta.env.VITE_API_URL || '';
    try {
      const uploadRes = await fetch(`${baseURL}/api/smartKnowledgeEntry/uploadFile`, { method: 'POST', headers, body: fd });
      const uploadJson = await uploadRes.json().catch(() => ({}));
      if (uploadRes.ok && uploadJson?.code === 200) {
        fileUrl = uploadJson.data || uploadJson.msg;
      }
      else {
        ElMessage.error(uploadJson?.msg || '文件上传失败，请检查 MinIO 服务');
        return;
      }
    }
    catch (error) {
      ElMessage.error('文件上传失败，请检查后端服务是否正常');
      return;
    }
  }

  const payload: Record<string, any> = {
    title: formModel.title.trim(),
    type: formModel.type,
    category: formModel.category,
    tags: formModel.tags.trim(),
    content: formModel.content.trim(),
    source: formModel.source.trim(),
  };
  if (fileUrl) {
    payload.fileUrl = fileUrl;
  }
  else if (removeFile.value) {
    payload.fileUrl = '';
  }
  // 否则不传 fileUrl，后端保留原值

  if (isEditMode.value && editId.value) {
    payload.id = editId.value;
    await post('/api/smartKnowledgeEntry/update', payload).json();
    ElMessage.success('编辑成功');
  }
  else {
    await post('/api/smartKnowledgeEntry/add', payload).json();
    ElMessage.success('添加成功');
  }

  dialogVisible.value = false;
  fetchTableData();
}

// ─── 查看 ───────────────────────────────────────────────────
const viewVisible = ref(false);
const viewRow = ref<KnowledgeEntry | null>(null);

function handleView(row: KnowledgeEntry) {
  viewRow.value = row;
  viewVisible.value = true;
}

// ─── 删除 ───────────────────────────────────────────────────
async function handleDelete(row: KnowledgeEntry) {
  await ElMessageBox.confirm(
    `<div class="confirm-body">
      <p class="confirm-main">确认删除「${row.title}」吗？</p>
      <p class="confirm-sub">删除后不可恢复。</p>
    </div>`,
    '删除确认',
    {
      dangerouslyUseHTMLString: true,
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning',
      confirmButtonClass: 'el-button--danger',
      customClass: 'knowledge-confirm-dialog',
    },
  );
  await del(`/api/smartKnowledgeEntry/${row.id}`).json();
  ElMessage.success('删除成功');
  fetchTableData();
}

async function handleDownloadFile(row: KnowledgeEntry) {
  await ElMessageBox.confirm(
    `<div class="confirm-body">
      <p class="confirm-main">确认下载文件「${row.fileName}」吗？</p>
      <p class="confirm-sub">文件将下载到本地。</p>
    </div>`,
    '下载确认',
    {
      dangerouslyUseHTMLString: true,
      confirmButtonText: '确定下载',
      cancelButtonText: '取消',
      type: 'info',
      customClass: 'knowledge-confirm-dialog knowledge-confirm-download',
    },
  );
  try {
    const { useUserStore } = await import('@/stores');
    const userStore = useUserStore();
    const baseURL = import.meta.env.VITE_API_URL || '';
    const res = await fetch(`${baseURL}/api/smartKnowledgeEntry/download/${row.id}`, {
      headers: {
        Authorization: userStore.token ? `Bearer ${userStore.token}` : import.meta.env.VITE_CLIENT_ID,
        ClientID: import.meta.env.VITE_CLIENT_ID,
      },
    });
    if (!res.ok) {
      ElMessage.error('文件下载失败');
      return;
    }
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = row.fileName!;
    a.click();
    URL.revokeObjectURL(url);
  }
  catch {
    ElMessage.error('文件下载失败');
  }
}

const authStore = useAuthStore();

const opColWidth = computed(() => {
  const count = [true, authStore.hasPermission('knowledge:edit'), authStore.hasPermission('knowledge:delete')].filter(Boolean).length;
  return count * 72;
});

onMounted(() => {
  fetchTypeOptions();
  fetchCategoryOptions();
  fetchTableData();
});
</script>

<template>
  <div class="knowledge-page">
    <!-- 页面标题栏 -->
    <div class="page-header">
      <div class="page-title-area">
        <el-icon class="title-icon">
          <Grid />
        </el-icon>
        <span class="page-title">知识库</span>
      </div>
      <div class="sync-info">
        最后同步时间：{{ lastSyncTime }}
      </div>
    </div>

    <!-- 搜索区域 -->
    <el-card shadow="never" class="search-card">
      <div class="search-row">
        <span class="search-label">搜索内容</span>
        <el-input
          v-model="searchTitle"
          placeholder="搜索知识条目"
          clearable
          class="search-input"
          @keyup.enter="handleSearch"
        />
        <span class="search-label">知识类型</span>
        <el-select v-model="searchType" placeholder="全部类型" clearable class="search-select">
          <el-option
            v-for="item in typeOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <span class="search-label">分类</span>
        <el-select v-model="searchCategory" placeholder="全部分类" clearable class="search-select">
          <el-option
            v-for="item in categoryOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">
          搜索
        </el-button>
        <el-button v-if="authStore.hasPermission('knowledge:sync')" :icon="Refresh" @click="handleSync">
          同步
        </el-button>
      </div>
    </el-card>

    <!-- 表格区域 -->
    <el-card shadow="never" class="table-card">
      <div class="table-header">
        <span class="table-title">知识条目</span>
        <el-button v-if="authStore.hasPermission('knowledge:add')" type="primary" @click="handleAdd">
          + 添加知识
        </el-button>
      </div>

      <el-table v-loading="loading" :data="tableData" style="width: 100%" border>
        <el-table-column prop="title" label="标题" min-width="160" show-overflow-tooltip />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="getTypeTag(row.type).type" size="small">
              {{ getTypeTag(row.type).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="分类" width="170">
          <template #default="{ row }">
            {{ getCategoryName(row.category) }}
          </template>
        </el-table-column>
        <el-table-column label="标签" min-width="160">
          <template #default="{ row }">
            <span class="tags-cell">
              <el-tag
                v-for="tag in formatTags(row.tags)"
                :key="tag"
                size="small"
                effect="plain"
                class="tag-item"
              >
                {{ tag }}
              </el-tag>
              <span v-if="!row.tags">-</span>
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="source" label="来源" width="130" show-overflow-tooltip />
        <el-table-column label="知识文件" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">
            <el-link v-if="row.fileName" type="primary" @click="handleDownloadFile(row)">
              {{ row.fileName }}
            </el-link>
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column label="向量数" width="90" align="center">
          <template #default="{ row }">
            <span class="vector-count">{{ row.vectorCount ?? 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" width="200">
          <template #default="{ row }">
            <span class="time-text">{{ row.updateTime ? row.updateTime : '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" :width="opColWidth" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="handleView(row)">
              查看
            </el-button>
            <el-button v-if="authStore.hasPermission('knowledge:edit')" type="primary" size="small" @click="handleEdit(row)">
              编辑
            </el-button>
            <el-button v-if="authStore.hasPermission('knowledge:delete')" type="danger" size="small" @click="handleDelete(row)">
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
            :page-sizes="[10, 20, 50]"
            prev-text="上一页"
            next-text="下一页"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
          />
        </el-config-provider>
      </div>
    </el-card>

    <!-- 新增 / 编辑 弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEditMode ? '编辑知识条目' : '添加知识'"
      width="600px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="formModel" :rules="rules" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="formModel.title" placeholder="请输入标题" clearable />
        </el-form-item>
        <el-form-item label="知识类型" prop="type">
          <el-select v-model="formModel.type" placeholder="请选择知识类型" style="width: 100%">
            <el-option
              v-for="item in typeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="分类" prop="category">
          <el-select v-model="formModel.category" placeholder="请选择分类" style="width: 100%" clearable>
            <el-option
              v-for="item in categoryOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="标签" prop="tags">
          <el-input v-model="formModel.tags" placeholder="多个标签用逗号分隔，如：照明,设计,规范" clearable />
        </el-form-item>
        <el-form-item label="附件">
          <div class="attach-upload-area">
            <input
              ref="attachFileInput"
              type="file"
              accept=".pdf,.doc,.docx,.ppt,.pptx"
              style="display:none"
              @change="handleAttachChange"
            >
            <!-- 已有原附件（编辑模式，未选新文件） -->
            <div v-if="existingFileName && !attachFile" class="attach-file-item attach-file-existing">
              <el-icon><Document /></el-icon>
              <span class="attach-file-name">{{ existingFileName }}</span>
              <el-tag size="small" type="info" effect="plain" style="margin-left:6px">
                已上传
              </el-tag>
              <el-icon class="attach-remove" @click="removeExistingFile">
                <Close />
              </el-icon>
            </div>
            <!-- 新选文件 -->
            <div v-if="attachFile" class="attach-file-item">
              <el-icon><Document /></el-icon>
              <span class="attach-file-name">{{ attachFile.name }}</span>
              <el-icon class="attach-remove" @click="removeAttach">
                <Close />
              </el-icon>
            </div>
            <!-- 上传按钮：无原文件 或 原文件已删除 -->
            <el-button v-if="!existingFileName && !attachFile" size="small" @click="triggerFileInput">
              + 上传文件
            </el-button>
            <div v-if="!existingFileName && !attachFile" class="attach-hint">
              支持 PDF、Word、PPT 等格式，单个文件不超过 50MB
            </div>
          </div>
        </el-form-item>
        <el-form-item label="知识内容" prop="content">
          <el-input
            v-model="formModel.content"
            type="textarea"
            :rows="5"
            placeholder="请输入知识内容"
          />
        </el-form-item>
        <el-form-item label="来源" prop="source">
          <el-input v-model="formModel.source" placeholder="如：国家标准、技术手册号" clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">
          取消
        </el-button>
        <el-button type="primary" @click="handleSubmit">
          确定
        </el-button>
      </template>
    </el-dialog>

    <!-- 查看弹窗 -->
    <el-dialog v-model="viewVisible" title="查看知识条目" width="600px" destroy-on-close>
      <el-descriptions v-if="viewRow" :column="1" border>
        <el-descriptions-item label="标题">
          {{ viewRow.title }}
        </el-descriptions-item>
        <el-descriptions-item label="知识类型">
          <el-tag :type="getTypeTag(viewRow.type).type" size="small">
            {{ getTypeTag(viewRow.type).label }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="分类">
          {{ getCategoryName(viewRow.category) }}
        </el-descriptions-item>
        <el-descriptions-item label="标签">
          <span v-if="viewRow.tags">
            <el-tag
              v-for="tag in formatTags(viewRow.tags)"
              :key="tag"
              size="small"
              effect="plain"
              class="tag-item"
            >
              {{ tag }}
            </el-tag>
          </span>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="来源">
          {{ viewRow.source || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="附件">
          <el-link v-if="viewRow.fileName" type="primary" @click="handleDownloadFile(viewRow)">
            <el-icon><Document /></el-icon>
            {{ viewRow.fileName }}
          </el-link>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="向量数">
          <span class="vector-count">{{ viewRow.vectorCount ?? 0 }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="知识内容">
          <div class="content-text">
            {{ viewRow.content }}
          </div>
        </el-descriptions-item>
        <el-descriptions-item label="更新时间">
          {{ viewRow.updateTime || '-' }}
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button type="primary" @click="viewVisible = false">
          关闭
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.knowledge-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 24px;

  // 页面标题栏
  .page-header {
    display: flex;
    align-items: center;
    justify-content: space-between;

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

    .sync-info {
      font-size: 13px;
      color: #909399;
    }
  }

  // 搜索卡片
  .search-card {
    :deep(.el-card__body) {
      padding: 16px 20px;
    }

    .search-row {
      display: flex;
      flex-wrap: wrap;
      gap: 10px;
      align-items: center;

      .search-label {
        flex-shrink: 0;
        font-size: 14px;
        color: #606266;
      }

      .search-input {
        width: 200px;
      }

      .search-select {
        width: 140px;
      }
    }
  }

  // 表格卡片
  .table-card {
    :deep(.el-card__body) {
      padding: 16px 20px;
    }

    .table-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 16px;

      .table-title {
        font-size: 15px;
        font-weight: 600;
        color: #303133;
      }

      .table-actions {
        display: flex;
        gap: 8px;
      }
    }

    .tags-cell {
      display: flex;
      flex-wrap: wrap;
      gap: 4px;
    }

    .tag-item {
      margin: 0;
    }

    .vector-count {
      font-weight: 600;
      color: #0057ff;
    }

    .time-text {
      font-size: 13px;
      color: #909399;
    }

    .pagination-bottom {
      display: flex;
      justify-content: flex-end;
      margin-top: 16px;
    }
  }

  .content-text {
    max-height: 300px;
    overflow-y: auto;
    line-height: 1.6;
    white-space: pre-wrap;
    word-break: break-all;
  }

  .attach-upload-area {
    display: flex;
    flex-direction: column;
    gap: 6px;
    width: 100%;
    padding: 12px;
    border: 1px dashed #d9d9d9;
    border-radius: 4px;

    .attach-hint {
      font-size: 12px;
      color: #909399;
    }

    .attach-file-item {
      display: flex;
      gap: 6px;
      align-items: center;
      font-size: 13px;
      color: #303133;

      .attach-file-name {
        flex: 1;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
        max-width: 320px;
      }

      .attach-remove {
        cursor: pointer;
        color: #909399;

        &:hover { color: #f56c6c; }
      }
    }

    .attach-file-existing {
      background: #f5f7fa;
      border-radius: 4px;
      padding: 6px 8px;
    }
  }
}
</style>

<style lang="scss">
.knowledge-confirm-dialog {
  .el-message-box__header {
    padding-bottom: 12px;
    border-bottom: 1px solid #f0f0f0;
  }

  .el-message-box__title {
    font-size: 16px;
    font-weight: 600;
  }

  .el-message-box__content {
    padding: 20px 24px 8px;
  }

  .confirm-body {
    .confirm-main {
      margin: 0 0 6px;
      font-size: 14px;
      color: #303133;
      font-weight: 500;
      word-break: break-all;
    }

    .confirm-sub {
      margin: 0;
      font-size: 13px;
      color: #909399;
    }
  }

  .el-message-box__btns {
    padding: 12px 24px 20px;
    gap: 8px;
  }
}

.knowledge-confirm-download {
  .el-message-box__status {
    color: #409eff !important;
  }
}
</style>
