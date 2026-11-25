<template>
  <div v-if="exam">
    <!-- 作答中 -->
    <template v-if="exam.status === 0">
      <div class="panel bar">
        <div>
          <div class="small muted">正在进行</div>
          <b>{{ exam.jobType }}（{{ exam.level }}）· 全真模考</b>
        </div>
        <span class="spacer"></span>
        <div class="small muted">剩余时间</div>
        <div class="timer mono" :class="{ danger: leftSeconds < 300 }">{{ clock }}</div>
        <el-button type="primary" :loading="submitting" @click="confirmSubmit">交卷</el-button>
      </div>

      <div class="layout">
        <div class="panel">
          <div class="row small">
            <el-tag size="small" type="primary" effect="plain">{{ Q_TYPE[current.qType] }}</el-tag>
            <span class="muted">第 {{ index + 1 }} 题 / 共 {{ questions.length }} 题</span>
            <span class="spacer"></span>
            <span class="muted">已答 {{ answeredCount }} 题</span>
          </div>
          <div class="q">{{ current.content }}</div>
          <div v-for="o in current.options" :key="o.k" class="opt" :class="{ on: picked(current.id).includes(o.k) }"
               @click="choose(o.k)">
            <span class="k">{{ o.k }}</span>
            <div>{{ o.v }}</div>
          </div>
          <div class="row" style="margin-top: 14px">
            <el-button :disabled="index === 0" @click="index--">上一题</el-button>
            <el-button @click="mark = !mark">标记待定</el-button>
            <span class="spacer"></span>
            <el-button type="primary" :disabled="index === questions.length - 1" @click="index++">下一题</el-button>
          </div>
        </div>

        <div class="panel">
          <div class="row"><h3 style="font-size: 15px">答题卡</h3><span class="spacer"></span>
            <span class="small muted">{{ questions.length }} 题</span></div>
          <div class="sheet">
            <span v-for="(q, i) in questions" :key="q.id" :class="sheetClass(q, i)" @click="index = i">{{ i + 1 }}</span>
          </div>
          <div class="row small" style="margin-top: 12px; gap: 14px">
            <span class="row" style="gap: 6px"><i class="dot green"></i>已答</span>
            <span class="row" style="gap: 6px"><i class="dot primary"></i>当前</span>
            <span class="row" style="gap: 6px"><i class="dot gray"></i>未答</span>
          </div>
          <div class="small muted" style="border-top: 1px solid var(--line); margin-top: 12px; padding-top: 10px">
            考试规则：单选 1 分、多选 2 分、判断 1 分；多选题漏选不得分；交卷后不可修改。
          </div>
        </div>
      </div>
    </template>

    <!-- 结果 -->
    <template v-else>
      <el-button link @click="$router.push('/portal/mock')">← 返回模考列表</el-button>
      <div class="panel result" style="margin-top: 8px">
        <div class="score">
          <div class="n mono" :style="{ color: exam.score >= 60 ? 'var(--success)' : 'var(--danger)' }">
            {{ exam.score === null ? '—' : exam.score }}
          </div>
          <div class="small muted">总分 100 · 及格线 60</div>
          <el-tag :type="exam.score >= 60 ? 'success' : 'danger'" style="margin-top: 8px">
            {{ exam.score >= 60 ? '通过' : '未通过' }}
          </el-tag>
        </div>
        <div class="kv">
          <div><b class="mono">{{ exam.correctCount }}</b><span>答对题数</span></div>
          <div><b class="mono">{{ exam.wrongCount }}</b><span>答错题数</span></div>
          <div><b class="mono">{{ questions.length }}</b><span>总题数</span></div>
          <div><b class="mono">{{ (exam.submitTime || '').slice(11, 16) }}</b><span>交卷时间</span></div>
        </div>
        <div class="row" style="margin-top: 14px">
          <el-tag :type="MOCK_STATUS[exam.status].type">{{ MOCK_STATUS[exam.status].text }}</el-tag>
          <span v-if="exam.appealReason" class="small muted">申诉：{{ exam.appealReason }}</span>
          <span v-if="exam.appealResult" class="small muted">结论：{{ exam.appealResult }}</span>
        </div>
      </div>

      <div v-if="exam.status === 1 && appealLeft > 0" class="appeal">
        对判分有异议？交卷后 <b class="mono">10 分钟</b> 内可提交一次申诉重判，当前剩余
        <b class="mono">{{ formatDuration(appealLeft) }}</b>。
        <el-button size="small" style="margin-left: 10px" @click="appealVisible = true">提交申诉</el-button>
      </div>

      <div class="panel" style="margin-top: 14px">
        <h3 style="font-size: 16px; margin-bottom: 10px">逐题解析</h3>
        <div v-for="(q, i) in questions" :key="q.id" class="detail">
          <div class="row small">
            <span class="idx">{{ i + 1 }}</span>
            <el-tag size="small" effect="plain">{{ Q_TYPE[q.qType] }}</el-tag>
            <span class="muted">{{ q.chapter }}</span>
            <span class="spacer"></span>
            <span :style="{ color: isRight(q) ? 'var(--success)' : 'var(--danger)' }">
              {{ isRight(q) ? '答对' : '答错' }}
            </span>
          </div>
          <div class="qc">{{ q.content }}</div>
          <div class="row small" style="gap: 18px">
            <span>我的作答：<b>{{ myAnswers[q.id] || '未作答' }}</b></span>
            <span>正确答案：<b style="color: var(--success)">{{ q.answer }}</b></span>
          </div>
          <div v-if="q.analysis" class="analysis">{{ q.analysis }}</div>
        </div>
      </div>
    </template>

    <el-dialog v-model="appealVisible" title="提交申诉" width="480px">
      <el-input v-model="appealReason" type="textarea" :rows="4"
                placeholder="请说明具体题号与理由，机构会在 1 个工作日内完成重判" />
      <template #footer>
        <el-button @click="appealVisible = false">取消</el-button>
        <el-button type="primary" :loading="appealing" @click="submitAppeal">提交申诉</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { appealMock, getMock, submitMock } from '@/api'
