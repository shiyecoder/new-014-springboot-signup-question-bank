<template>
  <div>
    <div class="hero">
      <div>
        <h1>2026 年上半年职业资格考试报名进行中</h1>
        <p>本期开放企业人力资源管理师、电工、健康管理师等工种，材料线上提交、审核进度实时可查，
          通过后即可缴费并生成准考证；题库练习与模拟考试记录会自动汇成学情报告。</p>
        <div class="row" style="margin-top: 18px">
          <el-button type="primary" size="large" @click="$router.push('/portal/plans')">查看考试计划</el-button>
          <el-button size="large" class="ghost" @click="$router.push('/portal/practice')">继续刷题</el-button>
        </div>
      </div>
      <div class="side">
        <div class="small dim">本期在办批次</div>
        <div class="n mono">{{ openPlans }} 个</div>
        <div class="small dim" style="margin-top: 12px">我的待办</div>
        <div class="todo">
          <span v-if="todo.materials">材料补正 {{ todo.materials }} 项</span>
          <span v-if="todo.pay">待缴费 {{ todo.pay }} 笔</span>
          <span v-if="!todo.materials && !todo.pay">暂无待办，进度正常</span>
        </div>
      </div>
    </div>

    <div class="row" style="margin: 22px 0 12px">
      <h2 style="font-size: 18px">正在报名的考试计划</h2>
      <span class="spacer"></span>
      <el-link type="primary" :underline="false" @click="$router.push('/portal/plans')">全部计划 →</el-link>
    </div>
    <div class="cards">
      <div v-for="p in plans" :key="p.id" class="panel plan" @click="$router.push('/portal/plan/' + p.id)">
        <img :src="p.cover" class="cover" alt="考试计划封面" />
        <div class="pad">
          <div class="row" style="margin-bottom: 6px">
            <span class="tag" :class="'st' + p.status">{{ PLAN_STATUS[p.status].text }}</span>
            <span class="spacer"></span>
            <span class="small muted">已报 {{ p.enrolled }} / {{ p.quota }}</span>
          </div>
          <h3>{{ p.title }}</h3>
          <div class="meta">
            <span>{{ p.jobType }} · {{ p.level }}</span>
            <span>考试 {{ p.examDate }}</span>
          </div>
          <div class="row" style="margin-top: 12px">
            <span class="fee mono">¥ {{ Number(p.fee).toFixed(2) }}</span>
            <span class="spacer"></span>
            <el-button size="small" type="primary" plain>查看详情</el-button>
          </div>
        </div>
      </div>
      <el-empty v-if="!plans.length" description="当前没有开放报名的批次" style="grid-column: span 3" />
    </div>

    <div class="two">
      <div class="panel">
        <div class="row" style="margin-bottom: 14px">
          <h3 style="font-size: 16px">我的章节掌握度</h3>
          <span class="spacer"></span>
          <el-link type="primary" :underline="false" @click="$router.push('/portal/report')">学情报告 →</el-link>
        </div>
        <div v-if="chapters.length">
          <div v-for="c in chapters" :key="c.chapter" class="chapter">
            <div class="row small">
              <b>{{ c.chapter }}</b>
              <span class="spacer"></span>
              <span class="muted">{{ c.done }} / {{ c.total }} 题 · 正确率 {{ c.accuracy }}%</span>
            </div>
            <div class="bar" style="margin-top: 7px">
              <i :style="{ width: c.total ? Math.min(100, (c.done / c.total) * 100) + '%' : '0%' }"></i>
            </div>
          </div>
        </div>
        <el-empty v-else description="还没有练习记录，去题库刷几道题吧" :image-size="70" />
      </div>

      <div class="panel">
        <div class="row" style="margin-bottom: 12px">
          <h3 style="font-size: 16px">公告</h3>
          <span class="spacer"></span>
          <el-link type="primary" :underline="false" @click="$router.push('/portal/notices')">全部</el-link>
        </div>
        <div v-for="n in notices" :key="n.id" class="notice" @click="$router.push('/portal/notices')">
          <div>
            <b class="small">{{ n.title }}</b>
            <div class="small muted clamp">{{ n.content }}</div>
          </div>
          <span class="small muted">{{ (n.publishAt || '').slice(5, 10) }}</span>
        </div>
        <el-empty v-if="!notices.length" description="暂无公告" :image-size="70" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getPlans, getMyRegistrations, getNotices, getProgress, getReport } from '@/api'
