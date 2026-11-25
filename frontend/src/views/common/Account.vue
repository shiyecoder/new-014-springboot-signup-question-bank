<template>
  <div class="account">
    <div class="panel head">
      <el-avatar :size="64" :src="form.avatar">{{ (form.realName || 'U')[0] }}</el-avatar>
      <div style="flex: 1">
        <h2 style="font-size: 19px">{{ form.realName || form.username }}</h2>
        <div class="small muted">
          {{ roleText }} · 账号 {{ form.username }} · 上次登录 {{ form.lastLoginAt || '—' }}
        </div>
      </div>
      <el-button @click="goHome">返回工作台</el-button>
    </div>

    <div class="two">
      <div class="panel">
        <h3 style="font-size: 16px; margin-bottom: 14px">基本资料</h3>
        <el-form :model="form" label-width="88px">
          <el-form-item label="头像">
            <div class="row">
              <el-avatar :size="48" :src="form.avatar">{{ (form.realName || 'U')[0] }}</el-avatar>
              <el-upload :show-file-list="false" :http-request="doUpload" accept=".jpg,.jpeg,.png,.webp">
                <el-button size="small" :loading="uploading">上传新头像</el-button>
              </el-upload>
              <span class="small muted">支持 jpg / png，建议 300×300 以上</span>
            </div>
          </el-form-item>
          <el-form-item label="真实姓名">
            <el-input v-model="form.realName" placeholder="与证件一致" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" maxlength="11" placeholder="用于接收审核与考试通知" />
          </el-form-item>
          <el-form-item label="角色">
            <el-tag type="primary" effect="plain">{{ roleText }}</el-tag>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="saveProfile">保存资料</el-button>
          </el-form-item>
        </el-form>
      </div>

      <div class="panel">
        <h3 style="font-size: 16px; margin-bottom: 14px">修改密码</h3>
        <el-form :model="pwd" label-width="88px">
          <el-form-item label="原密码">
            <el-input v-model="pwd.oldPassword" type="password" show-password placeholder="请输入当前密码" />
          </el-form-item>
          <el-form-item label="新密码">
            <el-input v-model="pwd.newPassword" type="password" show-password placeholder="不少于 6 位" />
          </el-form-item>
          <el-form-item label="确认密码">
            <el-input v-model="pwd.confirm" type="password" show-password placeholder="再次输入新密码" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="changing" @click="changePassword">修改密码</el-button>
          </el-form-item>
        </el-form>
        <el-alert type="info" :closable="false" show-icon
                  title="修改密码后当前登录仍然有效，下次登录请使用新密码。" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getProfile, updatePassword, updateProfile, uploadFile } from '@/api'
import { state, homePath, refreshProfile } from '@/store/user'
import { ROLE_TEXT } from '@/utils/format'

const router = useRouter()
const saving = ref(false)
const changing = ref(false)
const uploading = ref(false)
const form = reactive({ username: '', realName: '', phone: '', avatar: '', lastLoginAt: '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const roleText = computed(() => {
  const role = (state.userInfo && state.userInfo.roleCode) || 'CANDIDATE'
  return ROLE_TEXT[role] || role
})

async function load() {
  const data = await getProfile()
  Object.assign(form, data.userInfo)
}

async function doUpload(option) {
  uploading.value = true
  try {
    const data = await uploadFile(option.file, 'avatar')
    form.avatar = data.url
    await updateProfile({ avatar: data.url, realName: form.realName, phone: form.phone })
    await refreshProfile()
    ElMessage.success('头像已更新')
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    uploading.value = false
  }
}

async function saveProfile() {
  if (!form.realName) {
    ElMessage.warning('请填写真实姓名')
    return
  }
  saving.value = true
  try {
    await updateProfile({ realName: form.realName, phone: form.phone, avatar: form.avatar })
    await refreshProfile()
    ElMessage.success('资料已保存')
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    saving.value = false
  }
}

async function changePassword() {
  if (!pwd.oldPassword || !pwd.newPassword) {
    ElMessage.warning('请填写原密码与新密码')
    return
  }
  if (pwd.newPassword !== pwd.confirm) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  if (pwd.newPassword.length < 6) {
    ElMessage.warning('新密码不少于 6 位')
    return
  }
  changing.value = true
  try {
    await updatePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码已修改')
    pwd.oldPassword = ''
    pwd.newPassword = ''
    pwd.confirm = ''
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    changing.value = false
  }
}

function goHome() {
  router.push(homePath(state.userInfo && state.userInfo.roleCode))
}

onMounted(load)
</script>

<style scoped>
.account { max-width: 1000px; margin: 24px auto; padding: 0 24px; }
.head { display: flex; align-items: center; gap: 16px; margin-bottom: 16px; }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
</style>
