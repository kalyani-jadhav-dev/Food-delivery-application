export default function Navbar({ search, setSearch, count }) {
  return (
    <nav>
      <a className="logo" href="#top">🍔 QuickBite</a>
      <span className="place">📍 Pune</span>
      <input type="search" placeholder="Search for dishes" aria-label="Search for dishes" value={search} onChange={e => setSearch(e.target.value)} />
      <a href="#menu">Menu</a>
      <a href="#orders">Orders</a>
      <a className="bag" href="#cart">Cart<b key={count}>{count}</b></a>
      <button onClick={() => { localStorage.removeItem('token'); location.reload() }}>Logout</button>
    </nav>
  )
}
