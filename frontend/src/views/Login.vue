<template>
  <div class="login">
    <div class="bg"></div>
    <div class="card">
      <section class="intro">
        <div class="brand"><span class="dot">证</span>职考通 · 考证服务平台</div>
        <h1>报名、刷题、模考、查分<br />一个入口走完</h1>
        <p class="slogan">材料在线提交、审核进度可查，练习与模考记录直接汇成学情报告，机构按批次看通过率。</p>
        <ul class="points">
          <li><b>报名审核</b>材料清单逐项打勾，缺项一键退回补正</li>
          <li><b>题库训练</b>按工种等级分章节，错题自动收录</li>
          <li><b>模拟考试</b>真实时长组卷，交卷即出分与解析</li>
        </ul>
        <div class="stats">
          <div><b class="mono">10</b><span>在办考试批次</span></div>
          <div><b class="mono">59</b><span>题库题目</span></div>
          <div><b class="mono">3</b><span>端分离角色</span></div>
        </div>
        <div class="roles">考生 · 审核员 · 机构管理员 三端分离，按角色进入对应工作台</div>
      </section>

      <section class="form">
        <h2>登录</h2>
        <p class="sub muted">使用报名手机号或机构分配账号登录</p>
        <el-form :model="form" @keyup.enter="onSubmit">
          <el-form-item>
            <el-input v-model="form.username" size="large" placeholder="登录账号 / 手机号" :prefix-icon="User" />
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.password" type="password" size="large" show-password
                      placeholder="登录密码" :prefix-icon="Lock" />
          </el-form-item>
          <div class="row small" style="margin: 2px 0 14px">
            <span class="muted">记住登录状态</span>
            <span class="spacer"></span>
            <el-link type="primary" :underline="false" @click="tip">忘记密码？</el-link>
          </div>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="onSubmit">
            进入系统
          </el-button>
        </el-form>

        <div class="demo">
          <div class="demo-title muted small">演示账号（点击填入）</div>
          <div class="demo-row">
            <el-tag v-for="a in accounts" :key="a.username" size="small" effect="plain"
                    class="demo-tag" @click="fill(a)">{{ a.label }}</el-tag>
          </div>
        </div>

        <div class="foot small muted">
          考生首次使用？<el-link type="primary" :underline="false" @click="registerVisible = true">手机号注册</el-link>
        </div>
      </section>
    </div>

    <el-dialog v-model="registerVisible" title="考生注册" width="440px">
      <el-form :model="reg" label-width="76px">
        <el-form-item label="手机号"><el-input v-model="reg.username" placeholder="作为登录账号" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="reg.password" type="password" show-password placeholder="不少于 6 位" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="reg.realName" placeholder="与证件一致" /></el-form-item>
        <el-form-item label="联系手机"><el-input v-model="reg.phone" placeholder="用于接收审核通知" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="registerVisible = false">取消</el-button>
        <el-button type="primary" :loading="regLoading" @click="onRegister">注册并登录</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { doLogin, homePath } from '@/store/user'
import { register } from '@/api'

const router = useRouter()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const accounts = [
  { label: '考生 13800001111', username: '13800001111', password: '123456' },
  { label: '审核员 lijing', username: 'lijing', password: '123456' },
  { label: '管理员 admin', username: 'admin', password: 'admin123' }
]

function fill(a) {
  form.username = a.username
  form.password = a.password
}

function tip() {
  ElMessage.info('请联系机构管理员重置密码：0731-8888 6666')
}

async function onSubmit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号与密码')
    return
  }
  loading.value = true
  try {
    const data = await doLogin(form.username, form.password)
    ElMessage.success('欢迎回来，' + (data.userInfo.realName || data.userInfo.username))
    router.push(homePath(data.userInfo.roleCode))
  } catch (e) {
    /* 错误提示已在请求拦截器处理 */
  } finally {
    loading.value = false
  }
}

const registerVisible = ref(false)
const regLoading = ref(false)
const reg = reactive({ username: '', password: '', realName: '', phone: '' })

async function onRegister() {
  if (!reg.username || !reg.password || !reg.realName) {
    ElMessage.warning('请填写手机号、密码与姓名')
    return
  }
  regLoading.value = true
  try {
    const data = await register({ ...reg, phone: reg.phone || reg.username })
    ElMessage.success('注册成功，已自动登录')
    router.push(homePath(data.userInfo.roleCode))
  } catch (e) {
    /* 已在拦截器提示 */
  } finally {
    regLoading.value = false
  }
}
</script>

<style scoped>
.login {
  min-height: 100vh; display: grid; place-items: center; position: relative; overflow: hidden; background: #0e1b33;
}
.bg {
  position: absolute; inset: 0;
  background: url('@/assets/login-bg.jpg') center/cover no-repeat;
  filter: saturate(0.85) brightness(0.42);
}
.bg::after {
  content: ''; position: absolute; inset: 0;
  background: linear-gradient(120deg, rgba(11, 25, 55, 0.94) 0%, rgba(18, 40, 92, 0.7) 48%, rgba(27, 79, 216, 0.25) 100%);
}
.card {
  position: relative; width: 940px; max-width: 94vw; min-height: 556px;
  display: grid; grid-template-columns: 1.02fr 0.98fr;
  background: rgba(255, 255, 255, 0.98); border-radius: 20px; overflow: hidden;
  box-shadow: 0 30px 70px rgba(0, 0, 0, 0.42);
}
.intro {
  padding: 42px 40px; background: linear-gradient(160deg, #12245c 0%, #1b4fd8 100%);
  color: #dce6ff; display: flex; flex-direction: column;
}
.brand { display: flex; align-items: center; gap: 10px; font-size: 15.5px; font-weight: 700; color: #fff; }
.brand .dot {
  width: 30px; height: 30px; border-radius: 10px; background: rgba(255, 255, 255, 0.18);
  display: grid; place-items: center; font-size: 13px;
}
.intro h1 { font-size: 26px; color: #fff; margin-top: 26px; line-height: 1.42; letter-spacing: 0.4px; }
.slogan { margin-top: 12px; color: #afbff0; font-size: 13.5px; line-height: 1.85; }
.points { margin: 22px 0 0; padding: 0; list-style: none; }
.points li {
  position: relative; padding-left: 18px; margin-bottom: 12px; font-size: 13px;
  color: #d5e0fb; line-height: 1.7;
}
.points li::before {
  content: ''; position: absolute; left: 0; top: 8px; width: 7px; height: 7px;
  border-radius: 2px; background: #7aa0ff;
}
.points b { color: #fff; margin-right: 6px; }
.stats { display: flex; gap: 26px; margin-top: 8px; }
.stats b { display: block; font-size: 20px; color: #fff; }
.stats span { font-size: 11.5px; color: #93a9dd; }
.roles { margin-top: auto; font-size: 11.5px; color: #8fa6dc; border-top: 1px solid rgba(255, 255, 255, 0.14); padding-top: 13px; }
.form { padding: 42px 44px; display: flex; flex-direction: column; }
.form h2 { font-size: 22px; }
.form .sub { margin: 8px 0 24px; font-size: 12.5px; }
.submit { width: 100%; height: 44px; font-size: 15px; letter-spacing: 2px; }
.demo { margin-top: 24px; }
.demo-title { margin-bottom: 8px; }
.demo-row { display: flex; flex-wrap: wrap; gap: 8px; }
.demo-tag { cursor: pointer; }
.foot { margin-top: auto; padding-top: 20px; }
</style>
