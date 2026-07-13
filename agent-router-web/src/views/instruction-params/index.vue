<script setup lang="ts">
interface ParamRecord {
  name: string;
  identifier: string;
  type: string;
  description: string;
  example: string;
  required: string;
}

const tableData: ParamRecord[] = [
  {
    name: '开关状态',
    identifier: 'open',
    type: 'boolean',
    description: '控制灯光开关状态',
    example: '1 (开启) 或 0 (关闭)',
    required: '是',
  },
  {
    name: '亮度',
    identifier: 'bright',
    type: 'integer',
    description: '灯光亮度值',
    example: '80 (0-100范围)',
    required: '是',
  },
  {
    name: '色温',
    identifier: 'color_temp',
    type: 'integer',
    description: '灯光色温值',
    example: '4000 (2700-6500K范围)',
    required: '否',
  },
  {
    name: '模式',
    identifier: 'mode',
    type: 'enum',
    description: '预设灯光模式',
    example: '1 (阅读), 2 (观影), 3 (睡眠), 4 (工作), 5 (浪漫)',
    required: '否',
  },
  {
    name: '渐变时间',
    identifier: 'fade_time',
    type: 'integer',
    description: '灯光变化渐变时间',
    example: '1000 (单位: 毫秒)',
    required: '否',
  },
  {
    name: '场景ID',
    identifier: 'scene_id',
    type: 'string',
    description: '自定义场景标识',
    example: '"reading_mode" 或 "movie_night"',
    required: '否',
  },
];

const commandExamples = [
  {
    label: '阅读模式指令',
    json: JSON.stringify({ command: { open: 1, bright: 80, mode: 1, color_temp: 4000, fade_time: 500 } }, null, 2),
  },
  {
    label: '观影模式指令',
    json: JSON.stringify({ command: { open: 1, bright: 30, mode: 2, color_temp: 2700, fade_time: 1000 } }, null, 2),
  },
  {
    label: '睡眠模式指令',
    json: JSON.stringify({ command: { open: 0, bright: 0, mode: 3, fade_time: 3000 } }, null, 2),
  },
];
</script>

<template>
  <div class="instruction-params-page">
    <h1 class="page-title">
      指令参数
    </h1>

    <!-- 说明区域 -->
    <div class="info-box">
      <el-icon class="info-icon">
        <InfoFilled />
      </el-icon>
      <span>指令参数说明：以下是照明设备控制指令的标准化参数定义，AI助手会根据这些参数生成具体的设备控制指令。</span>
    </div>

    <!-- 参数表格 -->
    <el-card shadow="never" class="section-card">
      <el-table :data="tableData" border style="width: 100%">
        <el-table-column prop="name" label="参数名称" width="110" align="center" />
        <el-table-column prop="identifier" label="标识符" width="120" align="center" />
        <el-table-column prop="type" label="类型" width="100" align="center" />
        <el-table-column prop="description" label="描述" align="center" />
        <el-table-column prop="example" label="示例值" align="center" />
        <el-table-column prop="required" label="必填" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.required === '是' ? 'danger' : 'info'" size="small">
              {{ row.required }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 指令示例区域 -->
    <el-card shadow="never" class="section-card">
      <template #header>
        <span class="card-title">指令示例</span>
      </template>
      <div class="examples-grid">
        <div v-for="example in commandExamples" :key="example.label" class="example-item">
          <div class="example-label">
            {{ example.label }}
          </div>
          <pre class="example-code">{{ example.json }}</pre>
        </div>
      </div>
    </el-card>
  </div>
</template>

<style scoped lang="scss">
.instruction-params-page {
  padding: 24px;
  height: 100%;
  overflow-y: auto;
  box-sizing: border-box;

  .page-title {
    margin: 0 0 20px;
    font-size: 24px;
    font-weight: 700;
    color: #303133;
  }

  .info-box {
    display: flex;
    gap: 10px;
    align-items: flex-start;
    padding: 12px 16px;
    margin-bottom: 20px;
    font-size: 14px;
    color: #1d4ed8;
    background-color: #eff6ff;
    border: 1px solid #bfdbfe;
    border-radius: 8px;

    .info-icon {
      flex-shrink: 0;
      margin-top: 2px;
      font-size: 16px;
    }
  }

  .section-card {
    margin-bottom: 20px;
    overflow-x: auto;
    border-radius: 8px;

    .card-title {
      font-size: 15px;
      font-weight: 600;
      color: #303133;
    }
  }

  .examples-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
    gap: 16px;

    .example-item {
      .example-label {
        margin-bottom: 8px;
        font-size: 14px;
        font-weight: 600;
        color: #303133;
      }

      .example-code {
        padding: 12px 16px;
        margin: 0;
        overflow-x: auto;
        font-family: 'Courier New', Courier, monospace;
        font-size: 13px;
        line-height: 1.6;
        color: #374151;
        white-space: pre-wrap;
        background-color: #f3f4f6;
        border-radius: 6px;
      }
    }
  }
}
</style>
