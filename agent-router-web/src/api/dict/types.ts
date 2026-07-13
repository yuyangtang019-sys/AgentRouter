export interface DictOption {
  label: string;
  value: number;
}

/**
 * 字典接口返回的 data 类型
 * 后端 R<Map<Integer, String>> 经 BaseResponse 解包后，data 即为 Record<string, string>
 */
export type DictMap = Record<string, string>;
