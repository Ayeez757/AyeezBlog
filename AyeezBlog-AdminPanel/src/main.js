import { createApp } from 'vue';
import App from './App.vue';
import router from './router';
import './assets/main.css';

// 引入 Element Plus
import ElementPlus from 'element-plus';
import 'element-plus/dist/index.css'; // 引入样式

localStorage.removeItem('token')

const app = createApp(App);

// 使用 Element Plus
app.use(ElementPlus);
app.use(router);

app.mount('#app');