import { PLAN_STATUS } from '@/utils/format'

const plans = ref([])
const notices = ref([])
const chapters = ref([])
const openPlans = ref(0)
const todo = ref({ materials: 0, pay: 0 })

const hasTodo = computed(() => todo.value.materials + todo.value.pay > 0)

async function load() {
  try {
    const data = await getPlans({ status: 1, page: 1, size: 9 })
    plans.value = (data.records || []).slice(0, 3)
    openPlans.value = data.total || plans.value.length
  } catch (e) {
    plans.value = []
  }
  try {
    const data = await getNotices({ page: 1, size: 3 })
    notices.value = data.records || []
  } catch (e) {
    notices.value = []
  }
  try {
    const data = await getMyRegistrations({ page: 1, size: 50 })
    const list = data.records || []
    todo.value = {
      materials: list.filter((r) => r.auditStatus === 2).length,
      pay: list.filter((r) => r.auditStatus === 1 && r.payStatus === 0).length
    }
    // 用最近一条报名的工种去取章节掌握度，没有报名则取默认工种
    const last = list[0]
    const jobType = last ? last.jobType : '企业人力资源管理师'
    const level = last ? last.level : '三级'
    const progress = await getProgress({ jobType, level })
    chapters.value = (progress || []).slice(0, 4)
  } catch (e) {
    chapters.value = []
  }
}

onMounted(load)
</script>

<style scoped>
.hero {
  background: linear-gradient(120deg, #12245c, #1b4fd8 72%);
  color: #fff; border-radius: 16px; padding: 26px 28px;
  display: grid; grid-template-columns: 1.38fr 0.62fr; gap: 22px;
}
.hero h1 { color: #fff; font-size: 24px; }
.hero p { color: #bcccf4; font-size: 13px; margin-top: 10px; line-height: 1.85; }
.hero .ghost { background: rgba(255, 255, 255, 0.14); border-color: rgba(255, 255, 255, 0.3); color: #fff; }
.hero .side { background: rgba(255, 255, 255, 0.12); border-radius: 12px; padding: 14px 16px; }
.dim { color: #c9d6f5; }
.hero .n { font-size: 26px; font-weight: 700; color: #fff; }
.todo { font-size: 13px; margin-top: 4px; }
.cards { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.plan { padding: 0; overflow: hidden; cursor: pointer; transition: transform 0.15s, box-shadow 0.15s; }
.plan:hover { transform: translateY(-2px); box-shadow: 0 8px 24px rgba(22, 35, 58, 0.12) !important; }
.cover { width: 100%; height: 132px; object-fit: cover; display: block; background: #e8eef9; }
.pad { padding: 14px 16px 16px; }
.plan h3 { font-size: 15px; line-height: 1.5; min-height: 45px; }
.meta { display: flex; gap: 14px; font-size: 12.5px; color: var(--muted); margin-top: 6px; }
.fee { color: var(--accent); font-weight: 700; font-size: 16px; }
.tag { border-radius: 6px; font-size: 11.5px; padding: 1px 8px; background: var(--primary-soft); color: var(--primary); }
.tag.st0 { background: #eef2f8; color: #54657f; }
.tag.st2 { background: #fff4e3; color: #b26a00; }
.two { display: grid; grid-template-columns: 1.15fr 0.85fr; gap: 16px; margin-top: 16px; }
.chapter { padding: 9px 0; border-bottom: 1px dashed #edf1f8; }
.chapter:last-child { border-bottom: none; }
.notice {
  display: flex; gap: 10px; padding: 10px 0; border-bottom: 1px solid #f0f4fa; cursor: pointer;
}
.notice:last-child { border-bottom: none; }
.notice > div { flex: 1; min-width: 0; }
.clamp {
  overflow: hidden; text-overflow: ellipsis; display: -webkit-box;
  -webkit-line-clamp: 1; -webkit-box-orient: vertical;
}
</style>
