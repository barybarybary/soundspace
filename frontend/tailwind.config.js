module.exports = {
  purge: [
    './public/index.html',
    './src/**/*.{vue,js,ts,jsx,tsx}'
  ],
  darkMode: false, // or 'media' or 'class'
  theme: {
    extend: {
      colors: {
        primary: '#6C5CE7',
        'primary-dark': '#5649C4',
        secondary: '#A8D8EA',
        success: '#00B894',
        warning: '#FD79A8',
        bg: {
          primary: '#F7F9FC'
        },
        text: {
          primary: '#2D3436',
          secondary: '#636E72',
          disabled: '#B2BEC3'
        },
        border: '#DFE6E9'
      },
      boxShadow: {
        'glass': '0 8px 32px rgba(0, 0, 0, 0.1)',
        'glass-hover': '0 12px 40px rgba(0, 0, 0, 0.15)',
        'input-focus': '0 0 0 2px rgba(108, 92, 231, 0.2)'
      }
    },
  },
  variants: {
    extend: {},
  },
  plugins: [],
}
