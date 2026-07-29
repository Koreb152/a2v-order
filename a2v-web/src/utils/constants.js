export const ORDER_STATUS = {
  COMPLETED:   { label: '已完成',     color: '#64748B' },
  NOT_STARTED: { label: '未开始',     color: '#9CA3AF' },
  DELAYED:     { label: '已延误',     color: '#EF4444' },
  URGENT:      { label: '临近交期',   color: '#F59E0B' },
  RUNNING:     { label: '正常推进',   color: '#14B8A6' }
}

export const CHECKLIST_STATUS = {
  NOT_STARTED:     { label: '未开始', color: '#9CA3AF' },
  IN_PROGRESS:     { label: '进行中', color: '#EAB308' },
  COMPLETED:       { label: '已完成', color: '#22C55E' },
  DELAYED:         { label: '已延误', color: '#EF4444' },
  NOT_APPLICABLE:  { label: '不适用', color: '#9CA3AF' }
}

export const STAGES = [
  { order: 1, name: '报价与中标',          color: '#5B9BD5' },
  { order: 2, name: '建档·设计·合规',      color: '#7B8FC4' },
  { order: 3, name: '产前样(PP)→ATP',      color: '#9B7EBD' },
  { order: 4, name: '大货生产与测试',      color: '#57A98A' },
  { order: 5, name: '尾期验货与出运',      color: '#C99A57' }
]

export const CATEGORIES = [
  { value: 'PARTY', label: '派对' },
  { value: 'CARD',  label: '贺卡' },
  { value: 'BAG',   label: '纸袋' }
]

export const REGIONS = [
  { value: 'US', label: '美国 US' },
  { value: 'EU', label: '欧洲 EU' }
]

export const ROLES = [
  { value: 'ADMIN',  label: '管理员' },
  { value: 'EDITOR', label: '编辑员' },
  { value: 'VIEWER', label: '只读' }
]

export const REP_LIST = ['小王', '小李', '小张']

export const MILESTONES = [
  { idx: 0, name: '未开始' },
  { idx: 1, name: '下单 (PO 确认)' },
  { idx: 2, name: '回签 PO / Buying Spec' },
  { idx: 3, name: '产前样批准' },
  { idx: 4, name: 'ATP' },
  { idx: 5, name: '产中样批准' },
  { idx: 6, name: '尾期验货 FRI' },
  { idx: 7, name: 'ATS' },
  { idx: 8, name: '出货 Handover' }
]
