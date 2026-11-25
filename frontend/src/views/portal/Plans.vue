<template>
  <div>
    <div class="page-head">
      <div>
        <h2>考试计划</h2>
        <div class="sub">按工种、批次查看开放报名的考试，材料清单与费用以计划详情为准</div>
      </div>
      <el-button @click="$router.push('/portal/registrations')">我的报名</el-button>
    </div>

    <div class="filters">
      <el-select v-model="query.jobType" placeholder="全部工种" clearable>
        <el-option v-for="j in jobTypes" :key="j" :label="j" :value="j" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable>
        <el-option label="报名中" :value="1" />
        <el-option label="未开始" :value="0" />
        <el-option label="已截止" :value="2" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="考试名称 / 工种" clearable @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="grid">
      <div v-for="p in list" :key="p.id" class="panel card" @click="open(p.id)">
        <img :src="p.cover" class="cover" alt="考试计划封面" />
        <div class="body">
          <div class="row" style="margin-bottom: 6px">
            <span class="tag" :class="'st' + p.status">{{ PLAN_STATUS[p.status].text }}</span>
            <span class="spacer"></span>
            <span class="small muted">已报 {{ p.enrolled }} / {{ p.quota }}</span>
          </div>
          <h3>{{ p.title }}</h3>
          <div class="meta">
            <span><b>工种</b>{{ p.jobType }} · {{ p.level }}</span>
            <span><b>考试</b>{{ p.examDate }}</span>
            <span><b>考点</b>{{ p.examRoom }}</span>
            <span><b>材料</b>{{ materialCount(p) }} 项</span>
          </div>
          <div class="row" style="margin-top: 12px">
            <span class="fee mono">¥ {{ Number(p.fee).toFixed(2) }}</span>
            <span class="spacer"></span>
            <el-button size="small" :type="p.status === 1 ? 'primary' : 'default'"
                       :disabled="p.status !== 1" @click.stop="open(p.id, true)">
              {{ p.status === 1 ? '立即报名' : '暂不可报名' }}
            </el-button>
          </div>
        </div>
      </div>
    </div>

    <div class="pager">
      <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                     v-model:current-page="query.page" v-model:page-size="query.size"
                     :page-sizes="[9, 12, 24]" @current-change="load" @size-change="load" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getPlans, getDict } from '@/api'
import { PLAN_STATUS } from '@/utils/format'

const router = useRouter()
const list = ref([])
const total = ref(0)
const jobTypes = ref(['企业人力资源管理师', '电工', '健康管理师', '保育师', '茶艺师'])
const query = reactive({ jobType: '', status: 1, keyword: '', page: 1, size: 9 })

function materialCount(p) {
  return p.materialRequired ? p.materialRequired.split(',').length : 0
}

async function load() {
  const data = await getPlans({ ...query, status: query.status === '' ? undefined : query.status })
  list.value = data.records || []
  total.value = data.total || 0
}

function search() {
  query.page = 1
  load()
}

function reset() {
  query.jobType = ''
  query.status = 1
  query.keyword = ''
  search()
}

function open(id, apply) {
  router.push({ path: '/portal/plan/' + id, query: apply ? { apply: 1 } : {} })
}

onMounted(async () => {
  try {
    const dict = await getDict('job_type')
    if (dict && dict.length) jobTypes.value = dict.map((d) => d.value)
  } catch (e) {
    /* 字典失败用内置列表 */
  }
  load()
})
</script>

<style scoped>
.grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.card { padding: 0; overflow: hidden; cursor: pointer; transition: transform 0.15s, box-shadow 0.15s; }
.card:hover { transform: translateY(-2px); box-shadow: 0 8px 24px rgba(22, 35, 58, 0.12) !important; }
.cover { width: 100%; height: 140px; object-fit: cover; display: block; background: #e8eef9; }
.body { padding: 14px 16px 16px; }
.card h3 { font-size: 15px; line-height: 1.5; min-height: 45px; }
.meta { display: grid; gap: 3px; font-size: 12.5px; color: var(--muted); margin-top: 6px; }
.meta b { color: #7d8ca3; font-weight: 500; margin-right: 6px; }
.fee { color: var(--accent); font-weight: 700; font-size: 16px; }
.tag { border-radius: 6px; font-size: 11.5px; padding: 1px 8px; background: var(--primary-soft); color: var(--primary); }
.tag.st0 { background: #eef2f8; color: #54657f; }
.tag.st2 { background: #fff4e3; color: #b26a00; }
</style>
