import request from '@/utils/request'

export * from './articles.js'

// =====================
// 说说（朋友圈）
// =====================
export const getTalkList = (params) => {
  return request.get('/admin/talk/list', { params })
}

export const addTalk = (data) => {
  return request.post('/admin/talk/add', data)
}

export const getTalkDetail = (params) => {
  return request.get('/admin/talk/get', { params })
}

export const updateTalk = (data) => {
  return request.put('/admin/talk/update', data)
}

export const deleteTalk = (params) => {
  return request.delete('/admin/talk/delete', { params })
}

// 说说页侧边栏配置
export const getTalkSidebar = () => {
  return request.get('/admin/talk/sidebar/get')
}

export const updateTalkSidebar = (data) => {
  return request.put('/admin/talk/sidebar/update', data)
}

// 仅服务端校验并重新编码通过的图片会发布到七牛。
export function uploadQiniuImage(file, dir, onUploadProgress) {
  const form = new FormData()
  form.append('file', file)
  form.append('dir', dir)
  return request.post('/admin/upload/qiniu/image', form, { onUploadProgress })
}

export function checkAdminSession() {
  return request.get('/admin/session', { skipAuthRedirect: true })
}

// 登录接口
export function loginApi(data) {
  return request.post('/admin/login', data)
}

// 登出接口
export function logoutApi() {
  return request.post('/admin/logout')
}

export * from './taxonomy.js'

// 友链分类管理
export const getLinkClassList = (params) => {
  return request.get('/admin/links/class/list', { params })
}

export const addLinkClass = (data) => {
  return request.post('/admin/links/class/add', data)
}

export const updateLinkClass = (data) => {
  return request.put('/admin/links/class/update', data)
}

export const deleteLinkClass = (params) => {
  return request.delete('/admin/links/class/delete', { params })
}

// 友链管理
export const getLinkList = (params) => {
  return request.get('/admin/links/link/list', { params })
}

export const addLink = (data) => {
  return request.post('/admin/links/link/add', data)
}

export const updateLink = (data) => {
  return request.put('/admin/links/link/update', data)
}

export const deleteLink = (params) => {
  return request.delete('/admin/links/link/delete', { params })
}

// 日志管理
export const getLogList = (params) => {
  return request.get('/admin/logs/list', { params })
}

export const addLogVersion = (data) => {
  return request.post('/admin/logs/add', data)
}

export const updateLogVersion = (data) => {
  return request.put('/admin/logs/update', data)
}

export const deleteLogVersion = (params) => {
  return request.delete('/admin/logs/delete', { params })
}

export const setCurrentLogVersion = (data) => {
  return request.post('/admin/logs/set-current', data)
}

// 管理端控制台：站点流量（PV/UV）仪表盘
export const getAdminDashboardStats = (params) => {
  return request.get('/admin/stats/dashboard', { params })
}

// 关于页追番列表
export const getAboutAnimeList = () => {
  return request.get('/admin/about/anime/list')
}

export const addAboutAnime = (data) => {
  return request.post('/admin/about/anime/add', data)
}

export const updateAboutAnime = (data) => {
  return request.put('/admin/about/anime/update', data)
}

export const deleteAboutAnime = (params) => {
  return request.delete('/admin/about/anime/delete', { params })
}

export const reorderAboutAnime = (data) => {
  return request.put('/admin/about/anime/reorder', data)
}

export * from './albums.js'
