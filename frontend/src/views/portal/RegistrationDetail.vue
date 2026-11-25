<template>
  <div v-if="reg">
    <el-button link @click="$router.push('/portal/registrations')">← 返回我的报名</el-button>
    <div class="row" style="margin: 8px 0 14px">
      <h2>{{ reg.planTitle }}</h2>
      <span class="spacer"></span>
      <el-tag :type="AUDIT_STATUS[reg.auditStatus].type">{{ AUDIT_STATUS[reg.auditStatus].text }}</el-tag>
      <el-tag :type="PAY_STATUS[reg.payStatus].type" effect="plain">{{ PAY_STATUS[reg.payStatus].text }}</el-tag>
    </div>

    <div class="panel steps">
      <el-steps :active="stepActive" align-center finish-status="success">
        <el-step title="填写资料" description="已提交报名" />
        <el-step title="上传材料" :description="reg.materials.length + ' 项已上传'" />
        <el-step title="材料审核" :description="auditDesc" />
        <el-step title="在线缴费" :description="reg.payStatus === 1 ? '已缴费' : '审核通过后开放'" />
        <el-step title="准考证" :description="reg.ticket ? '已生成' : '缴费后生成'" />
      </el-steps>
    </div>

    <div class="two">
      <div>
        <div class="panel">
          <div class="row" style="margin-bottom: 12px">
            <h3 style="font-size: 16px">报名信息</h3>
            <span class="spacer"></span>
            <span class="small muted">报名号 {{ reg.regNo }}</span>
          </div>
          <div class="kv">
            <div><span>姓名</span><b>{{ reg.name }}</b></div>
            <div><span>身份证号</span><b class="mono">{{ reg.idCardNo }}</b></div>
            <div><span>手机号</span><b class="mono">{{ reg.phone }}</b></div>
            <div><span>从业年限</span><b>{{ reg.workYears }} 年</b></div>
            <div><span>报考工种</span><b>{{ reg.jobType }} · {{ reg.level }}</b></div>
            <div><span>考试日期</span><b>{{ reg.examDate }} {{ reg.examTime }}</b></div>
            <div><span>考点</span><b>{{ reg.examRoom }}</b></div>
            <div><span>提交时间</span><b>{{ reg.createTime }}</b></div>
          </div>
        </div>

        <div class="panel" style="margin-top: 14px">
          <div class="row" style="margin-bottom: 12px">
            <h3 style="font-size: 16px">报名材料</h3>
            <span class="spacer"></span>
            <span class="small muted">需 {{ reg.requiredMaterials.length }} 项</span>
          </div>
          <div v-for="m in reg.materials" :key="m.fileId" class="mat">
            <img :src="m.url" class="thumb" alt="材料缩略图" />
            <div style="flex: 1">
              <b class="small">{{ m.name }}</b>
              <div class="small muted">文件编号 {{ m.fileId }}</div>
            </div>
            <el-button link type="primary" @click="preview(m.url)">预览</el-button>
          </div>
          <el-empty v-if="!reg.materials.length" description="暂无材料" :image-size="60" />
        </div>
      </div>

      <div>
        <div v-if="reg.auditStatus === 2" class="panel warn">
          <h3 style="font-size: 15px; color: var(--danger)">材料被退回</h3>
          <p class="small" style="margin-top: 6px">{{ reg.auditOpinion }}</p>
          <div class="small muted" style="margin-top: 4px">审核人 {{ reg.auditorName }} · {{ reg.auditTime }}</div>
          <el-button type="primary" style="margin-top: 12px; width: 100%" @click="resubmitVisible = true">
            补正材料并重新提交
          </el-button>
        </div>

        <div class="panel" :class="{ pay: reg.auditStatus === 1 && reg.payStatus === 0 }">
          <h3 style="font-size: 16px">缴费</h3>
          <template v-if="reg.payStatus === 1">
            <div class="amount mono">¥ {{ Number(reg.payAmount || reg.fee).toFixed(2) }}</div>
            <div class="small muted">已通过 {{ reg.payMethod }} 支付 · {{ reg.payTime }}</div>
            <el-tag type="success" style="margin-top: 10px">缴费成功</el-tag>
          </template>
          <template v-else>
            <div class="amount mono">¥ {{ Number(reg.fee).toFixed(2) }}</div>
            <div class="small muted" style="margin-bottom: 12px">
              {{ reg.auditStatus === 1 ? '材料已通过审核，请完成缴费' : '材料未通过审核不可缴费' }}
            </div>
            <el-button type="primary" size="large" style="width: 100%"
                       :disabled="reg.auditStatus !== 1" :loading="paying" @click="pay">
              确认缴费
            </el-button>
          </template>
        </div>

        <div class="panel" style="margin-top: 14px">
          <h3 style="font-size: 16px; margin-bottom: 10px">准考证</h3>
          <template v-if="reg.ticket">
            <div class="ticket">
              <div class="head">
                <b>职业资格考试准考证</b>
                <span class="mono">{{ reg.ticket.ticketNo }}</span>
              </div>
              <div class="kv2">
                <div><span>姓名</span><b>{{ reg.name }}</b></div>
                <div><span>工种</span><b>{{ reg.jobType }}（{{ reg.level }}）</b></div>
                <div><span>考试日期</span><b>{{ reg.ticket.examDate }}</b></div>
                <div><span>考场</span><b>{{ reg.ticket.examRoom }}</b></div>
                <div><span>座位号</span><b class="mono">{{ reg.ticket.seatNo }}</b></div>
              </div>
              <div class="small muted" style="margin-top: 8px">入场须携带本证与身份证原件，A4 单面打印。</div>
            </div>
          </template>
          <el-empty v-else description="缴费成功后自动生成" :image-size="60" />
        </div>
      </div>
    </div>

    <el-dialog v-model="resubmitVisible" title="补正材料" width="560px">
      <el-alert type="warning" :closable="false" show-icon :title="reg.auditOpinion" style="margin-bottom: 12px" />
      <div v-for="m in reg.requiredMaterials" :key="m" class="up-row">
        <span class="up-name">{{ m }}</span>
        <template v-if="materials[m]">
          <el-tag type="success" size="small">{{ materials[m].name }}</el-tag>
          <el-button link type="danger" size="small" @click="delete materials[m]">移除</el-button>
        </template>
        <el-upload v-else :show-file-list="false" :http-request="(opt) => doUpload(opt, m)"
                   accept=".jpg,.jpeg,.png,.webp,.pdf">
          <el-button size="small" :loading="uploading === m">上传</el-button>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="resubmitVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="resubmit">提交复审</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getRegistration, payRegistration, resubmitRegistration, uploadFile } from '@/api'
