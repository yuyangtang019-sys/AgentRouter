<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus';
import type { LoginDTO } from '@/api/auth/types';
import { useRoute, useRouter } from 'vue-router';
import { login } from '@/api';
import logoPng from '@/assets/images/logo.png';
import { useUserStore } from '@/stores';

const userStore = useUserStore();
const router = useRouter();
const route = useRoute();

const loading = ref(false);
const formRef = ref<FormInstance>();

const formModel = reactive<LoginDTO>({
  username: '',
  password: '',
  clientId: import.meta.env.VITE_CLIENT_ID,
  grantType: 'password',
  tenantId: '000000',
  uuid: 'a5705def96be468f80e4b8bde3127c31',
});

const rules: FormRules<LoginDTO> = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
};

async function handleSubmit() {
  if (!formRef.value) {
    return;
  }
  await formRef.value.validate();

  loading.value = true;
  try {
    const res = await login(formModel);
    const token = res?.data?.access_token || res?.data?.token || res?.token;
    if (!token) {
      // ElMessage.error('登录失败');
      return;
    }

    userStore.setToken(token);
    if (res?.data?.userInfo) {
      userStore.setUserInfo(res.data.userInfo);
    }
    else if (res?.data?.username) {
      userStore.setUserInfo({
        userId: Number(res.data.userId),
        username: res.data.username,
        nickName: res.data.nickname,
        token,
      });
    }
    if (res?.data?.role !== undefined && res.data.role !== null) {
      userStore.setUserRole(res.data.role);
    }
    userStore.closeLoginDialog();
    ElMessage.success('登录成功');

    router.replace({
      name: 'chat',
      query: {
        newChat: '1',
      },
    });
  }
  catch (error) {
    console.error('请求错误:', error);
  }
  finally {
    loading.value = false;
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-card">
      <div class="brand">
        <img :src="logoPng" alt="logo" class="logo">
        <span>AgentRouter</span>
      </div>
      <h2>登录后使用完整功能</h2>

      <el-form ref="formRef" :model="formModel" :rules="rules" @submit.prevent="handleSubmit">
        <el-form-item prop="username">
          <el-input v-model="formModel.username" placeholder="请输入用户名" size="large" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="formModel.password" type="password" placeholder="请输入密码" show-password size="large" />
        </el-form-item>
        <el-button type="primary" size="large" class="w-full" :loading="loading" @click="handleSubmit">
          登录
        </el-button>
      </el-form>
    </div>
  </div>
</template>

<style scoped lang="scss">
.login-page {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background:
    radial-gradient(circle at 18% 22%, rgb(126 182 255 / 28%), transparent 42%),
    radial-gradient(circle at 86% 72%, rgb(103 217 255 / 22%), transparent 44%),
    #f5f7fb;
}

.login-card {
  width: 420px;
  padding: 34px 30px;
  background: rgb(255 255 255 / 92%);
  border: 1px solid #d9e7ff;
  border-radius: 20px;
  box-shadow: 0 16px 42px rgb(0 24 60 / 10%);

  h2 {
    margin: 16px 0 20px;
    font-size: 24px;
    font-weight: 700;
    color: #101828;
  }
}

.brand {
  display: inline-flex;
  gap: 8px;
  align-items: center;
  padding: 6px 10px;
  background: #f0f6ff;
  border-radius: 12px;
  font-weight: 600;
  color: #1f2a44;
}

.logo {
  width: 24px;
  height: 24px;
}
</style>
