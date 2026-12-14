import { createRouter, createWebHistory } from 'vue-router'
import HomeView from './views/HomeView.vue'
import LoginView from './views/LoginView.vue'
import ActivityDetailView from './views/ActivityDetailView.vue'
import MyActivitiesView from './views/MyActivitiesView.vue'
import ProfileView from './views/ProfileView.vue'
import CalendarView from './views/CalendarView.vue'
import AdminView from './views/AdminView.vue'

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    { path: '/', component: HomeView },
    { path: '/login', component: LoginView },
    { path: '/activities/:id', component: ActivityDetailView },
    { path: '/mine', component: MyActivitiesView, meta: { role: 'STUDENT' } },
    { path: '/calendar', component: CalendarView },
    { path: '/profile', component: ProfileView, meta: { role: 'STUDENT' } },
    { path: '/admin', component: AdminView, meta: { role: 'ADMIN' } }
  ]
})
router.beforeEach(to => {
  const user = JSON.parse(localStorage.getItem('campus-user') || 'null')
  if (to.meta.role && !user?.token) return '/login?redirect=' + encodeURIComponent(to.fullPath)
  if (to.meta.role && user.role !== to.meta.role) return user.role === 'ADMIN' ? '/admin' : '/'
})
export default router

