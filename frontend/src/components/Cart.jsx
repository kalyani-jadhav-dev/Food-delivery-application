export default function Cart({ menu, cart, onAdd, fail, setFail, onOrder, busy }) {
  const lines = menu.filter(m => cart[m.id])
  const total = lines.reduce((sum, m) => sum + m.price * cart[m.id], 0)
  return (
    <section id="cart">
      <h2>Your cart</h2>
      {lines.map(m => (
        <div className="row" key={m.id}>{m.name} × {cart[m.id]}
          <button onClick={() => onAdd(m.id, -1)} aria-label={'Remove one ' + m.name}>−</button>
        </div>
      ))}
      <p>Total ₹{total}</p>
      <label><input type="checkbox" checked={fail} onChange={e => setFail(e.target.checked)} /> Simulate delivery failure</label>
      <p><button disabled={!total || busy} onClick={onOrder}>Pay ₹{total}</button></p>
    </section>
  )
}
