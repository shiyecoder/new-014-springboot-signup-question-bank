<template>
  <div v-if="plan">
    <el-button link @click="$router.back()">← 返回计划列表</el-button>
    <div class="hero">
      <img :src="plan.cover" class="cover" alt="考试计划封面" />
      <div class="info">
        <div class="row">
          <span class="tag" :class="'st' + plan.status">{{ PLAN_STATUS[plan.status].text }}</span>
          <span class="small" style="color: #c9d6f5">{{ plan.planNo }}</span>
        </div>
        <h1>{{ plan.title }}</h1>
        <div class="meta">
          <span><b>工种</b>{{ plan.jobType }}</span>
          <span><b>等级</b>{{ plan.level }}</span>
          <span><b>考试日期</b>{{ plan.examDate }} {{ plan.examTime }}</span>
          <span><b>考点</b>{{ plan.examRoom }}</span>
          <span><b>计划人数</b>{{ plan.quota }}（已报 {{ plan.enrolled }}）</span>
        </div>
        <div class="row" style="margin-top: 16px">
          <span class="fee mono">¥ {{ Number(plan.fee).toFixed(2) }}</span>
          <span class="small" style="color: #c9d6f5">含理论 + 实操</span>
          <span class="spacer"></span>
          <el-button type="primary" size="large" :disabled="plan.status !== 1" @click="openApply">
            {{ plan.status === 1 ? '立即报名' : '当前不可报名' }}
          </el-button>
        </div>
      </div>
    </div>

    <div class="two">
      <div class="panel">
        <h3 style="font-size: 16px; margin-bottom: 12px">材料清单</h3>
        <div v-for="(m, i) in plan.materials" :key="m" class="mat">
          <span class="idx">{{ i + 1 }}</span>
          <div style="flex: 1">
            <b class="small">{{ m }}</b>
            <div class="small muted">彩色扫描件或清晰照片，jpg / png / pdf，单份不超过 20MB</div>
          </div>
          <el-tag size="small" type="info" effect="plain">必交</el-tag>
        </div>
        <el-alert type="info" :closable="false" show-icon style="margin-top: 12px"
                  title="材料未通过审核不可缴费；被退回后可在「我的报名」补正重新提交。" />
      </div>

      <div class="panel">
        <h3 style="font-size: 16px; margin-bottom: 12px">报考须知</h3>
        <ul class="rules">
          <li>报名信息须与身份证件一致，姓名与证件号提交后不可自行修改。</li>
          <li>同一位考生同一批次只能提交一条报名，重复提交会被拒绝。</li>
          <li>审核时限为 1 个工作日，审核结果会在「我的报名」中显示。</li>
          <li>缴费成功后系统自动生成准考证，次日 9:00 起可下载打印。</li>
          <li>考试当天须携带准考证与身份证原件，迟到 30 分钟不得入场。</li>
        </ul>
        <div class="tip">
          <b>题库题目：</b>{{ plan.questionCount }} 道，可在「题库练习」按章节刷题，模拟考试按真实时长组卷。
        </div>
      </div>
    </div>

    <el-dialog v-model="applyVisible" title="提交报名" width="640px" top="6vh">
      <el-form :model="form" label-width="88px">
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="姓名" required>
              <el-input v-model="form.name" placeholder="与证件一致" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="身份证号" required>
              <el-input v-model="form.idCardNo" placeholder="18 位身份证号" maxlength="18" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="手机号" required>
              <el-input v-model="form.phone" placeholder="用于接收审核通知" maxlength="11" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="从业年限">
              <el-input-number v-model="form.workYears" :min="0" :max="40" controls-position="right" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="报名材料" required>
          <div style="width: 100%">
            <div v-for="m in plan.materials" :key="m" class="up-row">
              <span class="up-name">{{ m }}</span>
              <template v-if="materials[m]">
                <el-tag type="success" size="small" effect="light">{{ materials[m].name }}</el-tag>
                <el-button link type="danger" size="small" @click="removeMaterial(m)">移除</el-button>
              </template>
              <el-upload v-else :show-file-list="false" :http-request="(opt) => doUpload(opt, m)"
                         accept=".jpg,.jpeg,.png,.webp,.pdf">
                <el-button size="small" :loading="uploading === m">上传</el-button>
              </el-upload>
            </div>
            <div class="small muted" style="margin-top: 6px">
              已上传 {{ Object.keys(materials).length }} / {{ plan.materials.length }} 项，未齐不能提交
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="applyVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">提交报名</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getPlan, submitRegistration, uploadFile } from '@/api'
import { PLAN_STATUS } from '@/utils/format'
import { state } from '@/store/user'

