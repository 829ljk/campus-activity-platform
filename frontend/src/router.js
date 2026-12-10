import { createRouter, createWebHistory } from 'vue-router'
import HomeView from './views/HomeView.vue'
import LoginView from './views/LoginView.vue'
import ActivityDetailView from './views/ActivityDetailView.vue'
import MyActivitiesView from './views/MyActivitiesView.vue'
import ProfileView from './views/ProfileView.vue'
import CalendarView from './views/CalendarView.vue'

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    { path: '/', component: HomeView },
    { path: '/login', component: LoginView },
    { path: '/activities/:id', component: ActivityDetailView },
    { path: '/mine', component: MyActivitiesView, meta: { auth: true } },
    { path: '/calendar', component: CalendarView },
    { path: '/profile', component: ProfileView, meta: { auth: true } }
  ]
})
router.beforeEach(to => {
  if (to.meta.auth && !JSON.parse(localStorage.getItem('campus-user') || 'null')) return '/login?redirect=' + encodeURIComponent(to.fullPath)
})
export default router

