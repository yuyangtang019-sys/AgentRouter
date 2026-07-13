<script setup lang="ts">
import { getUserRoleDict } from '@/api/dict';
import { onMounted } from 'vue';

onMounted(async () => {
  try {
    console.log('开始获取角色数据...');
    const res = await getUserRoleDict();
    console.log('API响应:', res);
  } catch (error) {
    console.error('获取角色数据失败:', error);
  }
});
</script>

<template>
  <div>
    <h1>测试字典API</h1>
    <p>请查看控制台输出</p>
  </div>
</template>