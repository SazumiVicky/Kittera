import { mkdir, rm } from 'node:fs/promises'
import makeWASocket, {
  DisconnectReason,
  isJidBroadcast,
  isJidGroup,
  isJidNewsletter,
  isLidUser,
  isPnUser,
  useMultiFileAuthState
} from 'baileys'
import pino from 'pino'
import sazumi_qrcode from 'qrcode-terminal'
import { buildMessage } from './media.js'
import { sazumi_code_prefix } from './store.js'

const sazumi_silent = pino({ level: 'silent' })
const sazumi_max_delay = 60000
const sazumi_stall_ms = 180000
const sazumi_max_pairing = 5
const sazumi_code_pattern = new RegExp(`\\b${sazumi_code_prefix}[A-Z0-9]+\\b`)

function readText(sazumi_message) {
  const sazumi_content = sazumi_message.message?.ephemeralMessage?.message ?? sazumi_message.message
  return sazumi_content?.conversation ?? sazumi_content?.extendedTextMessage?.text ?? ''
}

export function createBot({ config: sazumi_config, store: sazumi_store, log: sazumi_log }) {
  const sazumi_attempts = new Map()
  const sazumi_jobs = new Set()
  let sazumi_socket = null
  let sazumi_auth = null
  let sazumi_online = false
  let sazumi_stopped = false
  let sazumi_retry = 0
  let sazumi_retry_timer = null
  let sazumi_last_event = Date.now()
  let sazumi_pairing_count = 0

  function isBlocked(sazumi_sender) {
    const sazumi_record = sazumi_attempts.get(sazumi_sender)
    if (!sazumi_record) return false
    if (sazumi_record.until <= Date.now()) {
      sazumi_attempts.delete(sazumi_sender)
      return false
    }
    return sazumi_record.count >= sazumi_config.maxWrongCodes
  }

  function addWrongAttempt(sazumi_sender) {
    const sazumi_record = sazumi_attempts.get(sazumi_sender) ?? {
      count: 0,
      until: Date.now() + sazumi_config.codeLifetimeMs
    }
    sazumi_record.count += 1
    sazumi_attempts.set(sazumi_sender, sazumi_record)
    return sazumi_record.count
  }

  function reply(sazumi_message, sazumi_content) {
    return sazumi_socket.sendMessage(sazumi_message.key.remoteJid, sazumi_content, { quoted: sazumi_message })
  }

  async function replyText(sazumi_message, sazumi_text) {
    try {
      await reply(sazumi_message, { text: sazumi_text })
    } catch {
      sazumi_log.warn('Reply could not be sent')
    }
  }

  async function markRead(sazumi_message) {
    try {
      await sazumi_socket.readMessages([sazumi_message.key])
    } catch {
      sazumi_log.warn('Message could not be marked as read')
    }
  }

  async function handleMessage(sazumi_message, sazumi_live) {
    const sazumi_chat = sazumi_message.key?.remoteJid
    if (!sazumi_chat || sazumi_message.key.fromMe) return
    if (!isPnUser(sazumi_chat) && !isLidUser(sazumi_chat)) return
    await markRead(sazumi_message)

    const sazumi_match = readText(sazumi_message).toUpperCase().match(sazumi_code_pattern)
    if (!sazumi_match || isBlocked(sazumi_chat)) return

    const sazumi_code = sazumi_match[0]
    const sazumi_claim = sazumi_store.claim(sazumi_code)
    if (sazumi_claim.status === 'busy') return

    if (sazumi_claim.status === 'invalid') {
      if (!sazumi_live) return
      const sazumi_count = addWrongAttempt(sazumi_chat)
      await replyText(
        sazumi_message,
        sazumi_count >= sazumi_config.maxWrongCodes
          ? 'Too many wrong codes. Try again in 10 minutes.'
          : 'This code is wrong or has expired. Upload again in Kittera to get a new one.'
      )
      return
    }

    let sazumi_sent
    try {
      const sazumi_content = await buildMessage(sazumi_claim.path, sazumi_claim.type)
      sazumi_sent = await reply(sazumi_message, sazumi_content)
    } catch {
      sazumi_store.unclaim(sazumi_code)
      sazumi_log.warn('Media could not be sent')
      await replyText(sazumi_message, 'Sending failed. Please send the code again.')
      return
    }
    await sazumi_store.remove(sazumi_code)
    sazumi_log.info('Media sent')
    await replyText(
      sazumi_sent ?? sazumi_message,
      'Your media was sent successfully.\n\nNext step: forward it to your story. Hold the photo or video above, tap Forward, then choose My status.'
    )
  }

  function scheduleReconnect(sazumi_delay) {
    if (sazumi_stopped) return
    clearTimeout(sazumi_retry_timer)
    sazumi_retry_timer = setTimeout(() => {
      sazumi_retry_timer = null
      void connect()
    }, sazumi_delay)
  }

  function nextDelay() {
    const sazumi_delay = Math.min(1000 * 2 ** sazumi_retry, sazumi_max_delay)
    sazumi_retry = Math.min(sazumi_retry + 1, 10)
    return sazumi_delay + Math.floor(Math.random() * 500)
  }

  async function handleClose(sazumi_status) {
    sazumi_online = false
    sazumi_socket = null
    if (sazumi_stopped) return

    if (sazumi_status === DisconnectReason.loggedOut) {
      sazumi_log.warn('WhatsApp logged out, a new QR code is needed')
      sazumi_auth = null
      await rm(sazumi_config.sessionDir, { recursive: true, force: true })
      scheduleReconnect(nextDelay())
      return
    }
    if (sazumi_status === DisconnectReason.restartRequired) {
      scheduleReconnect(500)
      return
    }
    if (sazumi_status === DisconnectReason.connectionReplaced) {
      sazumi_log.warn('This session is open somewhere else')
      scheduleReconnect(sazumi_max_delay)
      return
    }
    const sazumi_delay = nextDelay()
    sazumi_log.warn({ status: sazumi_status, delay: sazumi_delay }, 'WhatsApp disconnected, reconnecting')
    scheduleReconnect(sazumi_delay)
  }

  function showQr(sazumi_qr) {
    sazumi_qrcode.generate(sazumi_qr, { small: true }, (sazumi_image) => {
      console.log(`Scan this QR code with the bot phone:\n${sazumi_image}`)
    })
  }

  async function showPairingCode(sazumi_current, sazumi_qr) {
    try {
      const sazumi_code = await sazumi_current.requestPairingCode(sazumi_config.botNumber)
      console.log(`PAIRING CODE: ${sazumi_code.slice(0, 4)}-${sazumi_code.slice(4)}`)
      return true
    } catch {
      sazumi_log.warn('Pairing code was refused, showing a QR code')
      if (sazumi_socket === sazumi_current) showQr(sazumi_qr)
      return false
    }
  }

  async function connect() {
    if (sazumi_stopped) return
    sazumi_last_event = Date.now()
    try {
      if (!sazumi_auth) {
        await mkdir(sazumi_config.sessionDir, { recursive: true })
        sazumi_auth = await useMultiFileAuthState(sazumi_config.sessionDir)
      }
      if (sazumi_stopped) return

      const sazumi_session = sazumi_auth
      const sazumi_current = makeWASocket({
        auth: sazumi_session.state,
        logger: sazumi_silent,
        markOnlineOnConnect: false,
        syncFullHistory: false,
        shouldSyncHistoryMessage: () => false,
        shouldIgnoreJid: (sazumi_jid) =>
          Boolean(isJidGroup(sazumi_jid) || isJidBroadcast(sazumi_jid) || isJidNewsletter(sazumi_jid))
      })
      sazumi_socket = sazumi_current
      let sazumi_pairing = null

      sazumi_current.ev.on('creds.update', () => {
        if (sazumi_auth !== sazumi_session) return
        sazumi_session.saveCreds().catch(() => sazumi_log.error('Session could not be saved'))
      })

      sazumi_current.ev.on('connection.update', (sazumi_update) => {
        if (sazumi_socket !== sazumi_current) return
        sazumi_last_event = Date.now()
        if (sazumi_update.qr) {
          sazumi_retry = 0
          if (!sazumi_pairing && sazumi_pairing_count < sazumi_max_pairing) {
            sazumi_pairing_count += 1
            sazumi_pairing = showPairingCode(sazumi_current, sazumi_update.qr)
          } else {
            Promise.resolve(sazumi_pairing).then((sazumi_ready) => {
              if (!sazumi_ready && sazumi_socket === sazumi_current) showQr(sazumi_update.qr)
            })
          }
        }
        if (sazumi_update.connection === 'open') {
          sazumi_online = true
          sazumi_retry = 0
          sazumi_pairing_count = 0
          sazumi_log.info('WhatsApp connected')
        }
        if (sazumi_update.connection === 'close') {
          handleClose(sazumi_update.lastDisconnect?.error?.output?.statusCode).catch(() => {
            sazumi_log.error('Session cleanup failed')
            scheduleReconnect(nextDelay())
          })
        }
      })

      sazumi_current.ev.on('messages.upsert', ({ messages: sazumi_messages, type: sazumi_type }) => {
        for (const sazumi_message of sazumi_messages) {
          const sazumi_job = handleMessage(sazumi_message, sazumi_type === 'notify')
            .catch(() => sazumi_log.error('Message could not be handled'))
            .finally(() => sazumi_jobs.delete(sazumi_job))
          sazumi_jobs.add(sazumi_job)
        }
      })
    } catch (sazumi_error) {
      sazumi_log.error({ reason: sazumi_error?.code ?? sazumi_error?.name }, 'WhatsApp could not start')
      scheduleReconnect(nextDelay())
    }
  }

  function endSocket() {
    const sazumi_old = sazumi_socket
    sazumi_socket = null
    sazumi_online = false
    if (sazumi_old) Promise.resolve(sazumi_old.end(undefined)).catch(() => {})
  }

  const sazumi_watchdog = setInterval(() => {
    const sazumi_now = Date.now()
    for (const [sazumi_sender, sazumi_record] of sazumi_attempts) {
      if (sazumi_record.until <= sazumi_now) sazumi_attempts.delete(sazumi_sender)
    }
    if (sazumi_online || sazumi_retry_timer || sazumi_now - sazumi_last_event < sazumi_stall_ms) return
    sazumi_log.warn('WhatsApp connection stalled, restarting it')
    endSocket()
    scheduleReconnect(nextDelay())
  }, 30000)

  return {
    start: connect,
    isOnline: () => sazumi_online,
    async stop() {
      sazumi_stopped = true
      clearInterval(sazumi_watchdog)
      clearTimeout(sazumi_retry_timer)
      await Promise.allSettled([...sazumi_jobs])
      endSocket()
    }
  }
}
