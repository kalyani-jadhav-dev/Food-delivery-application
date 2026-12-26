import { useCallback, useEffect, useState } from 'react'
import { api } from './api'
import Navbar from './components/Navbar'
import Menu from './components/Menu'
import Cart from './components/Cart'
import Progress from './components/Progress'
import { Orders, Status } from './components/Sidebar'

const wait = ms => new Promise(r => setTimeout(r, ms))
const post = (url, body) => api(url, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) })
const loadRazorpay = () => window.Razorpay ? Promise.resolve() : new Promise((ok, no) => {
  const s = document.createElement('script')
  s.src = 'https://checkout.razorpay.com/v1/checkout.js'
  s.onload = ok
  s.onerror = () => { s.remove(); no() }
  document.body.appendChild(s)
})

export default function App() {
  const [menu, setMenu] = useState([])
  const [menuError, setMenuError] = useState(false)
  const [search, setSearch] = useState('')
  const [cart, setCart] = useState({})
  const [fail, setFail] = useState(false)
  const [busy, setBusy] = useState(false)
  const [results, setResults] = useState(null)
  const [message, setMessage] = useState('Place an order to follow it here.')
  const [orders, setOrders] = useState([])
  const [services, setServices] = useState([])

  const refresh = useCallback(async () => {
    api('restaurants').then(m => { setMenu(m); setMenuError(false) }).catch(() => setMenuError(true))
    api('orders').then(setOrders).catch(() => setOrders(null))
    setServices(await Promise.all(['restaurant', 'order', 'delivery'].map(n =>
      api(n + 's/ping').then(() => [n, true], () => [n, false]))))
  }, [])

  useEffect(() => {
    refresh()
    const timer = setInterval(refresh, 5000)
    return () => clearInterval(timer)
  }, [refresh])

  const add = (id, n) => setCart(c => ({ ...c, [id]: Math.max(0, (c[id] || 0) + n) }))

  async function placeOrder() {
    setBusy(true); setResults(null); setMessage('Opening payment…')
    try {
      await loadRazorpay()
      const items = Object.entries(cart).filter(([, qty]) => qty).map(([id, qty]) => ({ id: Number(id), qty }))
      const order = await post('orders/checkout', items)
      new window.Razorpay({
        key: order.key, order_id: order.orderId, amount: order.amount, currency: 'INR',
        name: 'QuickBite', theme: { color: '#fc8019' },
        handler: confirm,
        modal: { ondismiss: () => { setBusy(false); setMessage('Payment cancelled. Your cart is saved.') } }
      }).open()
    } catch {
      setBusy(false); setMessage('Could not start payment. Check the Razorpay keys and order service.')
    }
  }

  async function confirm(payment) {
    setResults({}); setMessage('Confirming your order…')
    try {
      const r = await post('orders/pay', {
        orderId: payment.razorpay_order_id, paymentId: payment.razorpay_payment_id,
        signature: payment.razorpay_signature, failDelivery: fail
      })
      for (const step of r.steps) {
        const [key, result] = step.split('_')
        if (result === 'OK' || result === 'FAILED') {
          await wait(700)
          setResults(s => ({ ...s, [key]: result === 'OK' ? 'ok' : 'fail' }))
        }
      }
      if (r.status === 'ON_THE_WAY') {
        setMessage(`${r.rider} is on the way. Order total ₹${r.total}.`)
        setCart({})
      } else {
        setMessage(r.status === 'COMPENSATION_FAILED'
          ? 'Order failed and rollback is incomplete. Check the services.'
          : r.refunded ? 'Order cancelled. Your refund has been started.'
          : 'Order cancelled, but the refund failed. Check the Razorpay dashboard.')
      }
    } catch {
      setMessage('Could not confirm the order. Check the Razorpay dashboard before paying again.')
    }
    setBusy(false); refresh()
  }

  const delivered = id => api(`orders/${id}/delivered`, { method: 'POST' })
    .then(refresh, () => setMessage('Could not mark the order delivered. Try again.'))

  return (
    <>
      <Navbar search={search} setSearch={setSearch} count={Object.values(cart).reduce((x, y) => x + y, 0)} />
      <header id="top"><div><h1>Hungry? Order in.</h1><p>Indian favourites and world classics, delivered hot.</p></div><img src="/images/4.jpg" alt="" /></header>
      <main>
        <div id="menu"><h2>What’s on your mind?</h2><Menu items={menu} error={menuError} search={search} cart={cart} onAdd={add} /></div>
        <aside>
          <Cart menu={menu} cart={cart} onAdd={add} fail={fail} setFail={setFail} onOrder={placeOrder} busy={busy} />
          <Progress results={results} message={message} />
          <div id="orders"><Orders orders={orders} onDelivered={delivered} /></div>
          <Status services={services} />
        </aside>
      </main>
    </>
  )
}
