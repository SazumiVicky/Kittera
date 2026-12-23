import { randomUUID } from 'node:crypto'
import { createWriteStream } from 'node:fs'
import { rm, stat } from 'node:fs/promises'
import { join } from 'node:path'
import { pipeline } from 'node:stream/promises'
import sazumi_multipart from '@fastify/multipart'
import sazumi_rate_limit from '@fastify/rate-limit'
import Fastify from 'fastify'
import pino from 'pino'
import { createBot } from './bot.js'
import { prepareTempFolders, removeTempFolders, sazumi_config } from './config.js'
import { detectType } from './media.js'
import { createStore } from './store.js'

const sazumi_log = pino({ level: 'info' })

prepareTempFolders()

const sazumi_store = createStore({
  lifetimeMs: sazumi_config.codeLifetimeMs,
  maxStorageBytes: sazumi_config.maxStorageBytes
})
const sazumi_bot = createBot({ config: sazumi_config, store: sazumi_store, log: sazumi_log })

const sazumi_app = Fastify({
  loggerInstance: sazumi_log,
  disableRequestLogging: true,
  trustProxy: 1,
  requestTimeout: 15 * 60 * 1000,
  bodyLimit: sazumi_config.maxBytes + 1024 * 1024
})

sazumi_app.setErrorHandler((sazumi_error, sazumi_request, sazumi_reply) => {
  const sazumi_status = sazumi_error.statusCode ?? 500
  if (sazumi_status === 413) return sazumi_reply.code(413).send({ error: 'too_large' })
  if (sazumi_status === 429) return sazumi_reply.code(429).send({ error: 'rate_limited' })
  if (sazumi_status < 500) return sazumi_reply.code(sazumi_status).send({ error: 'bad_request' })
  sazumi_log.error({ reason: sazumi_error.code ?? sazumi_error.name }, 'Request failed')
  return sazumi_reply.code(500).send({ error: 'server_error' })
})

sazumi_app.setNotFoundHandler((sazumi_request, sazumi_reply) =>
  sazumi_reply.code(404).send({ error: 'not_found' })
)

await sazumi_app.register(sazumi_rate_limit, { max: 120, timeWindow: '1 minute' })
await sazumi_app.register(sazumi_multipart, {
  limits: { fileSize: sazumi_config.maxBytes, files: 1, fields: 4 }
})

sazumi_app.get('/health', async () => ({
  status: 'ok',
  whatsapp: sazumi_bot.isOnline() ? 'online' : 'offline',
  max_bytes: sazumi_config.maxBytes
}))

sazumi_app.post(
  '/upload',
  { config: { rateLimit: { max: 20, timeWindow: '10 minutes' } } },
  async (sazumi_request, sazumi_reply) => {
    if (!sazumi_bot.isOnline()) return sazumi_reply.code(503).send({ error: 'bot_offline' })

    const sazumi_length = Number(sazumi_request.headers['content-length']) || 0
    if (sazumi_length > sazumi_config.maxBytes + 65536) {
      return sazumi_reply.code(413).send({ error: 'too_large' })
    }

    const sazumi_space = sazumi_length > 0
      ? Math.min(sazumi_length, sazumi_config.maxBytes)
      : sazumi_config.maxBytes
    if (!sazumi_store.reserve(sazumi_space)) {
      return sazumi_reply.code(503).send({ error: 'storage_full' })
    }

    const sazumi_path = join(sazumi_config.uploadDir, randomUUID())
    const sazumi_abort = new AbortController()
    const sazumi_on_close = () => {
      if (!sazumi_request.raw.complete) sazumi_abort.abort()
    }
    sazumi_request.raw.once('close', sazumi_on_close)
    let sazumi_saved = false

    try {
      const sazumi_part = await sazumi_request.file()
      if (!sazumi_part) return sazumi_reply.code(400).send({ error: 'bad_request' })

      await pipeline(
        sazumi_part.file,
        createWriteStream(sazumi_path, { flags: 'wx', mode: 0o600 }),
        { signal: sazumi_abort.signal }
      )
      if (sazumi_part.file.truncated) return sazumi_reply.code(413).send({ error: 'too_large' })

      const sazumi_type = await detectType(sazumi_path)
      if (!sazumi_type) return sazumi_reply.code(415).send({ error: 'unsupported_type' })

      const { size: sazumi_size } = await stat(sazumi_path)
      const sazumi_ticket = sazumi_store.add({
        path: sazumi_path,
        type: sazumi_type,
        size: sazumi_size
      })
      sazumi_saved = true
      return {
        code: sazumi_ticket.code,
        wa_link: `https://wa.me/${sazumi_config.botNumber}?text=${encodeURIComponent(`${sazumi_ticket.code}\n\nSend this message without changing it.`)}`,
        expires_at: sazumi_ticket.expiresAt
      }
    } catch (sazumi_error) {
      if (sazumi_abort.signal.aborted) return sazumi_reply.code(400).send({ error: 'bad_request' })
      throw sazumi_error
    } finally {
      sazumi_request.raw.off('close', sazumi_on_close)
      sazumi_store.release(sazumi_space)
      if (!sazumi_saved) await rm(sazumi_path, { force: true }).catch(() => {})
    }
  }
)

let sazumi_closing = false

async function shutdown() {
  if (sazumi_closing) return
  sazumi_closing = true
  sazumi_log.info('Shutting down')
  const sazumi_limit = new Promise((sazumi_resolve) => setTimeout(sazumi_resolve, 8000))
  await Promise.race([
    Promise.allSettled([sazumi_app.close(), sazumi_bot.stop()]),
    sazumi_limit
  ])
  sazumi_store.stop()
  removeTempFolders()
  process.exit(0)
}

process.on('SIGTERM', shutdown)
process.on('SIGINT', shutdown)

await sazumi_app.listen({ port: sazumi_config.port, host: '0.0.0.0' })
await sazumi_bot.start()
