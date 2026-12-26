const NAMES = { RESTAURANT: 'Restaurant confirms food', ORDER: 'Order created', DELIVERY: 'Delivery partner assigned' }

export default function Progress({ results, message }) {
  return (
    <section aria-live="polite">
      <h2>Order progress</h2>
      {results && Object.entries(NAMES).map(([key, label]) => (
        <div key={key} className={'step ' + (results[key] || '')}>{label}</div>
      ))}
      <p>{message}</p>
    </section>
  )
}
