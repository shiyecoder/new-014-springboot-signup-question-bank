<template>
  <div>
    <div class="page-head">
      <div>
        <h2>题库练习</h2>
        <div class="sub">按章节刷题，答完即时判分并给出解析；答错的题会自动进入错题本</div>
      </div>
      <div class="row">
        <el-select v-model="jobType" style="width: 210px" @change="reload">
          <el-option v-for="j in jobTypes" :key="j" :label="j" :value="j" />
        </el-select>
        <el-select v-model="level" style="width: 120px" @change="reload">
          <el-option v-for="l in levels" :key="l" :label="l" :value="l" />
        </el-select>
        <el-button @click="$router.push('/portal/wrong')">错题本</el-button>
      </div>
    </div>

    <div class="layout">
      <div class="panel chap">
        <div class="small muted" style="padding: 0 4px 8px">章节（题数 / 已答）</div>
        <div v-for="c in chapters" :key="c.chapter" class="row-chap"
             :class="{ on: current && current.chapter === c.chapter }" @click="pickChapter(c.chapter)">
          <span class="name">{{ c.chapter }}</span>
          <span class="small muted">{{ c.done }} / {{ c.total }}</span>
        </div>
        <el-button size="small" style="width: 100%; margin-top: 10px" @click="pickChapter('')">全部章节随机练</el-button>
      </div>

      <div class="panel main">
        <template v-if="current">
          <div class="row small">
            <el-tag size="small" type="primary" effect="plain">{{ Q_TYPE[current.qType] }}</el-tag>
            <span class="muted">{{ current.chapter }}</span>
            <span class="spacer"></span>
            <span class="muted">第 {{ index + 1 }} / {{ questions.length }} 题 · 已用时 {{ clock }}</span>
          </div>
          <div class="q">{{ current.content }}</div>
          <div v-for="(o, i) in current.options" :key="o.k" class="opt"
               :class="optClass(o.k)" @click="choose(o.k)">
            <span class="k">{{ o.k }}</span>
            <div>{{ o.v }}</div>
          </div>
          <div v-if="feedback" class="analysis" :class="{ bad: !feedback.correct }">
            <b>{{ feedback.correct ? '回答正确' : '回答错误' }}　正确答案：{{ feedback.answer }}</b>
            <p style="margin-top: 4px">{{ feedback.analysis }}</p>
          </div>
          <div class="row" style="margin-top: 16px">
            <el-button :disabled="index === 0" @click="prev">上一题</el-button>
            <el-button v-if="!feedback" type="primary" :disabled="!chosen.length" :loading="loading" @click="submit">
              提交答案
            </el-button>
            <el-button v-else type="primary" @click="next">下一题</el-button>
            <span class="spacer"></span>
            <el-button link @click="reload">换一组题</el-button>
          </div>
        </template>
        <el-empty v-else description="该章节暂无题目" />
      </div>

      <div>
        <div class="panel">
          <h3 style="font-size: 15px; margin-bottom: 10px">本次练习</h3>
          <div class="stat"><span class="muted">已答</span><b class="mono">{{ stat.done }} 题</b></div>
          <div class="stat"><span class="muted">正确</span><b class="mono" style="color: var(--success)">{{ stat.right }} 题</b></div>
          <div class="stat"><span class="muted">正确率</span><b class="mono">{{ stat.rate }}%</b></div>
          <div class="bar" style="margin-top: 10px">
            <i :style="{ width: questions.length ? (stat.done * 100) / questions.length + '%' : '0%' }"></i>
          </div>
          <div class="small muted" style="margin-top: 6px">本组进度 {{ stat.done }} / {{ questions.length }}</div>
        </div>
        <div class="panel" style="margin-top: 14px">
          <div class="row" style="margin-bottom: 8px">
            <h3 style="font-size: 15px">最近错题</h3>
            <span class="spacer"></span>
            <el-link type="primary" :underline="false" @click="$router.push('/portal/wrong')">全部</el-link>
          </div>
          <div v-for="w in wrongTop" :key="w.id" class="wrong" @click="$router.push('/portal/wrong')">
            <span class="tag-no">错</span>
            <span class="clamp">{{ w.content }}</span>
          </div>
          <el-empty v-if="!wrongTop.length" description="暂无错题" :image-size="56" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getChapters, getPractice, getProgress, getWrongBook, submitAnswer } from '@/api'
import { Q_TYPE } from '@/utils/format'

const jobTypes = ['企业人力资源管理师', '电工', '健康管理师', '保育师', '茶艺师']
const levels = ['三级', '四级', '五级']
const jobType = ref('企业人力资源管理师')
const level = ref('三级')

const chapters = ref([])
const questions = ref([])
const index = ref(0)
const chosen = ref([])
const feedback = ref(null)
const loading = ref(false)
const startedAt = ref(Date.now())
const clock = ref('0 秒')
const wrongTop = ref([])
const stat = reactive({ done: 0, right: 0, rate: 0 })

const current = computed(() => questions.value[index.value] || null)

