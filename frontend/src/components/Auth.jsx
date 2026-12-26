import { useState } from 'react'
import { api } from '../api'

const ERRORS = { 400: 'Enter your name, a valid email and a password of 8+ characters.', 401: 'Wrong email or password.', 409: 'This email already has an account. Log in instead.' }

export default function Auth({ onDone }) {
  const [signup, setSignup] = useState(false)
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const [error, setError] = useState('')

  async function submit(e) {
    e.preventDefault()
    try {
      const { token } = await api('orders/auth/' + (signup ? 'signup' : 'login'), {
        method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(form)
      })
      localStorage.setItem('token', token)
      onDone()
    } catch (err) { setError(ERRORS[err.message] || 'Server not reachable. Check the order service.') }
  }

  const field = (key, type, label) => (
    <input type={type} placeholder={label} aria-label={label} required value={form[key]}
           onChange={e => setForm({ ...form, [key]: e.target.value })} />
  )

  return (
    <div className="auth">
      <form onSubmit={submit}>
        <h1>🍔 QuickBite</h1>
        <h2>{signup ? 'Create your account' : 'Welcome back'}</h2>
        {signup && field('name', 'text', 'Full name')}
        {field('email', 'email', 'Email')}
        {field('password', 'password', 'Password')}
        {error && <p role="alert">{error}</p>}
        <button>{signup ? 'Sign up' : 'Log in'}</button>
        <a href="#" onClick={e => { e.preventDefault(); setSignup(!signup); setError('') }}>
          {signup ? 'Already have an account? Log in' : 'New here? Create an account'}
        </a>
      </form>
    </div>
  )
}
