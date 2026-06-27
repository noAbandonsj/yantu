import { computed, effectScope, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useSettingsStore } from '../stores/settings'
import type { MusicId } from '../api/settings'

const audioPaths: Record<Exclude<MusicId, 'none'>, string> = {
  rain: '/audio/rain.wav',
  lofi: '/audio/lofi.wav',
  library: '/audio/library.wav'
}

const audio = typeof Audio !== 'undefined' ? new Audio() : null
const blocked = ref(false)
const playing = ref(false)
const scope = effectScope(true)
let watcherStarted = false

if (audio) {
  audio.loop = true
  audio.volume = 0.45
}

export function useBackgroundMusic() {
  const settings = useSettingsStore()

  const canPlay = computed(() =>
    settings.settings.musicEnabled && settings.settings.musicId !== 'none'
  )

  async function play() {
    if (!audio || !canPlay.value) return
    const musicId = settings.settings.musicId as Exclude<MusicId, 'none'>
    const nextSrc = audioPaths[musicId]
    if (!audio.src.endsWith(nextSrc)) {
      audio.src = nextSrc
      audio.load()
    }
    try {
      await audio.play()
      playing.value = true
      blocked.value = false
    } catch {
      playing.value = false
      blocked.value = true
    }
  }

  function stop() {
    if (!audio) return
    audio.pause()
    audio.currentTime = 0
    playing.value = false
    blocked.value = false
  }

  async function retryFromUserGesture() {
    await play()
    if (playing.value) ElMessage.success('背景音乐已播放')
  }

  if (!watcherStarted) {
    watcherStarted = true
    scope.run(() => {
      watch(
        () => [settings.settings.musicEnabled, settings.settings.musicId],
        () => {
          if (canPlay.value) play()
          else stop()
        }
      )
    })
  }

  return { blocked, playing, canPlay, play, stop, retryFromUserGesture }
}
