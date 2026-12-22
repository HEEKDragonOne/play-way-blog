<template>
  <span ref="element" class="typed-text"></span>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import Typed from 'typed.js'

const props = defineProps({
  text: { type: String, default: '' },
  enabled: { type: Boolean, default: true },
  typeSpeed: { type: Number, default: 70 },
  cursorChar: { type: String, default: '_' },
  loop: { type: Boolean, default: false },
})

const element = ref(null)
let typed = null

function create() {
  if (!element.value) return
  typed = new Typed(element.value, {
    strings: ['  ', props.text || ' '],
    typeSpeed: props.enabled ? props.typeSpeed : 0,
    cursorChar: props.cursorChar,
    loop: props.loop,
    showCursor: true,
  })
}

function destroy() {
  if (typed) {
    typed.destroy()
    typed = null
  }
}

onMounted(create)
onBeforeUnmount(destroy)

watch(
  () => [props.text, props.enabled],
  () => {
    destroy()
    create()
  },
)
</script>