function tick() {
  const s = Math.floor((Date.now() - startedAt.value) / 1000)
  clock.value = s < 60 ? `${s} 秒` : `${Math.floor(s / 60)} 分 ${s % 60} 秒`
}
setInterval(tick, 1000)

function optClass(k) {
  if (!feedback.value) return { on: chosen.value.includes(k) }
  if (feedback.value.answer.includes(k)) return { ok: true }
  if (chosen.value.includes(k)) return { bad: true }
  return {}
}

function choose(k) {
  if (feedback.value) return
  const multi = current.value.qType === 2
  if (multi) {
    chosen.value = chosen.value.includes(k) ? chosen.value.filter((x) => x !== k) : [...chosen.value, k]
  } else {
    chosen.value = [k]
  }
}

async function loadChapters() {
  const [list, progress] = await Promise.all([
    getChapters({ jobType: jobType.value, level: level.value }),
    getProgress({ jobType: jobType.value, level: level.value })
  ])
  const map = {}
  ;(progress || []).forEach((p) => (map[p.chapter] = p))
  chapters.value = (list || []).map((c) => ({
    chapter: c.chapter,
    total: c.total,
    done: map[c.chapter] ? map[c.chapter].done : 0
  }))
}

async function loadQuestions(chapter) {
  loading.value = true
  try {
    questions.value = await getPractice({
      jobType: jobType.value,
      level: level.value,
      chapter: chapter || undefined,
      count: 10
    })
    index.value = 0
    feedback.value = null
    chosen.value = []
    startedAt.value = Date.now()
  } finally {
    loading.value = false
  }
}

function pickChapter(chapter) {
  loadQuestions(chapter)
}

async function submit() {
  if (!chosen.value.length) return
  loading.value = true
  try {
    const answer = [...chosen.value].sort().join('')
    feedback.value = await submitAnswer({
      questionId: current.value.id,
      userAnswer: answer,
      costSeconds: Math.floor((Date.now() - startedAt.value) / 1000) % 300
    })
    stat.done += 1
    if (feedback.value.correct) stat.right += 1
    stat.rate = Math.round((stat.right * 100) / stat.done)
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}

function next() {
  if (index.value < questions.value.length - 1) {
    index.value += 1
    feedback.value = null
    chosen.value = []
    startedAt.value = Date.now()
  } else {
    ElMessage.success('本组题目已完成，可换一组继续')
    loadChapters()
  }
}

function prev() {
  index.value = Math.max(0, index.value - 1)
  feedback.value = null
  chosen.value = []
}

function reload() {
  loadChapters()
  loadQuestions('')
}

async function loadWrong() {
  try {
    const data = await getWrongBook({ page: 1, size: 3 })
    wrongTop.value = data.records || []
  } catch (e) {
    wrongTop.value = []
  }
}

onMounted(() => {
  loadChapters()
  loadQuestions('')
  loadWrong()
})
</script>

<style scoped>
.layout { display: grid; grid-template-columns: 218px 1fr 258px; gap: 16px; align-items: start; }
.chap { padding: 12px 10px; }
.row-chap {
  display: flex; align-items: center; gap: 8px; padding: 8px 10px; border-radius: 8px;
  cursor: pointer; font-size: 13px;
}
.row-chap:hover { background: #f7faff; }
.row-chap.on { background: var(--primary-soft); color: var(--primary); font-weight: 600; }
.row-chap .name { flex: 1; }
.main { min-height: 468px; }
.q { font-size: 15.5px; line-height: 1.85; color: var(--ink); margin: 8px 0 16px; }
.opt {
  display: flex; gap: 12px; align-items: flex-start; border: 1px solid var(--line);
  border-radius: 10px; padding: 11px 14px; margin-bottom: 9px; cursor: pointer; font-size: 13.5px;
}
.opt:hover { border-color: #c9d6ea; }
.opt.on { border-color: var(--primary); background: #f7faff; }
.opt.on .k { background: var(--primary); color: #fff; }
.opt.ok { border-color: #9fd9b6; background: #f3fcf6; }
.opt.ok .k { background: var(--success); color: #fff; }
.opt.bad { border-color: #f0b4b4; background: #fff8f8; }
.opt.bad .k { background: var(--danger); color: #fff; }
.k {
  width: 22px; height: 22px; border-radius: 6px; background: #eef2f8; color: #54657f;
  display: grid; place-items: center; font-size: 12px; font-weight: 600; flex-shrink: 0;
}
.analysis {
  background: #f3fcf6; border: 1px solid #cdebdb; border-radius: 10px;
  padding: 11px 13px; font-size: 13px; color: #1b5e3c;
}
.analysis.bad { background: #fff8f8; border-color: #f5d4d4; color: #8a2a2a; }
.stat { display: flex; justify-content: space-between; font-size: 12.5px; padding: 6px 0; }
.wrong {
  display: flex; gap: 8px; align-items: center; padding: 8px 0; border-bottom: 1px dashed #edf1f8;
  font-size: 12.5px; cursor: pointer;
}
.tag-no {
  background: #fdebeb; color: #b02a2a; border-radius: 5px; font-size: 11px; padding: 0 5px; flex-shrink: 0;
}
.clamp { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>
