/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        cream: {
          50: '#FFFDF9',
          100: '#FBF6EE',
          200: '#F3E9D9',
          300: '#E5D6BE'
        },
        sage: {
          50: '#EEF7F1',
          100: '#D8EDE0',
          500: '#3B8461',
          600: '#2D6A4F',
          700: '#22523D'
        },
        peach: {
          50: '#FFF5EE',
          100: '#FFE8D8',
          500: '#D97248',
          700: '#9C4221'
        },
        skysoft: {
          50: '#EFF7FC',
          100: '#DCEEF9',
          600: '#1D5F8A'
        }
      },
      fontFamily: {
        sans: [
          '"Noto Sans"',
          '"Noto Sans Devanagari"',
          '"Noto Sans Telugu"',
          '"Noto Sans Tamil"',
          '"Noto Sans Kannada"',
          '"Noto Sans Malayalam"',
          '"Noto Sans Bengali"',
          '"Noto Sans Gujarati"',
          '"Noto Sans Gurmukhi"',
          '"Noto Sans Oriya"',
          '"Noto Sans Arabic"',
          'system-ui',
          'sans-serif'
        ]
      }
    }
  },
  plugins: []
};
