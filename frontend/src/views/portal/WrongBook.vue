<template>
  <div>
    <div class="page-head">
      <div>
        <h2>错题本</h2>
        <div class="sub">同一题只保留最近一次作答结果，再答对一次即自动移出；也可手动移除</div>
      </div>
      <div class="row">
        <el-select v-model="jobType" placeholder="全部工种" clearable style="width: 200px" @change="search">
          <el-option v-for="j in jobTypes" :key="j" :label="j" :value="j" />
        </el-select>
        <el-button type="primary" @click="$router.push('/portal/practice')">去练题</el-button>
      </div>
    </div>

    <div v-for="q in list" :key="q.id" class="panel item">
      <div class="row small">
        <el-tag size="small" effect="plain" type="primary">{{ Q_TYPE[q.qType] }}</el-tag>
        <span class="muted">{{ q.jobType }} · {{ q.level }} · {{ q.chapter }}</span>
        <span class="spacer"></span>
        <span class="muted">错 {{ q.wrongTimes }} 次 · 最近 {{ q.wrongTime }}</span>
      </div>
      <div class="q">{{ q.content }}</div>
      <div class="opts">
        <div v-for="o in q.options" :key="o.k" class="opt" :class="{ ok: q.answer.includes(o.k) }">
          <span class="k">{{ o.k }}</span><span>{{ o.v }}</span>
        </div>
      </div>
      <div class="row small" style="margin-top: 8px">
        <span class="bad">我的作答：{{ q.userAnswer }}</span>
        <span class="good">正确答案：{{ q.answer }}</span>
        <span class="spacer"></span>
        <el-button link type="primary" @click="retry(q)">重做</el-button>
        <el-button link type="danger" @click="remove(q)">移出错题本</el-button>
      </div>
      <div class="analysis"><b>解析：</b>{{ q.analysis }}</div>
    </div>

    <el-empty v-if="!list.length" description="错题本是空的，保持这个状态" />
    <div class="pager">
      <el-pagination background layout="total, prev, pager, next" :total="total"
                     v-model:current-page="page" :page-size="size" @current-change="load" />
    </div>

    <el-dialog v-model="retryVisible" title="重做错题" width="560px">
      <div v-if="retryQ">
        <div class="q">{{ retryQ.content }}</div>
        <div v-for="o in retryQ.options" :key="o.k" class="opt" :class="{ on: picked === o.k }" @click="picked = o.k">
          <span class="k">{{ o.k }}</span><span>{{ o.v }}</span>
        </div>
        <el-alert v-if="retryResult" :type="retryResult.correct ? 'success' : 'error'" :closable="false"
                  show-icon style="margin-top: 10px"
                  :title="(retryResult.correct ? '答对了，已移出错题本' : '还是不对，再看一遍解析') + '　正确答案：' + retryResult.answer" />
      </div>
      <template #footer>
        <el-button @click="retryVisible = false">关闭</el-button>
        <el-button type="primary" :disabled="!picked" :loading="submitting" @click="submitRetry">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getWrongBook, removeWrong, submitAnswer } from '@/api'
import { Q_TYPE } from '@/utils/format'

const jobTypes = ['企业人力资源管理师', '电工', '健康管理师', '保育师', '茶艺师']
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 5
const jobType = ref('')
const retryVisible = ref(false)
const retryQ = ref(null)
const picked = ref('')
const retryResult = ref(null)
const submitting = ref(false)

async function load() {
  const data = await getWrongBook({ page: page.value, size, jobType: jobType.value || undefined })
  list.value = data.records || []
  total.value = data.total || 0
}

function search() {
  page.value = 1
  load()
}

function retry(q) {
  retryQ.value = q
  picked.value = ''
  retryResult.value = null
  retryVisible.value = true
}

async function submitRetry() {
  submitting.value = true
  try {
    retryResult.value = await submitAnswer({ questionId: retryQ.value.id, userAnswer: picked.value, costSeconds: 10 })
    if (retryResult.value.correct) {
      setTimeout(load, 800)
    }
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}

async function remove(q) {
  try {
    await ElMessageBox.confirm('移除后会重新出现在下次答错时，确认移除？', '移出错题本', { type: 'warning' })
  } catch (e) {
    return
  }
  await removeWrong(q.id)
  ElMessage.success('已移出错题本')
  load()
}

onMounted(load)
</script>

<style scoped>
.item { margin-bottom: 14px; }
.q { font-size: 15px; line-height: 1.8; color: var(--ink); margin: 10px 0; }
.opts { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.opt {
  display: flex; gap: 10px; align-items: center; border: 1px solid var(--line); border-radius: 9px;
  padding: 8px 12px; font-size: 13px;
}
.opt.ok { border-color: #9fd9b6; background: #f3fcf6; }
.opt.ok .k { background: var(--success); color: #fff; }
.opt.on { border-color: var(--primary); background: #f7faff; }
.k {
  width: 20px; height: 20px; border-radius: 5px; background: #eef2f8; color: #54657f;
  display: grid; place-items: center; font-size: 11.5px; font-weight: 600; flex-shrink: 0;
}
.bad { color: var(--danger); }
.good { color: var(--success); }
.analysis {
  margin-top: 10px; background: #f7f9fd; border-radius: 9px; padding: 10px 12px;
  font-size: 12.5px; color: #4c5f7d; line-height: 1.8;
}
</style>
