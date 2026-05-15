export default {
  plugins: {
    'postcss-nesting': {},    // if you need nesting support
    '@tailwindcss/postcss': {},        // ← the real Tailwind PostCSS plugin
    'autoprefixer': {},
  },
};