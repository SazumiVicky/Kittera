import { randomInt } from 'node:crypto'
import { rm } from 'node:fs/promises'

const sazumi_alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'
const sazumi_code_length = 12

export const sazumi_code_prefix = 'VIKI-GANTENG-'

function createCode() {
  let sazumi_code = sazumi_code_prefix
  for (let sazumi_index = 0; sazumi_index < sazumi_code_length; sazumi_index += 1) {
    sazumi_code += sazumi_alphabet[randomInt(sazumi_alphabet.length)]
  }
  return sazumi_code
}

export function createStore({ lifetimeMs: sazumi_lifetime, maxStorageBytes: sazumi_max_storage }) {
  const sazumi_entries = new Map()
  let sazumi_reserved = 0

  function usedBytes() {
    let sazumi_total = sazumi_reserved
    for (const sazumi_entry of sazumi_entries.values()) sazumi_total += sazumi_entry.size
    return sazumi_total
  }

  async function remove(sazumi_code) {
    const sazumi_entry = sazumi_entries.get(sazumi_code)
    if (!sazumi_entry) return
    sazumi_entries.delete(sazumi_code)
    await rm(sazumi_entry.path, { force: true }).catch(() => {})
  }

  function sweep() {
    const sazumi_now = Date.now()
    for (const [sazumi_code, sazumi_entry] of sazumi_entries) {
      if (!sazumi_entry.sending && sazumi_entry.expiresAt <= sazumi_now) void remove(sazumi_code)
    }
  }

  const sazumi_timer = setInterval(sweep, 15000)

  return {
    reserve(sazumi_bytes) {
      if (usedBytes() + sazumi_bytes > sazumi_max_storage) return false
      sazumi_reserved += sazumi_bytes
      return true
    },
    release(sazumi_bytes) {
      sazumi_reserved -= sazumi_bytes
    },
    add({ path: sazumi_path, type: sazumi_type, size: sazumi_size }) {
      let sazumi_code = createCode()
      while (sazumi_entries.has(sazumi_code)) sazumi_code = createCode()
      const sazumi_expires = Date.now() + sazumi_lifetime
      sazumi_entries.set(sazumi_code, {
        path: sazumi_path,
        type: sazumi_type,
        size: sazumi_size,
        expiresAt: sazumi_expires,
        sending: false
      })
      return { code: sazumi_code, expiresAt: sazumi_expires }
    },
    claim(sazumi_code) {
      const sazumi_entry = sazumi_entries.get(sazumi_code)
      if (!sazumi_entry) return { status: 'invalid' }
      if (sazumi_entry.sending) return { status: 'busy' }
      if (sazumi_entry.expiresAt <= Date.now()) {
        void remove(sazumi_code)
        return { status: 'invalid' }
      }
      sazumi_entry.sending = true
      return { status: 'ready', path: sazumi_entry.path, type: sazumi_entry.type }
    },
    unclaim(sazumi_code) {
      const sazumi_entry = sazumi_entries.get(sazumi_code)
      if (sazumi_entry) sazumi_entry.sending = false
    },
    remove,
    stop() {
      clearInterval(sazumi_timer)
    }
  }
}
