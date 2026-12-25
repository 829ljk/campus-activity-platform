import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './styles.css'
import './premium.css'
import './tech.css'
import './liquid.css'
import './direction.css'
import './mindflow.css'
import './reviews.css'
import './daylight.css'
import './spring.css'
import { reveal } from './motion'

document.documentElement.dataset.theme = localStorage.getItem('campus-theme') === 'dark' ? 'dark' : 'light'
createApp(App).use(router).directive('reveal', reveal).mount('#app')

