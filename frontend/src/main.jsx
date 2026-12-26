import { useState } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App'
import Auth from './components/Auth'
import './index.css'

function Root() {
  const [loggedIn, setLoggedIn] = useState(!!localStorage.getItem('token'))
  return loggedIn ? <App /> : <Auth onDone={() => setLoggedIn(true)} />
}
createRoot(document.getElementById('root')).render(<Root />)
