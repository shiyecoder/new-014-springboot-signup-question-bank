/**
 * 全局时间 / 金额 / 状态格式化：全系统统一调用，禁止在模板里手写 slice 或 toLocaleString
 */

function pad(n) {
  return n < 10 ? '0' + n : '' + n
}

/**
 * @param {string|number|Date} value 后端统一返回 yyyy-MM-dd HH:mm:ss
 * @param {string} pattern 支持 YYYY MM DD HH mm ss
 */
export function formatTime(value, pattern = 'YYYY-MM-DD HH:mm:ss') {
  if (!value) return '—'
  let d
  if (value instanceof Date) {
    d = value
  } else if (typeof value === 'number') {
    d = new Date(value)
  } else {
    d = new Date(String(value).replace(/-/g, '/').replace('T', ' ').slice(0, 19))
  }
  if (isNaN(d.getTime())) return String(value)
  return pattern
    .replace('YYYY', d.getFullYear())
    .replace('MM', pad(d.getMonth() + 1))
    .replace('DD', pad(d.getDate()))
    .replace('HH', pad(d.getHours()))
    .replace('mm', pad(d.getMinutes()))
    .replace('ss', pad(d.getSeconds()))
}

export function formatDate(value) {
  return formatTime(value, 'YYYY-MM-DD')
}

export function formatMinute(value) {
  return formatTime(value, 'MM-DD HH:mm')
}

/** 分钟数转「X 分 Y 秒」 */
export function formatDuration(seconds) {
  if (seconds === null || seconds === undefined) return '—'
  const s = Math.max(0, Math.floor(seconds))
  const m = Math.floor(s / 60)
  return m > 0 ? `${m} 分 ${pad(s % 60)} 秒` : `${s} 秒`
}

/** 金额：¥1,234.50 */
export function formatMoney(value) {
  if (value === null || value === undefined || value === '') return '—'
  const num = Number(value)
  if (isNaN(num)) return String(value)
  return '¥' + num.toFixed(2).replace(/\B(?=(\d{3})+(?!\d))/g, ',')
}

export function today() {
  return formatTime(new Date(), 'YYYY-MM-DD')
}

/* ---------------- 业务状态字典（与后端 tinyint 取值一一对应） ---------------- */

/**
 * 状态字典统一包一层代理：取到未定义的状态值时返回占位项，
 * 避免后端枚举扩展（或多态数据）时模板里 dict[x].type 直接抛错白屏
 */
function safeDict(dict) {
  return new Proxy(dict, {
    get(target, key) {
      if (key in target) return target[key]
      return { text: '未知', type: 'info' }
    }
  })
}

export const AUDIT_STATUS = safeDict({
  0: { text: '待审核', type: 'warning' },
  1: { text: '已通过', type: 'success' },
  2: { text: '已退回', type: 'danger' }
})

export const PAY_STATUS = safeDict({
  0: { text: '未缴费', type: 'danger' },
  1: { text: '已缴费', type: 'success' }
})

export const PLAN_STATUS = safeDict({
  0: { text: '未开始', type: 'info' },
  1: { text: '报名中', type: 'primary' },
  2: { text: '已截止', type: 'warning' }
})

export const Q_TYPE = { 1: '单选题', 2: '多选题', 3: '判断题' }

export const MOCK_STATUS = safeDict({
  0: { text: '进行中', type: 'primary' },
  1: { text: '已交卷', type: 'success' },
  2: { text: '申诉中', type: 'warning' },
  3: { text: '已重判', type: 'info' }
})

export const REVIEW_STATUS = safeDict({
  0: { text: '待复核', type: 'warning' },
  1: { text: '已发布', type: 'success' },
  2: { text: '已退回', type: 'danger' }
})

export const ROLE_TEXT = { ADMIN: '机构管理员', AUDITOR: '审核员', CANDIDATE: '考生' }

export function dictText(dict, key) {
  return dict[key] ? dict[key].text : '—'
}

export function dictType(dict, key) {
  return dict[key] ? dict[key].type : 'info'
}
