import React from 'react'
import ReactDOM from 'react-dom/client'
import App from './App'
import './index.css'
// Applies the saved Light/Dark choice to <html> before the first paint.
import './kid/theme'

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
)
