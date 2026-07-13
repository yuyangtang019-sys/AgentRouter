<script setup lang="ts">
import * as echarts from 'echarts';
import zhCn from 'element-plus/es/locale/lang/zh-cn';
import { computed, nextTick, onMounted, onUnmounted, reactive, ref } from 'vue';

import { post } from '@/utils/request';

interface DeviceRecord {
  id?: number;
  deviceId: string;
  deviceType: string;
  customer: string;
  status?: number;
  lastHeartbeatTime?: string;
  createTime?: string;
  updateTime?: string;
  deleted?: number;
}

interface PageResponse {
  code: number;
  message?: string;
  msg?: string;
  data?: {
    records?: DeviceRecord[];
    total?: number;
    size?: number;
    current?: number;
  };
}

const deviceTypeMap: Record<string, string> = {
  LIGHT: '智能灯光',
  SENSOR: '环境传感器',
  CONTROLLER: '智能网关',
  ACTUATOR: '执行元件',
};

const deviceTypeOptions = [
  { label: '智能灯光', value: 'LIGHT' },
  { label: '环境传感器', value: 'SENSOR' },
  { label: '智能网关', value: 'CONTROLLER' },
  { label: '执行元件', value: 'ACTUATOR' },
];

const statusOptions = [
  { label: '在线', value: 1 },
  { label: '离线', value: 0 },
  { label: '故障', value: 2 },
];

// ---- 统计卡片（mock数据，功能待实现）----
const statCards = [
  { label: '我的AI模组设备总数', value: '1,284', trend: '+12%', trendUp: true, icon: 'Monitor', color: '#3b82f6' },
  { label: '今日指令触发次数', value: '15,620', trend: '+5%', trendUp: true, icon: 'Connection', color: '#10b981' },
  { label: '设备响应成功率', value: '99.8%', trend: '稳定', trendUp: true, icon: 'CircleCheck', color: '#f59e0b' },
  { label: '今日数据传输量', value: '1.2GB', trend: '详比', trendUp: null, icon: 'Upload', color: '#6366f1' },
];

// ---- 图表 ----
const lineChartRef = ref<HTMLDivElement>();
const pieChartRef = ref<HTMLDivElement>();
let lineChart: echarts.ECharts | null = null;
let pieChart: echarts.ECharts | null = null;

function initLineChart() {
  if (!lineChartRef.value)
    return;
  lineChart = echarts.init(lineChartRef.value);
  lineChart.setOption({
    grid: { top: 20, right: 16, bottom: 32, left: 48 },
    xAxis: {
      type: 'category',
      data: Array.from({ length: 7 }, (_, i) => {
        const d = new Date();
        d.setDate(d.getDate() - 6 + i);
        return `${d.getMonth() + 1}-${String(d.getDate()).padStart(2, '0')}`;
      }),
      axisLine: { lineStyle: { color: '#e5e7eb' } },
      axisTick: { show: false },
      axisLabel: { color: '#9ca3af', fontSize: 12 },
    },
    yAxis: {
      type: 'value',
      min: 0,
      max: 18000,
      interval: 3000,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#9ca3af', fontSize: 12 },
      splitLine: { lineStyle: { color: '#f3f4f6' } },
    },
    series: [{
      type: 'line',
      data: [12400, 13200, 15800, 14600, 16200, 15400, 15620],
      smooth: true,
      symbol: 'circle',
      symbolSize: 6,
      lineStyle: { color: '#3b82f6', width: 2 },
      itemStyle: { color: '#3b82f6' },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(59,130,246,0.15)' },
          { offset: 1, color: 'rgba(59,130,246,0)' },
        ]),
      },
    }],
    tooltip: { trigger: 'axis', backgroundColor: '#fff', borderColor: '#e5e7eb', textStyle: { color: '#374151' } },
  });
}

