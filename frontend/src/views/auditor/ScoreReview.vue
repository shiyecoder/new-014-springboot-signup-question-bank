<template>
  <div>
    <div class="page-head">
      <div>
        <h2>成绩复核</h2>
        <div class="sub">复核通过后成绩对外发布并生成证书编号；发现问题可退回，由录入人重新导入</div>
      </div>
      <el-button @click="$router.push('/auditor/score-import')">成绩导入</el-button>
    </div>

    <div class="filters">
      <el-radio-group v-model="reviewStatus" @change="search">
        <el-radio-button :value="0">待复核</el-radio-button>
        <el-radio-button :value="1">已发布</el-radio-button>
        <el-radio-button :value="2">已退回</el-radio-button>
        <el-radio-button :value="''">全部</el-radio-button>
      </el-radio-group>
      <el-input v-model="keyword" placeholder="姓名 / 报名号" clearable @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
      <span class="spacer"></span>
      <span class="small muted">共 {{ total }} 条</span>
    </div>

    <div class="panel" style="padding: 0">
      <el-table :data="list" style="width: 100%">
        <el-table-column prop="regNo" label="报名号" min-width="160" />
        <el-table-column prop="name" label="姓名" min-width="90" />
        <el-table-column prop="planTitle" label="考试计划" min-width="230" show-overflow-tooltip />
        <el-table-column label="理论 / 实操" min-width="130">
          <template #default="{ row }">
            <span class="mono">{{ row.theoryScore }} / {{ row.practiceScore }}</span>
          </template>
        </el-table-column>
        <el-table-column label="结论" min-width="90">
          <template #default="{ row }">
            <el-tag :type="row.passed === 1 ? 'success' : 'danger'" size="small">
              {{ row.passed === 1 ? '通过' : '未通过' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="复核状态" min-width="110">
          <template #default="{ row }">
            <el-tag :type="REVIEW_STATUS[row.reviewStatus].type" size="small">
              {{ REVIEW_STATUS[row.reviewStatus].text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="certNo" label="证书编号" min-width="170">
          <template #default="{ row }"><span class="mono">{{ row.certNo || '—' }}</span></template>
        </el-table-column>
        <el-table-column prop="reviewTime" label="复核时间" min-width="150" />
        <el-table-column label="操作" min-width="140" fixed="right">
          <template #default="{ row }">
            <template v-if="row.reviewStatus === 0">
              <el-button link type="primary" :loading="acting === row.id" @click="review(row, true)">通过</el-button>
              <el-button link type="danger" @click="review(row, false)">退回</el-button>
            </template>
            <span v-else class="small muted">已处理</span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!list.length" description="没有符合条件的成绩" :image-size="80" />
      <div class="pager" style="padding: 0 16px 14px">
        <el-pagination background layout="total, prev, pager, next" :total="total"
                       v-model:current-page="page" :page-size="size" @current-change="load" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getScoreList, reviewScore } from '@/api'
import { REVIEW_STATUS } from '@/utils/format'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const reviewStatus = ref(0)
const keyword = ref('')
const acting = ref(0)

async function load() {
  const data = await getScoreList({
    reviewStatus: reviewStatus.value === '' ? undefined : reviewStatus.value,
    keyword: keyword.value || undefined,
    page: page.value,
    size
  })
  list.value = data.records || []
  total.value = data.total || 0
}

function search() {
  page.value = 1
  load()
}

async function review(row, pass) {
  try {
    await ElMessageBox.confirm(
      pass ? `确认发布 ${row.name} 的成绩？发布后考生立即可查。` : `确认退回 ${row.name} 的成绩？`,
      pass ? '复核通过' : '复核退回', { type: 'warning' }
    )
  } catch (e) {
    return
  }
  acting.value = row.id
  try {
    await reviewScore(row.id, { pass })
    ElMessage.success(pass ? '已发布' : '已退回')
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    acting.value = 0
  }
}

onMounted(load)
</script>
