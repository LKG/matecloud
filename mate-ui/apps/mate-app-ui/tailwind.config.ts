// Tailwind(仅 mate-app-ui): gotab 风设计令牌。
// preflight 关闭 —— Vant 自带组件样式, 避免 normalize 冲突。
import type { Config } from 'tailwindcss'

export default <Partial<Config>>{
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        // 交互主色只允许一个 Ant Blue(参考 gotab)
        primary: {
          DEFAULT: '#1677ff',
          soft: '#69b1ff',
          deep: '#0e5fd8',
        },
        // 价格/警示梯度
        hot: { DEFAULT: '#ff4d4f', deep: '#d9363e', warn: '#faad14' },
        ok: '#02c160',
        ink: {
          88: 'rgba(0,0,0,0.88)',
          60: 'rgba(0,0,0,0.6)',
          40: 'rgba(0,0,0,0.4)',
        },
      },
      borderRadius: { card: '16px', btn: '8px' },
      boxShadow: { glass: '0 8px 32px rgba(14, 42, 84, 0.12)' },
      backdropBlur: { glass: '40px' },
    },
  },
  corePlugins: { preflight: false },
}
