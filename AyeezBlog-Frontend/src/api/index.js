// src/api/index.js
import axios from 'axios';

// 后端地址：
// - 生产/手机访问：默认同域（由 nginx/网关反代到后端），避免写死 localhost 导致移动端请求失败
// - 开发环境：可用 VITE_API_BASE_URL 覆盖，或使用 vite proxy（见 vite.config.js）
const BASE_URL = (import.meta && import.meta.env && import.meta.env.VITE_API_BASE_URL) ? import.meta.env.VITE_API_BASE_URL : '/';


// 创建 axios 实例
const apiClient = axios.create({
  baseURL: BASE_URL,
  timeout: 10000, // 请求超时时间
  headers: {
    'Content-Type': 'application/json',
  },
});

// 封装通用请求方法
export const request = async (method, url, data = null) => {
  try {
    const response = await apiClient({
      method,
      url,
      data,
    });
    return response.data;
  } catch (error) {
    console.error('API 请求失败:', error);
    throw error;
  }
};

// 封装具体的 API 接口
// 后端统一前缀：/api
export const fetchLogs = () => request('GET', '/api/logs');
export const createLog = (logData) => request('POST', '/api/logs', logData);
export const updateLog = (id, logData) => request('PUT', `/api/logs/${id}`, logData);
export const deleteLog = (id) => request('DELETE', `/api/logs/${id}`);

// 获取文章列表（支持分页）
export const fetchPosts = (
  page = 1,
  pageSize = 10,
  orderBy = 'update_time',
  orderType = 'desc',
) => {
  const params = new URLSearchParams({
    page: String(page),
    pageSize: String(pageSize),
    orderBy,
    orderType,
  });
  return request('GET', `/api/post/list?${params.toString()}`);
};

// 归档和评论聚合按服务端实际页大小读取，兼容严格模式。
export const fetchAllPosts = async () => {
  const posts = [];
  for (let page = 1; ; page++) {
    const { data } = await fetchPosts(page, 50);
    if (!Array.isArray(data?.rows) || !Number.isSafeInteger(data.total) || !Number.isInteger(data.pageSize) || data.pageSize < 1) {
      throw new Error('文章分页响应格式错误');
    }
    posts.push(...data.rows);
    if (!data.rows.length || page * data.pageSize >= data.total) {
      return posts;
    }
  }
};

// 获取单篇文章的 API（调用后端接口）
export const fetchPostById = (id) => {
  return request('GET', `/api/post/get?${new URLSearchParams({ id })}`);
};

// 获取站点统计（PV/UV）
export const fetchSiteStats = () => request('GET', '/api/post/stats');

// 获取友链分组列表（固定原路径）
export const fetchLinks = () => request('GET', '/api/links/list');

// 关于页追番列表（后端 blog_about_anime，按 sort 排序）
export const fetchAboutAnimeList = () => request('GET', '/api/about/anime/list');

// 相册列表（前台）
export const fetchAlbums = () => request('GET', '/api/album/list');

// 相册详情（前台）
export const fetchAlbumById = (id) => request('GET', `/api/album/get?id=${id}`);

// 说说（朋友圈）
export const fetchTalks = (
  page = 1,
  pageSize = 10,
  orderBy = 'created_at',
  orderType = 'desc',
) => {
  const params = new URLSearchParams({
    page: String(page),
    pageSize: String(pageSize),
    orderBy,
    orderType,
  });
  return request('GET', `/api/talk/list?${params.toString()}`);
};

export const fetchTalkById = (id) => {
  return request('GET', `/api/talk/get?id=${id}`);
};

// 说说侧边栏配置
export const fetchTalkSidebar = () => request('GET', '/api/talk/sidebar/get');

// 上报一次访问
export const trackSiteVisit = (visitorKey, path = '/') => {
  const params = new URLSearchParams({ path });
  return apiClient.post(`/api/post/stats/track?${params.toString()}`, null, {
    headers: {
      'X-Visitor-Key': visitorKey,
    },
  }).then((res) => res.data);
};