const route = useRoute()
const router = useRouter()
const plan = ref(null)
const applyVisible = ref(false)
const submitting = ref(false)
const uploading = ref('')
const materials = reactive({})
const form = reactive({ name: '', idCardNo: '', phone: '', workYears: 1 })

function openApply() {
  if (plan.value.status !== 1) return
  form.name = form.name || (state.userInfo && state.userInfo.realName) || ''
  form.phone = form.phone || (state.userInfo && state.userInfo.phone) || ''
  applyVisible.value = true
}

async function doUpload(option, materialName) {
  uploading.value = materialName
  try {
    const data = await uploadFile(option.file, 'registration')
    materials[materialName] = { fileId: data.fileId, name: data.name, url: data.url }
    ElMessage.success('已上传：' + materialName)
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    uploading.value = ''
  }
}

function removeMaterial(name) {
  delete materials[name]
}

async function submit() {
  if (!form.name || !form.idCardNo || !form.phone) {
    ElMessage.warning('请填写姓名、身份证号与手机号')
    return
  }
  if (!/^\d{17}[\dXx]$/.test(form.idCardNo)) {
    ElMessage.warning('身份证号格式不正确（应为 18 位）')
    return
  }
  const uploaded = Object.keys(materials).length
  if (uploaded < plan.value.materials.length) {
    ElMessage.warning('材料未上传齐全')
    return
  }
  submitting.value = true
  try {
    const data = await submitRegistration({
      planId: plan.value.id,
      name: form.name,
      idCardNo: form.idCardNo,
      phone: form.phone,
      workYears: form.workYears,
      materials: Object.values(materials)
    })
    ElMessage.success('报名已提交，报名号 ' + data.regNo)
    applyVisible.value = false
    router.push('/portal/registration/' + data.id)
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  const data = await getPlan(route.params.id)
  plan.value = data
  if (String(route.query.apply) === '1' && data.status === 1) {
    openApply()
  }
})
</script>

<style scoped>
.hero {
  display: grid; grid-template-columns: 300px 1fr; gap: 22px;
  background: linear-gradient(120deg, #12245c, #1b4fd8 78%);
  border-radius: 16px; padding: 20px; margin: 12px 0 16px; color: #fff;
}
.cover { width: 300px; height: 200px; object-fit: cover; border-radius: 12px; }
.info h1 { color: #fff; font-size: 22px; margin: 10px 0 12px; line-height: 1.45; }
.meta { display: flex; flex-wrap: wrap; gap: 6px 22px; font-size: 12.5px; color: #c9d6f5; }
.meta b { color: #8fa6dc; font-weight: 500; margin-right: 6px; }
.fee { font-size: 26px; font-weight: 700; color: #fff; }
.tag { border-radius: 6px; font-size: 11.5px; padding: 1px 8px; background: #fff; color: var(--primary); }
.tag.st0 { background: #eef2f8; color: #54657f; }
.tag.st2 { background: #fff4e3; color: #b26a00; }
.two { display: grid; grid-template-columns: 1.15fr 0.85fr; gap: 16px; }
.mat { display: flex; align-items: center; gap: 12px; padding: 11px 0; border-bottom: 1px dashed #edf1f8; }
.mat:last-of-type { border-bottom: none; }
.idx {
  width: 26px; height: 26px; border-radius: 8px; background: var(--primary-soft); color: var(--primary);
  display: grid; place-items: center; font-size: 12px; font-weight: 600; flex-shrink: 0;
}
.rules { margin: 0; padding-left: 18px; font-size: 13px; color: #4c5f7d; line-height: 2; }
.tip {
  margin-top: 12px; background: var(--primary-soft); border-radius: 10px;
  padding: 10px 12px; font-size: 12.5px; color: #33518f;
}
.up-row {
  display: flex; align-items: center; gap: 10px; padding: 7px 0; border-bottom: 1px dashed #edf1f8;
}
.up-name { width: 120px; font-size: 13px; color: var(--text); }
</style>