function initPieChart() {
  if (!pieChartRef.value)
    return;
  pieChart = echarts.init(pieChartRef.value);
  pieChart.setOption({
    legend: {
      bottom: 0,
      icon: 'circle',
      itemWidth: 10,
      itemHeight: 10,
      textStyle: { color: '#6b7280', fontSize: 12 },
      data: ['灯光设备', '传感器', '控制器', '执行元件'],
    },
    series: [{
      type: 'pie',
      radius: ['40%', '68%'],
      center: ['50%', '44%'],
      data: [
        { value: 42, name: '灯光设备', itemStyle: { color: '#3b82f6' } },
        { value: 28, name: '传感器', itemStyle: { color: '#10b981' } },
        { value: 18, name: '控制器', itemStyle: { color: '#f59e0b' } },
        { value: 12, name: '执行元件', itemStyle: { color: '#ef4444' } },
      ],
      label: { show: false },
      emphasis: { scale: true, scaleSize: 6 },
    }],
    tooltip: { trigger: 'item', formatter: '{b}: {d}%', backgroundColor: '#fff', borderColor: '#e5e7eb', textStyle: { color: '#374151' } },
  });
}

// ---- 设备列表 ----
const loading = ref(false);
const tableData = ref<DeviceRecord[]>([]);
const currentPage = ref(1);
const pageSize = ref(10);
const total = ref(0);
const maxPage = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)));
const BACKEND_PAGE_STARTS_AT_ZERO = true;

const searchKeyword = ref('');
const filterVisible = ref(false);
const filterForm = reactive({ deviceType: '', status: null as number | null });

const dialogVisible = ref(false);
const formModel = reactive({ deviceId: '', deviceType: '', customer: '', status: 1 });

async function fetchTableData() {
  loading.value = true;
  try {
    const backendCurrent = BACKEND_PAGE_STARTS_AT_ZERO ? currentPage.value - 1 : currentPage.value;
    const payload = {
      params: {
        customer: searchKeyword.value || null,
        deviceType: filterForm.deviceType || null,
        status: filterForm.status,
        deleted: 0,
      },
      current: backendCurrent,
      pageSize: pageSize.value,
      page: {
        records: [],
        total: 0,
        size: pageSize.value,
        current: backendCurrent,
        orders: [{ column: 'id', asc: false }],
        optimizeCountSql: {},
        searchCount: {},
        optimizeJoinOfCountSql: true,
        maxLimit: 100,
        countId: null,
        pages: 0,
      },
    };
    const res = await post('/api/smartDeviceInfo/findPage', payload).json<PageResponse>();
    if (res?.code === 200) {
      tableData.value = res?.data?.records || [];
      total.value = res?.data?.total || 0;
      if (typeof res?.data?.current === 'number') {
        const serverPage = BACKEND_PAGE_STARTS_AT_ZERO ? res.data.current + 1 : res.data.current;
        currentPage.value = Math.min(Math.max(1, serverPage), maxPage.value);
      }
    }
  }
  finally {
    loading.value = false;
  }
}

function handleSearch() {
  currentPage.value = 1;
  fetchTableData();
}

function handleFilter() {
  filterVisible.value = false;
  currentPage.value = 1;
  fetchTableData();
}

function handleResetFilter() {
  filterForm.deviceType = '';
  filterForm.status = null;
  filterVisible.value = false;
  currentPage.value = 1;
  fetchTableData();
}

function handleSizeChange(val: number) {
  pageSize.value = val;
  currentPage.value = 1;
  fetchTableData();
}

function handleCurrentChange(val: number) {
  currentPage.value = Math.min(Math.max(1, val), maxPage.value);
  fetchTableData();
}

function handleEdit(row: DeviceRecord) {
  Object.assign(formModel, { deviceId: row.deviceId, deviceType: row.deviceType, customer: row.customer, status: row.status ?? 1 });
  dialogVisible.value = true;
}

function handleResize() {
  lineChart?.resize();
  pieChart?.resize();
}

onMounted(async () => {
  await fetchTableData();
  await nextTick();
  initLineChart();
  initPieChart();
  window.addEventListener('resize', handleResize);
});

onUnmounted(() => {
  lineChart?.dispose();
  pieChart?.dispose();
  window.removeEventListener('resize', handleResize);
});
</script>

