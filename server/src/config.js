import { mkdirSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join, resolve } from 'node:path'

const sazumi_number = (process.env.SAZUMI_BOT_NUMBER ?? '').replace(/\D/g, '')
if (!/^[1-9]\d{7,14}$/.test(sazumi_number)) {
  throw new Error('SAZUMI_BOT_NUMBER must be a phone number with country code, for example 6281234567890')
}

const sazumi_max_mb = Number(process.env.SAZUMI_MAX_MB || 64)
if (!Number.isFinite(sazumi_max_mb) || sazumi_max_mb <= 0) {
  throw new Error('SAZUMI_MAX_MB must be a positive number')
}

const sazumi_port = Number(process.env.PORT || 3000)
if (!Number.isInteger(sazumi_port) || sazumi_port < 1 || sazumi_port > 65535) {
  throw new Error('PORT must be a valid port number')
}

const sazumi_root = join(tmpdir(), 'kittera')
const sazumi_upload_dir = join(sazumi_root, 'uploads')
const sazumi_work_dir = join(sazumi_root, 'work')

const sazumi_max_bytes = Math.floor(sazumi_max_mb * 1024 * 1024)

export const sazumi_config = {
  port: sazumi_port,
  botNumber: sazumi_number,
  sessionDir: resolve(process.env.SAZUMI_SESSION_DIR || '/data/session'),
  uploadDir: sazumi_upload_dir,
  maxBytes: sazumi_max_bytes,
  maxStorageBytes: sazumi_max_bytes * 8,
  codeLifetimeMs: 10 * 60 * 1000,
  maxWrongCodes: 5
}

export function prepareTempFolders() {
  rmSync(sazumi_root, { recursive: true, force: true })
  mkdirSync(sazumi_upload_dir, { recursive: true, mode: 0o700 })
  mkdirSync(sazumi_work_dir, { recursive: true, mode: 0o700 })
  process.env.TMPDIR = sazumi_work_dir
}

export function removeTempFolders() {
  rmSync(sazumi_root, { recursive: true, force: true })
}