import { AUDIT_STATUS, PAY_STATUS } from '@/utils/format'

const route = useRoute()
const reg = ref(null)
const paying = ref(false)
const resubmitVisible = ref(false)
const submitting = ref(false)
const uploading = ref('')
const materials = reactive({})

const auditDesc = computed(() => {
  if (!reg.value) return ''
  if (reg.value.auditStatus === 0) return '审核中，预计 1 个工作日'
  if (reg.value.auditStatus === 1) return '已通过 · ' + (reg.value.auditTime || '').slice(5, 16)
  return '已退回，请补正'
})

const stepActive = computed(() => {
  if (!reg.value) return 0
  if (reg.value.payStatus === 1) return 5
  if (reg.value.auditStatus === 1) return 3
  if (reg.value.auditStatus === 2) return 2
  return 2
})

async function load() {
  reg.value = await getRegistration(route.params.id)
}

async function pay() {
  try {
    await ElMessageBox.confirm(
      `本次需缴纳 ¥${Number(reg.value.fee).toFixed(2)}，缴费成功后即生成准考证。`,
      '确认缴费', { confirmButtonText: '确认支付', cancelButtonText: '再想想', type: 'warning' }
    )
  } catch (e) {
    return
  }
  paying.value = true
  try {
    await payRegistration(reg.value.id, { payMethod: '微信' })
    ElMessage.success('缴费成功，准考证已生成')
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    paying.value = false
  }
}

async function doUpload(option, materialName) {
  uploading.value = materialName
  try {
    const data = await uploadFile(option.file, 'registration')
    materials[materialName] = { fileId: data.fileId, name: data.name, url: data.url }
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    uploading.value = ''
  }
}

async function resubmit() {
  if (Object.keys(materials).length < reg.value.requiredMaterials.length) {
    ElMessage.warning('材料未上传齐全')
    return
  }
  submitting.value = true
  try {
    await resubmitRegistration(reg.value.id, { materials: Object.values(materials) })
    ElMessage.success('已重新提交，等待复审')
    resubmitVisible.value = false
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}

function preview(url) {
  window.open(url, '_blank')
}

onMounted(load)
</script>

<style scoped>
.steps { padding: 18px 10px; margin-bottom: 14px; }
.two { display: grid; grid-template-columns: 1.4fr 0.6fr; gap: 16px; }
.kv { display: grid; grid-template-columns: 1fr 1fr; gap: 12px 20px; }
.kv div { display: flex; flex-direction: column; gap: 2px; }
.kv span { font-size: 12px; color: var(--muted); }
.kv b { font-size: 13.5px; font-weight: 500; color: var(--ink); }
.mat { display: flex; align-items: center; gap: 12px; padding: 10px 0; border-bottom: 1px dashed #edf1f8; }
.mat:last-of-type { border-bottom: none; }
.warn { border-color: #f0b4b4; background: #fffafa; }
.amount { font-size: 30px; font-weight: 700; color: var(--ink); letter-spacing: -1px; margin: 6px 0 4px; }
.pay { border-color: #c9d6ea; background: linear-gradient(180deg, #f7faff, #fff); }
.ticket { border: 1px dashed #c9d6ea; border-radius: 10px; padding: 14px; background: #fbfdff; }
.ticket .head {
  display: flex; justify-content: space-between; align-items: center;
  border-bottom: 1px solid #e4eaf2; padding-bottom: 8px; margin-bottom: 10px; font-size: 13px;
}
.kv2 { display: grid; grid-template-columns: 1fr 1fr; gap: 8px 16px; }
.kv2 div { display: flex; flex-direction: column; }
.kv2 span { font-size: 11.5px; color: var(--muted); }
.kv2 b { font-size: 13px; font-weight: 500; }
.up-row { display: flex; align-items: center; gap: 10px; padding: 7px 0; border-bottom: 1px dashed #edf1f8; }
.up-name { width: 120px; font-size: 13px; }
</style>