<template>
  <div class="device-page">
    <!-- 页头 -->
    <div class="page-header">
      <h1 class="page-title">
        设备监控与统计分析
      </h1>
      <div v-if="false" class="header-right">
        <el-date-picker
          type="daterange"
          range-separator="~"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          size="small"
          style="width: 220px"
        />
        <el-button type="primary" size="small">
          新增设备
        </el-button>
      </div>
    </div>

    <!-- 统计卡片 -->
    <div class="stat-cards">
      <div v-for="card in statCards" :key="card.label" class="stat-card">
        <div class="stat-card-top">
          <div class="stat-icon" :style="{ background: `${card.color}18`, color: card.color }">
            <el-icon :size="20">
              <component :is="card.icon" />
            </el-icon>
          </div>
          <span
            class="stat-trend"
            :class="{
              'trend-up': card.trendUp === true,
              'trend-stable': card.trendUp === null,
            }"
          >{{ card.trend }}</span>
        </div>
        <div class="stat-value">
          {{ card.value }}
        </div>
        <div class="stat-label">
          {{ card.label }}
        </div>
      </div>
    </div>

    <!-- 图表区域 -->
    <div class="chart-row">
      <div class="chart-card">
        <div class="chart-title">
          <el-icon color="#3b82f6">
            <TrendCharts />
          </el-icon>
          近7天指令触发趋势
        </div>
        <div ref="lineChartRef" class="chart-body" />
      </div>
      <div class="chart-card">
        <div class="chart-title">
          <el-icon color="#f59e0b">
            <PieChart />
          </el-icon>
          AI模组设备类型分布
        </div>
        <div ref="pieChartRef" class="chart-body" />
      </div>
    </div>

    <!-- 设备列表 -->
    <div class="table-card">
      <div class="table-header">
        <span class="table-title">模组设备列表</span>
        <div class="table-toolbar">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索设备ID/所属客户"
            size="small"
            clearable
            style="width: 220px"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>

          <el-popover
            v-model:visible="filterVisible"
            placement="bottom-end"
            :width="260"
            trigger="click"
          >
            <template #reference>
              <el-button size="small" :type="(filterForm.deviceType || filterForm.status !== null) ? 'primary' : 'default'">
                <el-icon><Filter /></el-icon>
                筛选
              </el-button>
            </template>
            <div class="filter-popover">
              <div class="filter-item">
                <label>设备类型</label>
                <el-select v-model="filterForm.deviceType" placeholder="全部类型" clearable size="small" style="width: 100%">
                  <el-option v-for="o in deviceTypeOptions" :key="o.value" :label="o.label" :value="o.value" />
                </el-select>
              </div>
              <div class="filter-item">
                <label>设备状态</label>
                <el-select v-model="filterForm.status" placeholder="全部状态" clearable size="small" style="width: 100%">
                  <el-option v-for="o in statusOptions" :key="o.value" :label="o.label" :value="o.value" />
                </el-select>
              </div>
              <div class="filter-footer">
                <el-button size="small" @click="handleResetFilter">
                  重置
                </el-button>
                <el-button type="primary" size="small" @click="handleFilter">
                  确定
                </el-button>
              </div>
            </div>
          </el-popover>
        </div>
      </div>

      <el-table v-loading="loading" :data="tableData" style="width: 100%" :header-cell-style="{ background: '#f9fafb', color: '#6b7280', fontWeight: '500' }">
        <el-table-column prop="deviceId" label="设备ID" min-width="160" />
        <el-table-column prop="deviceType" label="类型" width="130">
          <template #default="{ row }">
            {{ deviceTypeMap[row.deviceType] || row.deviceType }}
          </template>
        </el-table-column>
        <el-table-column prop="customer" label="所属客户" min-width="150" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <span v-if="row.status === 1" class="status-badge online">在线</span>
            <span v-else-if="row.status === 0" class="status-badge offline">离线</span>
            <span v-else-if="row.status === 2" class="status-badge fault">故障</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="lastHeartbeatTime" label="最后心跳时间" width="180" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="handleEdit(row)">
              参数详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-config-provider :locale="zhCn">
          <el-pagination
            background
            layout="total, sizes, prev, pager, next"
            :total="total"
            :current-page="currentPage"
            :page-size="pageSize"
            :page-sizes="[10, 20, 50]"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
          />
        </el-config-provider>
      </div>
    </div>

    <!-- 参数详情弹窗（只读） -->
    <el-dialog v-model="dialogVisible" title="参数详情" width="480px" destroy-on-close>
      <el-form :model="formModel" label-width="88px">
        <el-form-item label="设备ID" prop="deviceId">
          <el-input v-model="formModel.deviceId" placeholder="如：AI-IOT-8829-X" readonly />
        </el-form-item>
        <el-form-item label="设备类型" prop="deviceType">
          <el-select v-model="formModel.deviceType" placeholder="请选择" style="width: 100%" disabled>
            <el-option v-for="o in deviceTypeOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属客户" prop="customer">
          <el-input v-model="formModel.customer" placeholder="如：万科物业管理部" readonly />
        </el-form-item>
        <el-form-item label="设备状态">
          <el-select v-model="formModel.status" style="width: 100%" disabled>
            <el-option v-for="o in statusOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">
          关闭
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.device-page {
  padding: 24px;
  background: #f9fafb;
  min-height: 100%;

  // 页头
  .page-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 20px;
    .page-title {
      margin: 0;
      font-size: 20px;
      font-weight: 700;
      color: #111827;
    }
  }

  // 统计卡片
  .stat-cards {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 16px;
    margin-bottom: 20px;
    .stat-card {
      padding: 20px;
      background: #fff;
      border-radius: 12px;
      box-shadow: 0 1px 3px rgb(0 0 0 / 6%);
      .stat-card-top {
        display: flex;
        align-items: center;
        justify-content: space-between;
        margin-bottom: 12px;
      }
      .stat-icon {
        display: flex;
        align-items: center;
        justify-content: center;
        width: 40px;
        height: 40px;
        border-radius: 10px;
      }
      .stat-trend {
        font-size: 12px;
        font-weight: 500;
        color: #9ca3af;
        &.trend-up {
          color: #10b981;
        }
        &.trend-stable {
          color: #9ca3af;
        }
      }
      .stat-value {
        font-size: 28px;
        font-weight: 700;
        color: #111827;
        line-height: 1.2;
        margin-bottom: 6px;
      }
      .stat-label {
        font-size: 13px;
        color: #6b7280;
      }
    }
  }

  // 图表区域
  .chart-row {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 16px;
    margin-bottom: 20px;
    .chart-card {
      padding: 20px;
      background: #fff;
      border-radius: 12px;
      box-shadow: 0 1px 3px rgb(0 0 0 / 6%);
      .chart-title {
        display: flex;
        align-items: center;
        gap: 6px;
        margin-bottom: 16px;
        font-size: 14px;
        font-weight: 600;
        color: #374151;
      }
      .chart-body {
        height: 200px;
      }
    }
  }

  // 设备列表
  .table-card {
    padding: 20px;
    background: #fff;
    border-radius: 12px;
    box-shadow: 0 1px 3px rgb(0 0 0 / 6%);
    .table-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 16px;
      .table-title {
        font-size: 15px;
        font-weight: 600;
        color: #111827;
      }
      .table-toolbar {
        display: flex;
        align-items: center;
        gap: 8px;
      }
    }
    .pagination-wrap {
      display: flex;
      justify-content: flex-end;
      margin-top: 16px;
    }
  }
}

// 状态徽标
.status-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
  &::before {
    content: '';
    display: inline-block;
    width: 6px;
    height: 6px;
    border-radius: 50%;
    margin-right: 5px;
  }
  &.online {
    color: #059669;
    background: #d1fae5;
    &::before { background: #10b981; }
  }
  &.offline {
    color: #6b7280;
    background: #f3f4f6;
    &::before { background: #9ca3af; }
  }
  &.fault {
    color: #dc2626;
    background: #fee2e2;
    &::before { background: #ef4444; }
  }
}

// 筛选弹窗
.filter-popover {
  .filter-item {
    margin-bottom: 12px;
    label {
      display: block;
      margin-bottom: 6px;
      font-size: 13px;
      color: #374151;
      font-weight: 500;
    }
  }
  .filter-footer {
    display: flex;
    justify-content: flex-end;
    gap: 8px;
    padding-top: 4px;
    border-top: 1px solid #f3f4f6;
    margin-top: 4px;
    padding-bottom: 0;
  }
}
</style>
