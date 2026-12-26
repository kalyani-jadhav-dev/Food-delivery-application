import { useState } from 'react'
const CATEGORY = {1:'Fast food',2:'Fast food',3:'Fast food',4:'Indian',6:'Fast food',7:'Asian',8:'Desserts',9:'Indian',10:'Indian',11:'Street food',12:'Street food',13:'Indian',14:'Desserts',15:'Indian'}
const NAMES = ['All', ...new Set(Object.values(CATEGORY))]

export default function Menu({ items, error, search, cart, onAdd }) {
  const [active, setActive] = useState('All')
  if (error) return <p>Menu unavailable. Start the restaurant service and reload.</p>
  const shown = items.filter(m => (active === 'All' || CATEGORY[m.id] === active) && m.name.toLowerCase().includes(search.toLowerCase()))
  return (
    <>
      <div className="chips">
        {NAMES.map(n => <button key={n} className={n === active ? 'chip on' : 'chip'} onClick={() => setActive(n)}>{n}</button>)}
      </div>
      {!shown.length && <p>No dishes match. Try another name or category.</p>}
      <div className="menu">
        {shown.map(m => (
          <article className="dish" key={m.id}>
            <div className="pic">
              <img src={`/images/${m.id}.jpg`} alt={m.name} loading="lazy" />
              {cart[m.id] ? (
                <div className="add stepper">
                  <button onClick={() => onAdd(m.id, -1)} aria-label="Remove one">−</button>
                  {cart[m.id]}
                  <button onClick={() => onAdd(m.id, 1)} aria-label="Add one">+</button>
                </div>
              ) : <button className="add" onClick={() => onAdd(m.id, 1)}>ADD</button>}
            </div>
            <h3>{m.name}</h3>
            <p>₹{m.price}<small>{CATEGORY[m.id]}</small></p>
          </article>
        ))}
      </div>
    </>
  )
}
