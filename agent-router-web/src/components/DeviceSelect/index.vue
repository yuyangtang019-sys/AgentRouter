<!-- 选择设备 -->
<script setup lang="ts">
import Popover from '@/components/Popover/index.vue'

interface Device {
  id: string
  name: string
  type: string
}

const deviceList: Device[] = [
  { id: '1', name: 'AgentRouter-G2-001', type: '网关设备' },
  { id: '2', name: 'AgentRouter-G2-002', type: '网关设备' },
  { id: '3', name: 'Sensor-A01', type: '传感器' },
  { id: '4', name: 'Sensor-A02', type: '传感器' },
  { id: '5', name: 'Controller-B01', type: '控制器' },
  { id: '6', name: 'Controller-B02', type: '控制器' },
  { id: '7', name: 'Actuator-C01', type: '执行器' },
  { id: '8', name: 'Gateway-D01', type: '边缘网关' },
]

const selectedDevice = ref<Device | null>(null)
const currentDeviceName = computed(() => selectedDevice.value?.name ?? '选择设备')

const popoverStyle = ref({
  width: '280px',
  padding: '4px',
  maxHeight: '260px',
  overflowY: 'auto',
  overflowX: 'visible',
  background: 'var(--el-bg-color, #fff)',
  border: '1px solid var(--el-border-color-light)',
  borderRadius: '8px',
  boxShadow: '0 2px 12px 0 rgba(0, 0, 0, 0.1)',
})
const popoverRef = ref()

function handleClick(item: Device) {
  selectedDevice.value = item
  popoverRef.value?.hide?.()
}
</script>

<template>
  <div class="device-select">
    <Popover
      ref="popoverRef"
      placement="top-start"
      :offset="[4, 0]"
      popover-class="popover-content"
      :popover-style="popoverStyle"
      trigger="clickTarget"
    >
      <template #trigger>
        <div
          class="device-select-box select-none flex items-center gap-4px p-10px rounded-10px cursor-pointer font-size-12px"
        >
          <el-icon class="device-select-box-icon font-size-14px">
            <Monitor />
          </el-icon>
          <div class="device-select-box-text font-size-12px">
            {{ currentDeviceName }}
          </div>
        </div>
      </template>

      <div class="popover-content-box">
        <div
          v-for="item in deviceList"
          :key="item.id"
          class="popover-content-box-item w-full rounded-8px select-none transition-all transition-duration-300 flex items-center px-4px py-4px pr-8px font-size-12px line-height-16px hover:cursor-pointer hover:bg-[rgba(0,0,0,.04)]"
          :class="{ 'is-select': selectedDevice?.id === item.id }"
          @click="handleClick(item)"
        >
          <el-icon class="mr-6px font-size-12px c-[rgba(0,0,0,.4)]">
            <Monitor />
          </el-icon>
          <span class="text-overflow">{{ item.name }}</span>
          <span class="device-type font-size-11px c-[rgba(0,0,0,.4)] ml-auto px-10px pl-16px shrink-0 whitespace-nowrap">{{ item.type }}</span>
          <el-icon v-if="selectedDevice?.id === item.id" class="ml-6px">
            <Check />
          </el-icon>
        </div>
      </div>
    </Popover>
  </div>
</template>

<style scoped lang="scss">
.device-select-box {
  color: var(--el-color-primary, #409eff);
  background: var(--el-color-primary-light-9, rgb(235.9 245.3 255));
  border: 1px solid var(--el-color-primary, #409eff);
  border-radius: 10px;
}
.popover-content-box {
  display: flex;
  flex-direction: column;
  gap: 4px;

  .popover-content-box-item.is-select {
    font-weight: 700;
    color: var(--el-color-primary, #409eff);
  }

  // 滚动条样式
  &::-webkit-scrollbar {
    width: 4px;
  }
  &::-webkit-scrollbar-track {
    background: #f5f5f5;
  }
  &::-webkit-scrollbar-thumb {
    background: #cccccc;
    border-radius: 4px;
  }
}
</style>
