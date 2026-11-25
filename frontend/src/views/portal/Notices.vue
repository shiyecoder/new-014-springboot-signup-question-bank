<template>
  <div>
    <div class="page-head">
      <div>
        <h2>公告通知</h2>
        <div class="sub">报名须知、考试安排与成绩发布公告，按发布时间倒序</div>
      </div>
    </div>

    <div class="panel" style="padding: 0">
      <div v-for="n in list" :key="n.id" class="item" @click="open(n)">
        <img :src="n.cover" class="cover" alt="公告配图" />
        <div class="body">
          <b>{{ n.title }}</b>
          <p class="small muted clamp">{{ n.content }}</p>
          <div class="small muted" style="margin-top: 4px">{{ n.publishAt }}</div>
        </div>
        <el-button link type="primary">查看</el-button>
      </div>
      <el-empty v-if="!list.length" description="暂无公告" :image-size="80" />
    </div>

    <div class="pager">
      <el-pagination background layout="total, prev, pager, next" :total="total"
                     v-model:current-page="page" :page-size="size" @current-change="load" />
    </div>

    <el-dialog v-model="visible" :title="current.title" width="620px">
      <img v-if="current.cover" :src="current.cover" class="detail-cover" alt="公告配图" />
      <p class="content">{{ current.content }}</p>
      <div class="small muted" style="margin-top: 10px">发布时间：{{ current.publishAt }}</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getNotices } from '@/api'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 6
const visible = ref(false)
const current = ref({})

async function load() {
  const data = await getNotices({ page: page.value, size })
  list.value = data.records || []
  total.value = data.total || 0
}

function open(n) {
  current.value = n
  visible.value = true
}

onMounted(load)
</script>

<style scoped>
.item {
  display: flex; align-items: center; gap: 14px; padding: 14px 16px;
  border-bottom: 1px solid #f0f4fa; cursor: pointer;
}
.item:last-child { border-bottom: none; }
.item:hover { background: #f7faff; }
.cover { width: 96px; height: 66px; border-radius: 8px; object-fit: cover; flex-shrink: 0; background: #eef2f8; }
.body { flex: 1; min-width: 0; }
.clamp { overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.detail-cover { width: 100%; height: 220px; object-fit: cover; border-radius: 10px; margin-bottom: 12px; }
.content { font-size: 13.5px; line-height: 2; color: var(--text); white-space: pre-wrap; }
</style>
