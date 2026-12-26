export function Orders({ orders, onDelivered }) {
  return (
    <section>
      <h2>Recent orders</h2>
      {!orders ? 'Orders unavailable.' : !orders.length ? 'No orders yet.' : orders.map(o => (
        <div className="row" key={o.id}>
          #{o.id} ₹{o.total} {o.status.replaceAll('_', ' ').toLowerCase()}
          {o.status === 'ON_THE_WAY' && <button onClick={() => onDelivered(o.id)}>Delivered</button>}
        </div>
      ))}
    </section>
  )
}

export function Status({ services }) {
  return (
    <section>
      <h2>Service status</h2>
      {services.map(([name, up]) => (
        <div className="row" key={name}>{name} service
          <span className={up ? 'dot on' : 'dot'}>● {up ? 'Online' : 'Offline'}</span>
        </div>
      ))}
    </section>
  )
}
