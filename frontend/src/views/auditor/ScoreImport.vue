<template>
  <div>
    <div class="page-head">
      <div>
        <h2>成绩导入</h2>
        <div class="sub">支持 .xlsx / .csv，列顺序为「报名号 | 理论分 | 实操分」；导入后进入待复核，复核通过才对外发布</div>
      </div>
      <el-button type="primary" @click="$router.push('/auditor/score-review')">去复核</el-button>
    </div>

    <div class="two">
      <div class="panel">
        <h3 style="font-size: 16px; margin-bottom: 12px">上传成绩文件</h3>
        <el-upload drag :show-file-list="false" :http-request="doImport" accept=".xlsx,.csv,.txt">
          <el-icon style="font-size: 34px; color: var(--primary)"><UploadFilled /></el-icon>
          <div class="small" style="margin-top: 8px">把文件拖到这里，或<em style="color: var(--primary)">点击选择</em></div>
          <div class="small muted" style="margin-top: 4px">单文件不超过 20MB，首行可为表头</div>
        </el-upload>
        <div class="row" style="margin-top: 12px">
          <el-button link type="primary" @click="downloadTemplate">下载导入模板（CSV）</el-button>
          <span class="spacer"></span>
          <span class="small muted">及格线：理论 ≥60 且 实操 ≥60</span>
        </div>

        <div v-if="result" class="result">
          <div class="row">
            <el-tag type="success">批次 {{ result.batch }}</el-tag>
            <span class="small">成功 {{ result.success }} 条 · 失败 {{ result.fail }} 条</span>
          </div>
          <ul v-if="result.errors && result.errors.length" class="errs">
            <li v-for="(e, i) in result.errors" :key="i">{{ e }}</li>
          </ul>
        </div>
      </div>

      <div class="panel">
        <h3 style="font-size: 16px; margin-bottom: 12px">导入说明</h3>
        <ol class="rules">
          <li>第一列必须是报名号（如 ZK20261028000001），与「报名管理」中的编号一致。</li>
          <li>第二列理论分、第三列实操分，取值 0–100，可带小数。</li>
          <li>已存在成绩的报名号会被覆盖为新的待复核记录，证书编号重新生成。</li>
          <li>导入成功后成绩处于「待复核」，考生端暂不可见。</li>
          <li>复核通过后系统写入发布时间，考生在「我的成绩」中可查。</li>
        </ol>
        <el-alert type="warning" :closable="false" show-icon style="margin-top: 10px"
                  title="成绩一旦发布不可自行修改，如确有错误需退回后重新导入。" />
      </div>
    </div>

    <div class="panel" style="margin-top: 16px">
      <div class="row" style="margin-bottom: 10px">
        <h3 style="font-size: 16px">最近导入的批次</h3>
        <span class="spacer"></span>
        <span class="small muted">按导入时间倒序</span>
      </div>
      <el-table :data="batches" size="small">
        <el-table-column prop="importBatch" label="批次号" min-width="160" />
        <el-table-column prop="planTitle" label="考试计划" min-width="240" show-overflow-tooltip />
        <el-table-column prop="total" label="条数" min-width="80" />
        <el-table-column label="待复核" min-width="90">
          <template #default="{ row }">
            <span class="mono" :style="{ color: row.pending ? 'var(--warning)' : 'var(--muted)' }">{{ row.pending }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="导入时间" min-width="150" />
      </el-table>
      <el-empty v-if="!batches.length" description="还没有导入记录" :image-size="70" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { getScoreList, importScores } from '@/api'

const result = ref(null)
const batches = ref([])

async function doImport(option) {
  try {
    result.value = await importScores(option.file)
    if (result.value.fail) {
      ElMessage.warning(`导入完成：成功 ${result.value.success} 条，失败 ${result.value.fail} 条`)
    } else {
      ElMessage.success(`导入成功，共 ${result.value.success} 条，等待复核`)
    }
    await loadBatches()
  } catch (e) {
    /* 拦截器已提示 */
  }
}

function downloadTemplate() {
  const csv = '报名号,理论分,实操分\nZK202610100001,78,82\n'
  const blob = new Blob(['\ufeff' + csv], { type: 'text/csv;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = '成绩导入模板.csv'
  a.click()
  URL.revokeObjectURL(a.href)
}

async function loadBatches() {
  const data = await getScoreList({ page: 1, size: 100 })
  const map = {}
  ;(data.records || []).forEach((r) => {
    const key = r.importBatch || '未分批'
    if (!map[key]) {
      map[key] = { importBatch: key, planTitle: r.planTitle, total: 0, pending: 0, createTime: r.createTime }
    }
    map[key].total += 1
    if (r.reviewStatus === 0) map[key].pending += 1
  })
  batches.value = Object.values(map).slice(0, 6)
}

onMounted(loadBatches)
</script>

<style scoped>
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
:deep(.el-upload-dragger) { padding: 26px 10px; border-radius: 12px; background: #fbfdff; }
.result { margin-top: 14px; background: #f7f9fd; border-radius: 10px; padding: 12px; }
.errs { margin: 8px 0 0; padding-left: 18px; font-size: 12.5px; color: var(--danger); line-height: 1.9; }
.rules { margin: 0; padding-left: 18px; font-size: 13px; color: #4c5f7d; line-height: 2; }
em { font-style: normal; }
</style>