import { MOCK_STATUS, Q_TYPE, formatDuration } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const exam = ref(null)
const questions = ref([])
const myAnswers = ref({})
const index = ref(0)
const answers = reactive({})
const mark = ref(false)
const submitting = ref(false)
const appealVisible = ref(false)
const appealReason = ref('')
const appealing = ref(false)
const leftSeconds = ref(0)
let timer = null

const current = computed(() => questions.value[index.value] || { options: [], id: 0 })
const answeredCount = computed(() => Object.values(answers).filter((v) => v && v.length).length)
const clock = computed(() => {
  const s = Math.max(0, leftSeconds.value)
  const h = String(Math.floor(s / 3600)).padStart(2, '0')
  const m = String(Math.floor((s % 3600) / 60)).padStart(2, '0')
  const sec = String(s % 60).padStart(2, '0')
  return `${h}:${m}:${sec}`
})
const appealLeft = computed(() => exam.value && exam.value.appealLeftSeconds ? exam.value.appealLeftSeconds : 0)

function picked(id) {
  return (answers[id] || '').split('')
}

function choose(k) {
  const q = current.value
  if (q.qType === 2) {
    const set = new Set(picked(q.id))
    set.has(k) ? set.delete(k) : set.add(k)
    answers[q.id] = [...set].sort().join('')
  } else {
    answers[q.id] = k
  }
}

function sheetClass(q, i) {
  return {
    done: answers[q.id] && answers[q.id].length,
    cur: i === index.value
  }
}

function isRight(q) {
  const mine = (myAnswers.value[q.id] || '').split('').sort().join('')
  const right = (q.answer || '').split('').sort().join('')
  return mine && mine === right
}

async function load() {
  const data = await getMock(route.params.id)
  exam.value = data.exam
  questions.value = data.questions || []
  if (data.myAnswers) myAnswers.value = data.myAnswers
  if (data.appealLeftSeconds !== undefined) exam.value.appealLeftSeconds = data.appealLeftSeconds
  if (exam.value.status === 0) {
    startTimer()
  }
}

function startTimer() {
  const start = new Date(String(exam.value.startTime).replace(/-/g, '/')).getTime()
  const deadline = start + 120 * 60 * 1000
  const tick = () => {
    leftSeconds.value = Math.floor((deadline - Date.now()) / 1000)
    if (leftSeconds.value <= 0) {
      clearInterval(timer)
      ElMessage.warning('考试时间已到，正在自动交卷')
      doSubmit()
    }
  }
  tick()
  timer = setInterval(tick, 1000)
}

