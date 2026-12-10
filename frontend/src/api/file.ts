import request, { type PortalKey } from '@/utils/request'

export type UploadBizType = 'goods' | 'shop' | 'brand' | 'banner' | 'avatar' | 'common'

export interface FileUploadResult {
  url: string
  filename: string
  originalName: string
  contentType: string
  size: number
}

export const fileApi = {
  uploadImage: (file: File, bizType: UploadBizType = 'common', portal?: PortalKey) => {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('bizType', bizType)
    return request.post<any, FileUploadResult>('/files/upload', formData, {
      headers: portal ? { 'X-Portal': portal } : undefined
    })
  }
}
