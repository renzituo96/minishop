import { createApp } from 'vue'
import { createPinia } from 'pinia'
import {
  Aside,
  Button,
  Checkbox,
  Content,
  Dialog,
  Form,
  FormItem,
  Header,
  Icon,
  Input,
  InputNumber,
  Layout,
  Loading,
  Menu,
  MenuItem,
  Option,
  Pagination,
  Popconfirm,
  Progress,
  Radio,
  RadioButton,
  RadioGroup,
  Rate,
  Select,
  Space,
  Swiper,
  SwiperItem,
  TabPanel,
  Tabs,
  Tag,
  Textarea
} from 'tdesign-vue-next'
import 'tdesign-vue-next/es/style/index.css'
import '@/assets/styles/index.scss'

import App from './App.vue'
import router from './router'

const app = createApp(App)
app.use(createPinia())
app.use(router)

const tdesignComponents = [
  Aside,
  Button,
  Checkbox,
  Content,
  Dialog,
  Form,
  FormItem,
  Header,
  Icon,
  Input,
  InputNumber,
  Layout,
  Loading,
  Menu,
  MenuItem,
  Option,
  Pagination,
  Popconfirm,
  Progress,
  Radio,
  RadioButton,
  RadioGroup,
  Rate,
  Select,
  Space,
  Swiper,
  SwiperItem,
  TabPanel,
  Tabs,
  Tag,
  Textarea
]
tdesignComponents.forEach(comp => app.use(comp))

app.mount('#app')
