/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        // Theme Color Reference: https://colorhunt.co/palette/57564f7a7a73dddad0f8f3ce
        // Primary Palette: 57564F (Charcoal), 7A7A73 (Slate Muted), DDDAD0 (Cream Light), F8F3CE (Cream Gold Accent)
        brand: {
          DEFAULT: '#f8f3ce',
          hover: '#eee7b3',
          dark: '#3d3c37',
          accent: '#f8f3ce',
          muted: '#7a7a73',
          light: '#fcfaf0',
        },
        surface: {
          bg: '#141413',        // Deep Charcoal App Background
          panel: '#1c1c1a',     // Card & Panel background
          card: '#22221f',      // Primary card surface
          hover: '#2b2a26',     // Hover state
          border: '#383733',    // Subdued border
          borderLight: '#57564f', // Theme Primary Dark Charcoal Border
        },
        txt: {
          primary: '#dddad0',   // Theme Light Cream (#DDDAD0)
          secondary: '#b3af9f', // Muted Secondary text
          muted: '#7a7a73',     // Theme Muted Neutral (#7A7A73)
          accent: '#f8f3ce',    // Theme Cream Gold (#F8F3CE)
          dark: '#141413',      // Contrast Dark text on light buttons
        },
        status: {
          success: '#62b884',
          successBg: '#18261e',
          successBorder: '#274732',
          warning: '#e6a15c',
          warningBg: '#2b2016',
          warningBorder: '#47321e',
          error: '#e05c5c',
          errorBg: '#2c1818',
          errorBorder: '#4a2323',
          info: '#5da5da',
          infoBg: '#17222c',
          infoBorder: '#233c52',
        }
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', 'sans-serif'],
        mono: ['JetBrains Mono', 'Fira Code', 'monospace'],
      },
      boxShadow: {
        'brand-glow': '0 0 20px -3px rgba(248, 243, 206, 0.15)',
        'panel': '0 4px 20px -2px rgba(0, 0, 0, 0.4)',
      }
    },
  },
  plugins: [],
}
