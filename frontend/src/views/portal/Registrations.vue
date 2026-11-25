<template>
  <div>
    <div class="page-head">
      <div>
        <h2>我的报名</h2>
        <div class="sub">审核进度、缴费状态与准考证都在这里；被退回的报名可补正材料后重新提交</div>
      </div>
      <el-button type="primary" @click="$router.push('/portal/plans')">去报名</el-button>
    </div>

    <div class="filters">
      <el-radio-group v-model="status" @change="search">
        <el-radio-button :value="''">全部</el-radio-button>
        <el-radio-button :value="0">待审核</el-radio-button>
        <el-radio-button :value="1">已通过</el-radio-button>
        <el-radio-button :value="2">已退回</el-radio-button>
      </el-radio-group>
      <span class="spacer"></span>
      <span class="small muted">共 {{ total }} 条报名记录</span>
    </div>

    <div class="panel" style="padding: 0">
      <el-table :data="list" style="width: 100%">
        <el-table-column prop="regNo" label="报名号" min-width="160" />
        <el-table-column prop="planTitle" label="考试计划" min-width="240" show-overflow-tooltip />
        <el-table-column label="工种 / 等级" min-width="150">
          <template #default="{ row }">{{ row.jobType }} · {{ row.level }}</template>
        </el-table-column>
        <el-table-column label="考试日期" min-width="110">
          <template #default="{ row }">{{ row.examDate }}</template>
        </el-table-column>
        <el-table-column label="审核状态" min-width="100">
          <template #default="{ row }">
            <el-tag :type="AUDIT_STATUS[row.auditStatus].type" size="small">
              {{ AUDIT_STATUS[row.auditStatus].text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="缴费" min-width="90">
          <template #default="{ row }">
            <el-tag :type="PAY_STATUS[row.payStatus].type" size="small" effect="plain">
              {{ PAY_STATUS[row.payStatus].text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="提交时间" min-width="160" />
        <el-table-column label="操作" min-width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="$router.push('/portal/registration/' + row.id)">查看</el-button>
            <el-button v-if="row.auditStatus === 1 && row.payStatus === 0" link type="primary"
                       @click="$router.push('/portal/registration/' + row.id)">缴费</el-button>
            <el-button v-if="row.ticketNo" link @click="$router.push('/portal/registration/' + row.id)">准考证</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!list.length" description="还没有报名记录" :image-size="80" />
      <div class="pager" style="padding: 0 16px 14px">
        <el-pagination background layout="total, prev, pager, next" :total="total"
                       v-model:current-page="page" :page-size="size" @current-change="load" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getMyRegistrations } from '@/api'
import { AUDIT_STATUS, PAY_STATUS } from '@/utils/format'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const status = ref('')

async function load() {
  const data = await getMyRegistrations({
    page: page.value,
    size,
    auditStatus: status.value === '' ? undefined : status.value
  })
  list.value = data.records || []
  total.value = data.total || 0
}

function search() {
  page.value = 1
  load()
}

onMounted(load)
</script>
