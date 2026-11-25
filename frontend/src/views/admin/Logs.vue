<template>
  <div>
    <div class="page-head">
      <div>
        <h2>操作日志</h2>
        <div class="sub">记录管理端与审核台的写操作，含操作人、请求地址与耗时，便于问题追溯</div>
      </div>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </div>

    <div class="filters">
      <el-select v-model="module" placeholder="全部模块" clearable filterable allow-create @change="search">
        <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
      </el-select>
      <el-input v-model="keyword" placeholder="在当前页内搜索操作人或动作" clearable />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="panel" style="padding: 0">
      <el-table :data="shown" style="width: 100%">
        <el-table-column prop="createTime" label="时间" min-width="164" />
        <el-table-column prop="module" label="模块" min-width="112">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" type="info">{{ row.module }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="action" label="操作" min-width="160" />
        <el-table-column prop="operatorName" label="操作人" min-width="110">
          <template #default="{ row }">{{ row.operatorName || '—' }}</template>
        </el-table-column>
        <el-table-column label="请求" min-width="300">
          <template #default="{ row }">
            <span class="method" :class="(row.requestMethod || '').toLowerCase()">{{ row.requestMethod }}</span>
            <span class="mono small">{{ row.requestUri }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" min-width="130" />
        <el-table-column label="耗时" min-width="96">
          <template #default="{ row }">
            <span class="mono" :style="{ color: row.costMs > 800 ? 'var(--warning)' : 'var(--text)' }">
              {{ row.costMs }} ms
            </span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!shown.length" description="暂无日志记录" :image-size="80" />
      <div class="pager" style="padding: 0 16px 14px">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="page" v-model:page-size="size" :page-sizes="[10, 20, 50]"
                       @current-change="load" @size-change="search" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getLogs } from '@/api'

const MODULES = ['考试计划', '报名审核', '题库管理', '成绩复核', '用户管理', '角色管理', '系统管理',
  '公告管理', '个人信息', '认证']

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const module = ref('')
const keyword = ref('')
const loading = ref(false)
const modules = ref(MODULES)

/** 关键字只筛当前页，避免与后端 sql 拼装混淆 */
const shown = computed(() => {
  const kw = keyword.value.trim()
  if (!kw) return list.value
  return list.value.filter((r) =>
    String(r.action || '').includes(kw) || String(r.operatorName || '').includes(kw))
})

async function load() {
  loading.value = true
  try {
    const data = await getLogs({
      page: page.value, size: size.value,
      module: module.value || undefined
    })
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function reset() {
  module.value = ''
  keyword.value = ''
  search()
}

onMounted(load)
</script>

<style scoped>
.method {
  display: inline-block; min-width: 46px; font-size: 11px; font-weight: 700; text-align: center;
  padding: 1px 6px; border-radius: 5px; margin-right: 8px; background: #eef2f8; color: #4c5f7d;
}
.method.post { background: #e8f6ee; color: #12a150; }
.method.put { background: #eaf0ff; color: #1b4fd8; }
.method.delete { background: #fdecec; color: #d93a3a; }
</style>
