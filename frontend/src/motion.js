import { gsap } from 'gsap'
import { ScrollTrigger } from 'gsap/ScrollTrigger'

gsap.registerPlugin(ScrollTrigger)

export function prefersReducedMotion() {
  return window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

export const reveal = {
  mounted(el, binding) {
    if (prefersReducedMotion()) return
    const options = binding.value || {}
    el._revealAnimation = gsap.fromTo(el,
      { autoAlpha: 0, y: options.y ?? 22, scale: .985 },
      {
        autoAlpha: 1, y: 0, scale: 1, duration: options.duration ?? .68,
        delay: options.delay ?? 0, ease: 'back.out(1.18)',
        scrollTrigger: { trigger: el, start: 'top 94%', once: true }
      })
  },
  unmounted(el) {
    el._revealAnimation?.scrollTrigger?.kill()
    el._revealAnimation?.kill()
    delete el._revealAnimation
  }
}
