import { open } from 'node:fs/promises'
import sharp from 'sharp'

const sazumi_mp4_brands = new Set([
  'isom', 'iso2', 'iso4', 'iso5', 'iso6', 'mp41', 'mp42', 'avc1', 'MSNV'
])

export async function detectType(sazumi_path) {
  const sazumi_file = await open(sazumi_path, 'r')
  try {
    const sazumi_head = Buffer.alloc(12)
    const { bytesRead: sazumi_count } = await sazumi_file.read(sazumi_head, 0, 12, 0)
    if (sazumi_count < 12) return null
    if (sazumi_head[0] === 0xff && sazumi_head[1] === 0xd8 && sazumi_head[2] === 0xff) return 'photo'
    const sazumi_box = sazumi_head.toString('latin1', 4, 8)
    const sazumi_brand = sazumi_head.toString('latin1', 8, 12)
    if (sazumi_box === 'ftyp' && sazumi_mp4_brands.has(sazumi_brand)) return 'video'
    return null
  } finally {
    await sazumi_file.close()
  }
}

async function describePhoto(sazumi_path) {
  try {
    const sazumi_meta = await sharp(sazumi_path).metadata()
    const sazumi_turned = (sazumi_meta.orientation ?? 1) >= 5
    const sazumi_thumb = await sharp(sazumi_path)
      .rotate()
      .resize({ width: 72 })
      .jpeg({ quality: 50 })
      .toBuffer()
    return {
      width: sazumi_turned ? sazumi_meta.height : sazumi_meta.width,
      height: sazumi_turned ? sazumi_meta.width : sazumi_meta.height,
      jpegThumbnail: sazumi_thumb.toString('base64')
    }
  } catch {
    return {}
  }
}

export async function buildMessage(sazumi_path, sazumi_type) {
  if (sazumi_type === 'video') {
    return { video: { url: sazumi_path }, mimetype: 'video/mp4' }
  }
  return {
    image: { url: sazumi_path },
    mimetype: 'image/jpeg',
    ...(await describePhoto(sazumi_path))
  }
}