async function confirmSubmit() {
  const unanswered = questions.value.length - answeredCount.value
  try {
    await ElMessageBox.confirm(
      unanswered > 0 ? `还有 ${unanswered} 题未作答，确认交卷？` : '确认交卷？交卷后不可修改。',
      '交卷确认', { confirmButtonText: '确认交卷', cancelButtonText: '继续作答', type: 'warning' }
    )
  } catch (e) {
    return
  }
  doSubmit()
}

async function doSubmit() {
  if (submitting.value) return
  submitting.value = true
  try {
    const data = await submitMock(exam.value.id, { answers })
    ElMessage.success('交卷成功，得分 ' + data.score)
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}

async function submitAppeal() {
  if (!appealReason.value.trim()) {
    ElMessage.warning('请填写申诉理由')
    return
  }
  appealing.value = true
  try {
    await appealMock(exam.value.id, { reason: appealReason.value })
    ElMessage.success('申诉已提交，等待机构重判')
    appealVisible.value = false
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    appealing.value = false
  }
}

onMounted(load)
onBeforeUnmount(() => timer && clearInterval(timer))
</script>

<style scoped>
.bar { display: flex; align-items: center; gap: 14px; margin-bottom: 14px; }
.timer {
  background: var(--accent); color: #fff; border-radius: 10px; padding: 5px 14px;
  font-size: 18px; font-weight: 700; letter-spacing: 1px;
}
.timer.danger { background: var(--danger); }
.layout { display: grid; grid-template-columns: 1fr 268px; gap: 16px; align-items: start; }
.q { font-size: 15.5px; line-height: 1.85; color: var(--ink); margin: 8px 0 14px; }
.opt {
  display: flex; gap: 12px; align-items: flex-start; border: 1px solid var(--line);
  border-radius: 10px; padding: 10px 13px; margin-bottom: 9px; cursor: pointer; font-size: 13.5px;
}
.opt.on { border-color: var(--primary); background: #f7faff; }
.opt.on .k { background: var(--primary); color: #fff; }
.k {
  width: 22px; height: 22px; border-radius: 6px; background: #eef2f8; color: #54657f;
  display: grid; place-items: center; font-size: 12px; font-weight: 600; flex-shrink: 0;
}
.sheet { display: grid; grid-template-columns: repeat(5, 1fr); gap: 8px; margin-top: 10px; }
.sheet span {
  height: 30px; border-radius: 7px; background: #f2f5fa; color: #54657f;
  display: grid; place-items: center; font-size: 12px; cursor: pointer;
}
.sheet span.done { background: #e7f7ee; color: #0e7a3e; }
.sheet span.cur { background: var(--primary); color: #fff; }
.dot { width: 8px; height: 8px; border-radius: 2px; display: inline-block; }
.dot.green { background: #e7f7ee; border: 1px solid #9fd9b6; }
.dot.primary { background: var(--primary); }
.dot.gray { background: #f2f5fa; }
.result { display: grid; grid-template-columns: 190px 1fr; gap: 20px; align-items: center; }
.score { text-align: center; }
.score .n { font-size: 54px; font-weight: 700; letter-spacing: -2px; line-height: 1; }
.kv { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; }
.kv div { background: #f7f9fd; border-radius: 10px; padding: 10px 12px; }
.kv b { display: block; font-size: 19px; color: var(--ink); }
.kv span { font-size: 11.5px; color: var(--muted); }
.appeal {
  margin-top: 12px; border: 1px solid #f5d9ae; background: #fffbf3; border-radius: 10px;
  padding: 11px 14px; font-size: 12.5px; color: #8a5a00;
}
.detail { padding: 12px 0; border-bottom: 1px dashed #edf1f8; }
.detail:last-child { border-bottom: none; }
.idx {
  width: 22px; height: 22px; border-radius: 6px; background: var(--primary-soft); color: var(--primary);
  display: grid; place-items: center; font-size: 11.5px; font-weight: 600;
}
.qc { font-size: 13.5px; margin: 7px 0; line-height: 1.8; }
.analysis {
  margin-top: 7px; background: #f7f9fd; border-radius: 8px; padding: 8px 11px;
  font-size: 12.5px; color: #4c5f7d; line-height: 1.75;
}
</style>
